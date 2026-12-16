package com.bcds.wms

import androidx.compose.ui.window.ComposeUIViewController
import com.bcds.wms.core.common.AppConfig
import com.bcds.wms.core.data.session.WallClockTimeSource
import com.bcds.wms.core.data.settings.UserDefaultsSettingsStore
import com.bcds.wms.navigation.BcdsRoot
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi

// One graph per app process, like BcdsApplication on Android.
@OptIn(ExperimentalNativeApi::class)
private val graph: AppGraph by lazy {
    AppGraph(
        // No backend settings on iOS yet, so only the demo account signs in.
        config = AppConfig(),
        settingsStore = UserDefaultsSettingsStore(),
        sessionClock = WallClockTimeSource,
        showDebugTools = Platform.isDebugBinary,
        exporter = ShareSheetFileExporter(),
    )
}

/** Entry point called from Swift: `MainViewControllerKt.MainViewController()`. */
fun MainViewController(): UIViewController = ComposeUIViewController { BcdsRoot(graph) }
