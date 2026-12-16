# BCDS WMS – Test Plan

All automated tests run on a normal PC and in CI, without Zebra hardware:
scanner behaviour is simulated by `MockScannerService` and the database
uses an in-memory SQLite instance.

**How to run:** see `docs/DEVELOPER.md` §5. Results below were last updated
at the end of milestone **M1 (2026-11-04)**.

## 1. Required test cases

| ID | Purpose | Steps | Expected result | Actual result |
|---|---|---|---|---|
| TC-01 | Login success | *(M2)* | Home loads with the user's store pre-selected | Unit tests pass (M2); needs a device test against Supabase |
| TC-02 | Login failure and lockout after 5 attempts | *(M2)* | Error shown on each failure; after 5, "Contact your administrator" | Unit tests pass (M2); needs a device test against Supabase |
| TC-03 | MFA verification | Removed 2026-12-17 at the product owner's request: sign-in is email and password only | Not applicable | Removed |
| TC-04 | RFID de-duplication | `packages/scanner/test/rfid_tag_aggregator_test.dart`: feed the same EPC 101 times (with mixed case), plus 600 reads of 60 tags in one simulated second | Each EPC counted once; 60 unique tags emitted in ≤ 6 UI updates | **Pass** |
| TC-05 | Goods Receipt blocks mismatched submit without exception note | *(M3)* | Submit disabled with a message until a note is entered | Not yet run (M3) |
| TC-06 | Stocktake ignores items not in stock on hand | *(M4)* | Scan is ignored and the "ignored" counter goes up | Not yet run (M4) |
| TC-07 | Colour / variance status calculation | `packages/core/test/variance_status_test.dart`: check under, match and over for 6 quantity pairs, negative input, and theme colours | under = red ▼, match = green ✓, over = purple ▲; negatives rejected | **Pass** |
| TC-08 | Offline submit is queued, then synced | *(M5)*. Outbox groundwork tested in M1, see UT-DB-01..07 | Submission stored in outbox, sent when online, removed on success | Partly covered (M1 outbox); full test M5 |
| TC-09 | Session timeout | *(M2)* | After 15 min idle the user is sent to Login | Unit tests pass (M2); needs a device test against Supabase |
| TC-10 | Excel report Lambda rows | *(M4, Jest)* | One row per item with expected, counted, variance, status, user and time | Not yet run (M4) |
| TC-11 | Admin-only route protection | *(M7)* | Standard users are redirected away from admin routes | Not yet run (M7) |

### 1.1 Shops and reports (added 2026-12-13)

Run with `./gradlew :feature:shops:testAndroidHostTest :shared:testAndroidHostTest`.
Tests fix "today" to Thursday 10 Dec 2026 so the weekly figures are stable.

| ID | Purpose | Steps | Expected result | Actual result |
|---|---|---|---|---|
| TC-12 | Warehouse overview | Open Shops from Home | Overview shows 5 shops, 17 products, units scanned and left, orders done today / this week / open | **Pass** |
| TC-13 | Shop details | Tap a shop | Section, contact, every product with expected / scanned / left, and the shop's orders | **Pass** |
| TC-14 | Scan products in a shop | Press "+ Scan", type a barcode, or scan with the scanner | Product's scanned count goes up by 1 and the shop's totals follow | **Pass** |
| TC-15 | RFID tag counted once | Read the same tag twice | Second read says "already counted"; count goes up once | **Pass** |
| TC-16 | Product from another shop | Scan a product that belongs to a different shop | "Belongs to <shop>. Not counted here."; no count changes | **Pass** |
| TC-17 | Orders done day by day this week | Open Reports → Summary | Monday–Sunday bars with orders done per day; future days show "–"; last week's orders excluded | **Pass** |
| TC-18 | Summary report of all shops | Open Reports → Summary | One row per shop (products, scanned/expected, left, orders this week) and a total row | **Pass** |
| TC-19 | Product details by shop | Open Reports → Products by shop | Every product per shop with bin, expected, scanned, left and status | **Pass** |
| TC-21 | Export reports as PDF | Reports → Export as PDF, on each tab | A PDF of that report is saved (Android) or shared (iPhone) | Unit and screen tests pass; needs a device check |
| TC-20 | Mark an order done | Press "Mark done" on an open order | Order dated today; done-this-week and today counts go up, open count goes down | **Pass** |

## 2. Supporting tests

