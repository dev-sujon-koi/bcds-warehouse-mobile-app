package com.bcds.wms

import com.bcds.wms.core.common.AppConfig
import com.bcds.wms.core.common.FileExporter
import com.bcds.wms.core.data.auth.createAuthRepository
import com.bcds.wms.core.data.session.SessionManager
import com.bcds.wms.core.data.settings.SettingsStore
import com.bcds.wms.core.data.settings.UserPreferences
import com.bcds.wms.feature.floor.FloorRepository
import com.bcds.wms.feature.shops.WarehouseRepository
import com.bcds.wms.scanner.ScannerService
import com.bcds.wms.scanner.mock.MockScannerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlin.time.TimeSource

/**
 * Every app-wide service, created once at startup by the platform entry
 * point (BcdsApplication on Android, MainViewController on iOS).
 *
 * @param settingsStore where device settings are saved on this platform.
 * @param sessionClock a clock that keeps running while the device sleeps,
 *   so the idle sign-out still applies after the screen was off.
 * @param showDebugTools shows the scanner test panel (debug builds only).
 * @param exporter saves or shares exported reports on this platform.
 */
class AppGraph(
    val config: AppConfig,
    settingsStore: SettingsStore,
    sessionClock: TimeSource,
    val showDebugTools: Boolean,
    val exporter: FileExporter = FileExporter.Unavailable,
) {
    /** Lives as long as the app, for hardware and sync work. */
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Until the Zebra and camera scanners arrive (milestone M6) every build
     * uses the mock scanner, driven from the scanner test panel.
     */
    val scanner: ScannerService = MockScannerService(scope)

    val sessionManager = SessionManager(
        repository = createAuthRepository(config),
        idleTimeout = config.sessionTimeout,
        scope = scope,
        timeSource = sessionClock,
    )

    val preferences = UserPreferences(settingsStore)

    val floor = FloorRepository()

    /** Shops in the warehouse, their products and orders, for the shop screens and reports. */
    val warehouse = WarehouseRepository()
}
