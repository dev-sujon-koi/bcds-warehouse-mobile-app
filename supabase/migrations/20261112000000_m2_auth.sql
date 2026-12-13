-- M2 Auth: stores, user profiles, and login lockout.
-- Apply with supabase/apply.mjs (see docs/DEVELOPER.md). Safe to re-run.

-- ---------------------------------------------------------------------------
-- Stores (warehouses)
-- ---------------------------------------------------------------------------
create table if not exists public.stores (
    id         uuid primary key default gen_random_uuid(),
    code       text not null unique,
    name       text not null,
    created_at timestamptz not null default now()
);

insert into public.stores (code, name) values ('MAIN', 'Main Warehouse')
on conflict (code) do nothing;

-- ---------------------------------------------------------------------------
-- Profiles: one per auth user, holds the role and assigned store
-- ---------------------------------------------------------------------------
do $$ begin
    create type public.user_role as enum ('standard', 'admin');
exception when duplicate_object then null; end $$;

create table if not exists public.profiles (
    user_id      uuid primary key references auth.users (id) on delete cascade,
    full_name    text not null,
    role         public.user_role not null default 'standard',
    store_id     uuid references public.stores (id),
    mfa_required boolean not null default false,
    active       boolean not null default true,
    created_at   timestamptz not null default now()
);

-- New auth users get a profile in the MAIN store automatically. Admins can
-- change the store, role and MFA requirement afterwards.
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.profiles (user_id, full_name, store_id)
    values (
        new.id,
        coalesce(new.raw_user_meta_data ->> 'full_name', split_part(new.email, '@', 1)),
        (select id from public.stores where code = 'MAIN')
    )
    on conflict (user_id) do nothing;
    return new;
end $$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- Backfill users created before this migration.
insert into public.profiles (user_id, full_name, store_id)
select u.id,
       coalesce(u.raw_user_meta_data ->> 'full_name', split_part(u.email, '@', 1)),
       (select id from public.stores where code = 'MAIN')
from auth.users u
on conflict (user_id) do nothing;

-- ---------------------------------------------------------------------------
-- Login lockout: 5 failed attempts locks the account until an admin unlocks it
-- ---------------------------------------------------------------------------
create table if not exists public.login_attempts (
    email          text primary key,
    failed_count   integer not null default 0,
    last_failed_at timestamptz,
    locked_at      timestamptz
);

create or replace function public.login_status(p_email text)
returns json
language sql
stable
security definer
set search_path = ''
as $$
    select json_build_object(
        'locked', coalesce(a.locked_at is not null, false),
        'attempts_left', greatest(0, 5 - coalesce(a.failed_count, 0))
    )
    from (select lower(trim(p_email)) as email) e
    left join public.login_attempts a on a.email = e.email;
$$;

create or replace function public.record_login_failure(p_email text)
returns json
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_email text := lower(trim(p_email));
begin
    -- Only track real accounts, so random emails don't fill the table.
    if exists (select 1 from auth.users where lower(email) = v_email) then
        insert into public.login_attempts as a (email, failed_count, last_failed_at)
        values (v_email, 1, now())
        on conflict (email) do update
            set failed_count   = a.failed_count + 1,
                last_failed_at = now(),
                locked_at      = case when a.failed_count + 1 >= 5
                                      then coalesce(a.locked_at, now()) end;
    end if;
    return public.login_status(v_email);
end $$;

-- Called after a successful sign-in. Clears the counter unless the account is
-- locked; a locked account stays locked until an admin clears locked_at.
create or replace function public.record_login_success()
returns json
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_email text := lower((select email from auth.users where id = auth.uid()));
begin
    delete from public.login_attempts where email = v_email and locked_at is null;
    return public.login_status(v_email);
end $$;

-- True when the signed-in user may use the app: active and not locked out.
-- Data tables in later milestones use this in their RLS policies, so a locked
-- account gets nothing even if it signs in outside the app.
create or replace function public.current_user_allowed()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (
        select 1
        from public.profiles p
        join auth.users u on u.id = p.user_id
        left join public.login_attempts a on a.email = lower(u.email)
        where p.user_id = auth.uid()
          and p.active
          and a.locked_at is null
    );
$$;

create or replace function public.current_store_id()
returns uuid
language sql
stable
security definer
set search_path = ''
as $$
    select store_id from public.profiles where user_id = auth.uid();
$$;

-- ---------------------------------------------------------------------------
-- Row level security
-- ---------------------------------------------------------------------------
alter table public.stores enable row level security;
alter table public.profiles enable row level security;
alter table public.login_attempts enable row level security; -- no policies: functions only

drop policy if exists "profiles: read own" on public.profiles;
create policy "profiles: read own" on public.profiles
    for select to authenticated
    using (user_id = auth.uid());

drop policy if exists "stores: read assigned" on public.stores;
create policy "stores: read assigned" on public.stores
    for select to authenticated
    using (id = public.current_store_id() and public.current_user_allowed());

revoke all on function public.login_status(text) from public;
revoke all on function public.record_login_failure(text) from public;
revoke all on function public.record_login_success() from public;
revoke all on function public.current_user_allowed() from public;
revoke all on function public.current_store_id() from public;
revoke all on function public.handle_new_user() from public, anon, authenticated;

grant execute on function public.login_status(text) to anon, authenticated;
grant execute on function public.record_login_failure(text) to anon, authenticated;
grant execute on function public.record_login_success() to authenticated;
grant execute on function public.current_user_allowed() to authenticated;
grant execute on function public.current_store_id() to authenticated;
