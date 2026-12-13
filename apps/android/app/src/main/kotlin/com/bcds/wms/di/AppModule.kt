package com.bcds.wms.di

import com.bcds.wms.core.common.AppConfig
import com.bcds.wms.core.common.AppEnvironment
import com.bcds.wms.core.common.ScannerOverride
import kotlin.time.Duration.Companion.minutes

/** Maps raw BuildConfig strings to a validated [AppConfig]. */
internal fun appConfigFromBuildConfig(
    env: String,
    supabaseUrl: String,
    supabasePublishableKey: String,
    scanner: String,
    sessionTimeoutMinutes: Int,
): AppConfig {
    val config = AppConfig(
        environment = AppConfig.parseEnum(env, AppEnvironment.DEV),
        supabaseUrl = supabaseUrl.trim().trimEnd('/'),
        supabasePublishableKey = supabasePublishableKey.trim(),
        scannerOverride = AppConfig.parseEnum(scanner, ScannerOverride.AUTO),
        sessionTimeout = sessionTimeoutMinutes.minutes,
    )
    val problems = config.validate()
    check(problems.isEmpty()) { "Invalid build configuration: ${problems.joinToString(" ")}" }
    return config
}
