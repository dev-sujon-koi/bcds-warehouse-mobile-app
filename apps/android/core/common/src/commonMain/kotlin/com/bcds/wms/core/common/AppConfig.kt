package com.bcds.wms.core.common

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** Deployment environment the build targets. */
enum class AppEnvironment { DEV, STAGING, PROD }

/** Which scanner implementation to use. [AUTO] detects the device at startup. */
enum class ScannerOverride { AUTO, ZEBRA, CAMERA, MOCK }

/**
 * Runtime configuration. The app module builds this from BuildConfig fields,
 * which come from `config/<env>.properties` or `-Pbcds.*` Gradle properties.
 * Nothing secret lives here: the Supabase publishable key is meant for apps.
 * The database password and secret keys must never be put in the app.
 */
data class AppConfig(
    val environment: AppEnvironment = AppEnvironment.DEV,
    /** Supabase project URL. Empty means no backend; the app uses local demo data. */
    val supabaseUrl: String = "",
    /** Supabase publishable (client) key. */
    val supabasePublishableKey: String = "",
    val scannerOverride: ScannerOverride = ScannerOverride.AUTO,
    /** Idle time before the user must log in again. */
    val sessionTimeout: Duration = 15.minutes,
) {
    val isBackendConfigured: Boolean
        get() = supabaseUrl.isNotBlank() && supabasePublishableKey.isNotBlank()

    /** Returns a list of problems; empty when the config is usable. */
    fun validate(): List<String> = buildList {
        if (supabaseUrl.isNotBlank() && !supabaseUrl.startsWith("https://")) {
            add("Supabase URL must use HTTPS.")
        }
        if (supabasePublishableKey.startsWith("sb_secret_")) {
            add("Use the Supabase publishable key, never a secret key.")
        }
        if (environment == AppEnvironment.PROD && !isBackendConfigured) {
            add("Production builds need the Supabase URL and publishable key.")
        }
        if (!sessionTimeout.isPositive()) {
            add("Session timeout must be positive.")
        }
    }

    companion object {
        /** Parses an enum name case-insensitively, falling back to [default]. */
        inline fun <reified T : Enum<T>> parseEnum(raw: String, default: T): T =
            enumValues<T>().firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: default
    }
}
