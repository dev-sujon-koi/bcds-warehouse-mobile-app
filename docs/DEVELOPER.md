# BCDS WMS – Developer Guide

This guide covers setup, architecture, running the app and adding modules.
Sections marked *(from Mx)* describe parts delivered in a later milestone.

## 1. Prerequisites

| Tool | Version | Notes |
|---|---|---|
| Android Studio | latest stable | Includes JDK 21 (`jbr`) and the Android SDK |
| Android SDK | Platform 37.1 (compile), 36 (target) | AGP downloads platform 37.1 on first build |
| JDK | 17 or newer to run Gradle | Use Android Studio's bundled JDK |
| Xcode | 16 or newer, on a Mac | Only to build and run the iPhone app (section 6.3) |
| Flutter | 3.47.x stable | Only for the admin web portal |
| Node.js | 20 LTS or newer | Backend Lambdas and CDK *(from M2)* |
| AWS CLI + CDK | v2 | Deployment *(from M2)* |

### Windows notes

- **JDK:** if `java -version` shows Java 8, Gradle refuses to start. Set
  `JAVA_HOME` to Android Studio's JDK first:
  `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"` (PowerShell).
- **Spaces in your user folder** (for example `C:\Users\First Last`):
  Robolectric cannot open the Android SDK jars it downloads into
  `~\.m2`. Point it at a space-free path, either per build:
  `.\gradlew test allTests "-Pbcds.robolectricRepoDir=C:\Users\FIRSTL~1\.m2\repository"`
  or once in `%USERPROFILE%\.gradle\gradle.properties`:
  `bcds.robolectricRepoDir=C:/Users/FIRSTL~1/.m2/repository`.
  (`FIRSTL~1` is your folder's 8.3 short name; `dir /x C:\Users` shows it.)
- **Flutter SDK under a path with a space** (for example `C:\Program Files`):
  call Flutter through its short path (`C:\PROGRA~1\...\flutter.bat`) or
  move it to `C:\src\flutter`, otherwise `flutter test` fails.
- If Gradle cannot download dependencies although your browser can, stop
  stale daemons: `.\gradlew --stop`.

## 2. Repository layout

```
apps/android       Handheld app - Kotlin Multiplatform + Compose Multiplatform
                   (Gradle project; builds the Android app and the iOS framework)
apps/ios           iPhone app - Xcode project that embeds the shared framework
apps/admin_web     Admin web portal - Flutter Web
packages/core      Dart: config, theme and domain types for the admin portal
backend/           Lambda handlers, TypeScript (from M2)
infra/             AWS CDK stacks, TypeScript (from M2)
docs/              guides, test plan, changelog
```

### 2.1 Modules (`apps/android`)

```
app                      Android only: Application, MainActivity, BuildConfig values
shared                   Android + iOS: AppGraph, theme root, navigation, iOS entry point
core/model               Domain types: VarianceStatus, statuses (pure Kotlin)
core/common              AppConfig (pure Kotlin)
core/data                Auth (Supabase + demo account), session, user preferences
core/database            Android only: Room database (cache, outbox, settings)
core/designsystem        Compose theme, status colours, accessible components
scanner/api              ScannerService interface, ScanEvent, RfidTagAggregator (pure Kotlin)
scanner/mock             MockScannerService for the emulator and tests (pure Kotlin)
feature/auth             Login and MFA screens
feature/home             Home screen
feature/floor            Inbound, search, stocktake, sync, alerts and settings screens
feature/shops            Shops in the warehouse, shop details and scanning, summary and product reports
feature/scannerdebug     Debug-only scanner test panel
build-logic/convention   Gradle convention plugins shared by all modules
```

Rules: features depend on `core/*` and `scanner/api`, never on each other.
Pure Kotlin modules (no Android) hold logic that must be fast to test.

Every module except `app` and `core/database` is Kotlin Multiplatform and
compiles for Android and iOS. Shared code lives in `src/commonMain`; code
for one platform goes in `src/androidMain` or `src/iosMain`. Tests live in
`src/jvmTest` (pure Kotlin modules) or `src/androidHostTest` (Compose and
Android modules, run on Robolectric). The convention plugins are
`bcds.kmp.library` (pure Kotlin), `bcds.kmp.android.library`,
`bcds.kmp.compose` and `bcds.kmp.feature`.

Platform differences are kept behind small interfaces:

| Concern | Android | iOS |
|---|---|---|
| Device settings (`SettingsStore`) | `RoomSettingsStore` (Room `key_values`) | `UserDefaultsSettingsStore` |
| Idle-timeout clock | `ElapsedRealtimeTimeSource` | `WallClockTimeSource` |
| HTTP engine for Supabase | OkHttp | Darwin (URLSession) |
| Backend config | `BuildConfig` (section 4) | none yet: demo account only |

## 3. Architecture

```mermaid
flowchart LR
  subgraph Device["Zebra handheld (apps/android)"]
    UI["Compose screens"] --> VM["ViewModels<br/>(StateFlow)"]
    VM --> UC["Use cases<br/>(domain)"]
    UC --> R["Repository<br/>interfaces"]
    R -.implemented by.-> RI["Repository impl<br/>(data)"]
    RI --> DB[("Room / SQLite<br/>cache + outbox")]
    RI --> API["API client<br/>(Retrofit + OkHttp)"]
    SW["Sync worker<br/>(WorkManager)"] --> DB
    SW --> API
    VM --> SC["ScannerService"]
    SC -.-> Z["Zebra RFID API3<br/>+ DataWedge"]
    SC -.-> CAM["Camera<br/>(ML Kit)"]
    SC -.-> MOCK["Mock"]
  end
  API -->|HTTPS + Cognito JWT| GW["API Gateway"] --> L["Lambda (Node 20)"] --> DDB[("DynamoDB")]
  L --> SES["SES email<br/>(Excel reports)"]
  ADMIN["Admin portal<br/>(Flutter Web)"] --> GW
```

Key rules:

- **Clean architecture per feature.** Each feature has `data/`, `domain/`
  and `presentation/` packages. Composables never call Room or Retrofit
  directly; they render a ViewModel's `StateFlow` and send it events.
- **Stateless screens.** Each screen has a stateful `XxxRoute` (takes the
  services it needs and creates its ViewModel with `viewModel { ... }`) and
  a stateless `XxxScreen(state, callbacks)` that tests and previews use
  directly.
- **Dependency injection by hand.** `AppGraph` (`shared`) creates every
  app-wide service once; `BcdsApplication` builds it on Android and
  `MainViewController` on iOS. `BcdsNavHost` passes each route what it
  needs. Tests construct classes directly with fakes.
- **Offline first.** Screens read from Room. Writes go to the
  `outbox_entries` table and the sync worker sends them when online. Every
  entry has a unique `clientRequestId`, so a retry never creates a duplicate
  on the server. On conflict, the server wins and the user is told.
- **Backend behind interfaces.** Every server call goes through a repository
  interface. To support another backend (for example BCDS's own MySQL APIs),
  write a new implementation and change `AppGraph` only.
- **One scanner interface.** Screens depend only on `ScannerService`
  (`scanner/api`). The implementation is chosen at startup in `AppGraph`.

### 3.1 Scanner pipeline

```
hardware / mock ─► ScannerService.scans ─► RfidTagAggregator ─► ViewModel ─► UI
                   (raw reads, may repeat)   (de-dup + 200 ms batches)
```

A Zebra reader can report the same tag hundreds of times per second.
`RfidTagAggregator` keeps a set of seen EPCs and emits only *new* EPCs, at
most once every 200 ms, so the UI updates about five times a second even at
500+ reads per second. `add()` is thread-safe because the Zebra SDK delivers
reads on its own threads.

### 3.2 Local database

Entities are in `core/database/.../entity/Entities.kt`:

| Table | Purpose |
|---|---|
| `stores`, `items`, `stock_on_hand` | cached master data |
| `goods_receipts`, `goods_receipt_lines` | pending inbound deliveries |
| `stocktake_sessions`, `stocktake_lines` | counts in progress |
| `captured_epcs` | RFID tags already counted per receipt or session (keeps de-duplication across restarts) |
| `outbox_entries` | queued writes with user, device and timestamp |
| `alert_messages` | push notifications |
| `key_values` | device settings (RFID power, toggles, last sync) |

Schemas are exported to `core/database/schemas/` and committed. After
changing an entity: bump `version` in `BcdsDatabase`, add a migration, build,
and commit the new schema JSON.

## 4. Configuration

Build-time values come from `apps/android/config/<env>.properties`
(git-ignored) and become `BuildConfig` fields. Only the Supabase publishable
key goes in the app. Never put the database password or an `sb_secret_` key
there: anything in an APK can be extracted.

```powershell
cd apps/android
copy config\example.properties config\dev.properties
.\gradlew assembleDebug                      # uses config/dev.properties
.\gradlew assembleDebug -Pbcds.env=prod      # uses config/prod.properties
.\gradlew assembleDebug -Pbcds.scanner=mock  # override a single key
```

| Key | Default | Meaning |
|---|---|---|
| `supabaseUrl` | empty | `https://<ref>.supabase.co`; empty means no backend |
| `supabasePublishableKey` | empty | `sb_publishable_...` key from Project Settings > API |
| `scanner` | `auto` | `auto`, `zebra`, `camera` or `mock` |
| `sessionTimeoutMinutes` | `15` | idle time before re-login |

An invalid configuration (for example an `http://` URL or a secret key) makes the app
fail at startup with a clear message rather than run insecurely.

## 5. Everyday commands

Handheld app (from `apps/android`):

```bash
./gradlew test allTests        # all unit tests (JVM + Robolectric)
./gradlew lintDebug            # Android Lint
./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
./gradlew installDebug         # install on a connected device/emulator
./gradlew :scanner:api:jvmTest             # one pure Kotlin module's tests
./gradlew :feature:home:testAndroidHostTest  # one Compose module's tests
./gradlew :shared:compileKotlinIosArm64    # check the shared code compiles for iPhone
```

`compileKotlinIosArm64` and `compileKotlinIosSimulatorArm64` work on
Windows and Linux too. Linking the iOS framework and building the app
need a Mac (section 6.3).

Admin portal (from the repository root):

```bash
flutter pub get
flutter analyze --fatal-infos
(cd packages/core && flutter test)
(cd apps/admin_web && flutter test)
```

CI (`.github/workflows/ci.yml`) runs both sets on every push and pull
request and uploads the debug APK. A macOS job also builds the iPhone app
for the simulator and uploads it.

## 6. Running the app

### 6.1 Android emulator

Open `apps/android` in Android Studio, pick an Android 10+ emulator and press
Run, or `./gradlew installDebug`. The emulator has no RFID or barcode
hardware, so the app uses `MockScannerService`. In debug builds, open
**Scanner test panel** from Home to place virtual RFID tags, hold the
virtual trigger, fire a test barcode or type a code.

### 6.2 Zebra device *(from M6)*

1. Enable developer options and USB debugging on the device.
2. Pair the RFD40 sled (if used) with the handheld.
3. Build with `-Pbcds.scanner=auto` (the Zebra reader is detected).
4. DataWedge: import the BCDS profile from `apps/android/datawedge/` to set
   up intent output.

### 6.3 iPhone

The iPhone app shows the same shared Compose screens as Android. It needs
a Mac with Xcode 16+, a JDK 17+ and the Android SDK (Gradle configures the
Android targets even when building for iOS; set `sdk.dir` in
`apps/android/local.properties` or `ANDROID_HOME`).

1. Open `apps/ios/iosApp.xcodeproj` in Xcode.
2. Pick an iPhone simulator (Apple-silicon Mac) and press Run. The
   **Compile Kotlin Framework** build phase runs
   `./gradlew :shared:embedAndSignAppleFrameworkForXcode` in `apps/android`
   first; the first build takes several minutes.
3. For a real iPhone, set `TEAM_ID` in `apps/ios/Configuration/Config.xcconfig`
   to your Apple Developer team ID, then pick the phone and Run.

No Mac: the `ios` job in CI builds the simulator app on a GitHub macOS
runner. Installing on a real iPhone still needs an Apple Developer account
to sign the app, from a Mac or a cloud build service such as Codemagic.

Limits for now: iOS has no backend configuration, so only the demo account
(`worker@bcds.com.au` / `warehouse`) signs in, and it always uses the mock
scanner. Intel-Mac simulators are not supported (only the `iosArm64` and
`iosSimulatorArm64` targets are built).

## 7. Backend (Supabase)

The backend is Supabase (Auth + Postgres with row level security). Schema
changes live in `supabase/migrations/` and are applied in name order:

```bash
cd supabase
npm install
SUPABASE_DB_PASSWORD='<db password>' npm run migrate   # never commit the password
```

The runner connects through the session pooler
(`aws-0-ap-northeast-2.pooler.supabase.com:5432`); override with
`SUPABASE_DB_HOST`, `SUPABASE_DB_PORT` and `SUPABASE_DB_USER`.

**Adding a user:** Dashboard > Authentication > Users > Add user. A trigger
creates their profile in the `MAIN` store. Change `profiles.store_id`,
`role` or `mfa_required` in the Table Editor.

**Unlocking a user** after 5 failed logins:
`update public.login_attempts set failed_count = 0, locked_at = null where email = '<email>';`

**Known limitation:** the lockout functions are callable before sign-in, so
someone who knows a worker's email could lock that account on purpose. Data
tables use `current_user_allowed()` in their policies, so a locked account
gets no data even if it signs in outside the app.

## 8. Adding a feature module

Example: adding **Putaway** later.

1. Create `apps/android/feature/putaway/build.gradle.kts`:
   ```kotlin
   plugins { alias(libs.plugins.bcds.kmp.feature) }
   ```
   (the namespace defaults to `com.bcds.wms.feature.putaway`), add
   `include(":feature:putaway")` to `settings.gradle.kts` and
   `implementation(project(":feature:putaway"))` to `shared/build.gradle.kts`.
   Put the code in `src/commonMain/kotlin` so it runs on Android and iOS.
2. `domain/`: entities, a `PutawayRepository` interface and use cases.
3. `data/`: DTOs, remote and local data sources and `PutawayRepositoryImpl`,
   created once in `AppGraph`. Queue writes with `OutboxDao.enqueue` and a
   new `OutboxOperation`.
4. `presentation/`: a `PutawayViewModel`, a stateful
   `PutawayRoute(repository, ...)` that creates it with
   `viewModel { PutawayViewModel(repository) }`, and a stateless
   `PutawayScreen`. Reuse the shared scan screen component for scanning.
5. Add a `@Serializable` destination and a `composable<...>` entry in
   `shared/.../navigation/BcdsNavHost.kt`, and enable its Home tile.
6. Add tests under `feature/putaway/src/androidHostTest/` and list them in
   `docs/TEST_PLAN.md`.
