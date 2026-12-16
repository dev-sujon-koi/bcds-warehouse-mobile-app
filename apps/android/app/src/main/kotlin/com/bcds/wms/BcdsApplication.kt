package com.bcds.wms

import android.app.Application
import com.bcds.wms.core.data.session.ElapsedRealtimeTimeSource
import com.bcds.wms.core.data.settings.RoomSettingsStore
import com.bcds.wms.core.database.BcdsDatabase
import com.bcds.wms.di.appConfigFromBuildConfig

/** Application entry point; owns the app-wide [AppGraph]. */
class BcdsApplication : Application() {

    val graph: AppGraph by lazy {
        AppGraph(
            config = appConfigFromBuildConfig(
                env = BuildConfig.APP_ENV,
                supabaseUrl = BuildConfig.SUPABASE_URL,
                supabasePublishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
                scanner = BuildConfig.SCANNER,
                sessionTimeoutMinutes = BuildConfig.SESSION_TIMEOUT_MINUTES,
            ),
            settingsStore = RoomSettingsStore(BcdsDatabase.create(this).settingsDao()),
            sessionClock = ElapsedRealtimeTimeSource,
            showDebugTools = BuildConfig.DEBUG,
            exporter = DownloadsFileExporter(this),
        )
    }
}
