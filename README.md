# BCDS WMS

Mobile Warehouse Management System for BCDS Solutions, built for Zebra
Android RFID handhelds. It covers receiving goods, stocktakes and finding
tags, works offline, and syncs when the connection returns. KOI ICT302
capstone project.

| Path | What it is |
|---|---|
| [apps/android](apps/android) | Handheld app for Android and iOS: Kotlin Multiplatform, Compose Multiplatform |
| [apps/ios](apps/ios) | Xcode project for the iPhone build of the handheld app |
| [apps/admin_web](apps/admin_web) | Admin web portal: Flutter Web |
| [packages/core](packages/core) | Shared Dart code for the admin portal |
| [docs](docs) | Developer guide, test plan, changelog |

## Quick start (handheld app)

```bash
cd apps/android
./gradlew test allTests assembleDebug
./gradlew installDebug        # on an Android 10+ emulator or device
```

iPhone: open `apps/ios/iosApp.xcodeproj` in Xcode on a Mac and press Run
(see section 6.3 of the developer guide).

See [docs/DEVELOPER.md](docs/DEVELOPER.md) for full setup (including
Windows notes), architecture and testing.