| ID | File | What it checks | Result |
|---|---|---|---|
| UT-SCN-01 | `scanner/test/rfid_tag_aggregator_test.dart` | New tags are batched into one update per 200 ms | Pass |
| UT-SCN-02 | same | Barcode and text scans are ignored by the RFID aggregator | Pass |
| UT-SCN-03 | same | Tags restored with `markSeen` are not counted again | Pass |
| UT-SCN-04 | same | `reset` forgets seen tags | Pass |
| UT-SCN-05 | `scanner/test/mock_scanner_service_test.dart` | In-range tags are re-read while RFID runs and stop when it stops | Pass |
| UT-SCN-06 | same | Barcode and text scans are emitted; blank text ignored | Pass |
| UT-SCN-07 | same | RFID power is clamped to the device's min/max | Pass |
| UT-SCN-08 | same | Tag locate reports 0–100 proximity and stops on cancel | Pass |
| UT-SCN-09 | same | RSSI → proximity mapping | Pass |
| UT-SCN-10 | same | Trigger press/release events | Pass |
| UT-SCN-11 | same | Scanner cannot be used after dispose | Pass |
| UT-DB-01 | `core/test/outbox_dao_test.dart` | Outbox entry records user, device and timestamp | Pass |
| UT-DB-02 | same | Enqueue is idempotent per `clientRequestId` | Pass |
| UT-DB-03 | same | Failed entries back off before retrying | Pass |
| UT-DB-04 | same | "Retry now" makes failed entries due immediately | Pass |
| UT-DB-05 | same | Successful entries leave the queue | Pass |
| UT-DB-06 | same | Conflicts are not retried and are listed for the user | Pass |
| UT-DB-07 | same | Unsent count covers pending, failed and in-flight | Pass |
| UT-DB-08 | same | In-flight entries are re-queued after an app kill | Pass |
| UT-DB-09 | same | Back-off doubles from 5 s, capped at 15 min | Pass |
| UT-DB-10 | `core/test/settings_dao_test.dart` | Typed settings are stored and overwritten | Pass |
| UT-DB-11 | same | Dates round-trip in UTC | Pass |
| UT-DB-12 | same | Setting changes are streamed | Pass |
| UT-CFG-01 | `core/test/app_config_test.dart` | Defaults run in dev with no backend | Pass |
| UT-CFG-02 | same | Plain HTTP API URL is rejected | Pass |
| UT-CFG-03 | same | Production requires a configured backend | Pass |
| WT-A11Y-01 | `core/test/variance_badge_test.dart` | Status shown with icon + text + semantics label | Pass |
| WT-A11Y-02 | same | 48 dp touch target and text contrast in high-contrast theme | Pass |
| WT-HOME-01 | `mobile/test/features/home_screen_test.dart` | Home shows Inbound, Search, Stocktake and Outbound tiles | Pass |
| WT-HOME-02 | same | Outbound is disabled and announced as "Coming soon" | Pass |
| WT-HOME-03 | same | Home meets tap-target and labelled-control guidelines | Pass |
| WT-HOME-04 | same | Scanner test panel opens and Back returns Home | Pass |
| WT-SCN-01 | `mobile/test/features/scanner_debug_screen_test.dart` | Barcode scan appears in the log | Pass |
| WT-SCN-02 | same | Typed code saved as a text scan | Pass |
| WT-SCN-03 | same | Holding the trigger counts 5 tags once each over 50 raw reads | Pass |
| UT-SHP-01 | `feature/shops/.../DayTest.kt` | Calendar maths: dates round-trip, weekdays, Monday–Sunday weeks | Pass |
| UT-SHP-02 | `feature/shops/.../WarehouseRepositoryTest.kt` | Overview and per-shop totals; scanned never counts extras as progress | Pass |
| UT-SHP-03 | same | Orders per day this week; last week excluded; completing twice keeps the first date | Pass |
| UT-SHP-04 | same | Barcode/SKU scans count every time; RFID tags once; unknown and wrong-shop codes change nothing | Pass |
| WT-SHP-01 | `feature/shops/.../ShopScreensTest.kt` | Shops list, shop details, "+ Scan", typed and hardware scans, Mark done | Pass |
| WT-SHP-02 | same | Reports: day-by-day orders, all-shops table, products-by-shop tab | Pass |
| WT-NAV-01 | `shared/.../BcdsNavHostTest.kt` | Home → Shops → shop details, and Home → Reports | Pass |
| WT-ADM-01 | `admin_web/test/admin_app_test.dart` | Admin portal starts on the landing page | Pass |

## 3. Manual checks

| ID | Check | Result |
|---|---|---|
| MC-01 | Debug APK builds (`flutter build apk --debug`) | see CHANGELOG for the latest milestone |
| MC-02 | App launches on an Android 10+ emulator and the Scanner test panel works | To be recorded in demo rehearsal |
