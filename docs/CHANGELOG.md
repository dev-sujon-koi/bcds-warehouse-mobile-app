# Changelog

All notable changes to BCDS WMS. Format: [Keep a Changelog](https://keepachangelog.com/).

## [Unreleased]

### PDF export; verification code removed – 2026-12-17

#### Added
- Reports: **Export as PDF** for the warehouse summary and the product detail
  report. Android saves to Downloads; iPhone opens the share sheet.

#### Removed
- The 6-digit verification (MFA) step. Sign-in is now email and password.

### Professional UI and richer sample data – 2026-12-13

#### Changed
- New navy and slate theme with consistent type, shapes and outlined cards,
  and shared components (`core:designsystem`) used by every screen.
- Redesigned sign-in, Home (grouped menu), Inbound, receipt, Search,
  Stocktake, Sync, Alerts, Settings, Shops and Reports screens.
- Reports have a title block (warehouse, reporting week, date), a "Last week"
  view and thousands separators.
- Sample data: 8 shops, 43 products, and orders for the two previous weeks
  and the current week.
- Settings no longer prints the demo password and MFA hint.

### Shops and reports – 2026-12-13

#### Added
- `feature:shops` module, with Home tiles **Shops** and **Reports**.
- Shops: a warehouse overview (shops, products, units scanned and left,
  orders done today and this week) and a list of every shop.
- Shop details: section and contact, each product's expected, scanned and
  left counts, scanning by "+ Scan", typed code or the scanner, and the
  shop's orders with "Mark done". RFID tags count once; products from
  another shop are flagged and not counted.
- Reports: a summary of all shops, orders done day by day (Monday to
  Sunday) this week, and every product's details grouped by shop.
- Tests: TC-12 to TC-20 in the test plan (23 new unit and screen tests).

Data is demo data held in memory, like the other floor screens, until the
Supabase tables are added.

### Android + iOS (Kotlin Multiplatform) – 2026-12-09

#### Added
- `apps/ios`: Xcode project for the iPhone app. It embeds the `Shared`
  framework and shows the same Compose screens as Android.
- `shared` module: `AppGraph` (all app-wide services), `BcdsRoot` (theme,
  idle tracking, sign-in gate) and navigation, used by both platforms.
- iOS implementations: `UserDefaultsSettingsStore`, `WallClockTimeSource`,
  Darwin HTTP engine for Supabase.
- CI job that builds the iPhone app for the simulator on macOS.

#### Changed
- Every module except `app` and `core:database` is now Kotlin Multiplatform
  (Compose Multiplatform 1.13 for UI). Sources moved to `src/commonMain`;
  tests to `src/jvmTest` or `src/androidHostTest`.
- Dependency injection is done by hand in `AppGraph`; routes take the
  services they need.
- `UserPreferences` reads and writes through `SettingsStore`; Android still
  stores settings in the Room `key_values` table under the same keys.
- compileSdk is 37.1, which Compose Multiplatform 1.13 requires.

#### Removed
- Hilt and KSP for DI (`bcds.hilt`, `bcds.android.feature` and
  `bcds.jvm.library` convention plugins).

### M2 Auth (Supabase) – 2026-11-12

Supabase replaces the planned AWS backend (Cognito, Lambdas, CDK).

#### Added
- `supabase/migrations/20261112000000_m2_auth.sql`: `stores`, `profiles`
  (role, assigned store, MFA requirement), `login_attempts` with lockout after
  5 failures, and RLS policies. `supabase/apply.mjs` applies migrations.
- `core:data`: Supabase client, `AuthRepository`, and `SessionManager`, which
  signs the user out after 15 idle minutes (TC-09).
- `feature:auth`: Login screen with attempts-left and lockout messages
  (TC-01, TC-02) and an MFA screen for verifying or setting up an
  authenticator app (TC-03).
- Home shows the signed-in user and store and has a Sign out button.

#### Changed
- Config keys `apiBaseUrl` and `cognito*` replaced by `supabaseUrl` and
  `supabasePublishableKey`.

#### Removed
- Old Flutter `apps/mobile` app.

### M1 Foundation (Kotlin rebuild) – 2026-11-04

The handheld app is now native Kotlin, so that 60–70% or more of its code is
Kotlin. The first M1 (Flutter) was replaced. The admin portal stays Flutter Web.

#### Added
- `apps/android`: multi-module Gradle project (AGP 9.5, Gradle 9.8, Kotlin
  2.4, compile SDK 37, target SDK 36, min SDK 29 / Android 10) with
  convention plugins in `build-logic`.
- `scanner:api`: `ScannerService` interface, `ScanEvent`, and
  `RfidTagAggregator` (EPC de-duplication with 200 ms UI batches,
  thread-safe).
- `scanner:mock`: `MockScannerService` (virtual tags, trigger, barcode,
  text, RFID power range, tag locate).
- `core:model`: `VarianceStatus` (▼ under / ✓ match / ▲ over) and the
  receipt, stocktake and outbox statuses.
- `core:common`: validated `AppConfig` (HTTPS enforced, production needs a
  backend).
- `core:database`: Room schema v1 (stores, items, stock on hand, receipts
  and lines, stocktakes and lines, captured EPCs, outbox, alerts, settings);
  `OutboxDao` with idempotent enqueue, exponential back-off, conflicts and
  crash recovery; `SettingsDao` typed key-value store.
- `core:designsystem`: Compose theme (primary blue, high-contrast variant,
  48 dp touch targets), status colours with icons, `VarianceBadge`.
- `feature:home`: Home tiles (Outbound "Coming soon").
- `feature:scannerdebug`: debug-only scanner test panel (ViewModel +
  stateless screen, screen-reader friendly hold-to-read button).
- `app`: Hilt, type-safe Navigation Compose, build config from
  `config/<env>.properties` or `-Pbcds.*` properties.
- CI: Android job (tests, lint, APK) and admin portal job.

#### Removed
- Flutter handheld app (`apps/mobile`, delete the leftover folder),
  `packages/scanner` and the Dart drift database. Their Kotlin
  replacements are above.

### M1 Foundation (Flutter) – 2026-11-04 (superseded)
- First version of the foundation in Flutter, replaced the same day.
