package com.bcds.wms.core.data.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AccountSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val highContrast: Boolean = false,
    val rfidPower: Int = 27,
    val scanBeep: Boolean = true,
    val scanVibrate: Boolean = true,
    val displayName: String = "",
)

class UserPreferences(
    private val store: SettingsStore,
) {
    fun watch(): Flow<AccountSettings> {
        val appearance = combine(
            store.watch(Keys.THEME_MODE),
            store.watch(Keys.HIGH_CONTRAST),
            store.watch(Keys.RFID_POWER),
        ) { theme, contrast, power -> Triple(theme, contrast, power) }
        val scanner = combine(
            store.watch(Keys.SCAN_BEEP),
            store.watch(Keys.SCAN_VIBRATE),
            store.watch(Keys.DISPLAY_NAME),
        ) { beep, vibrate, name -> Triple(beep, vibrate, name) }
        return combine(appearance, scanner) { (theme, contrast, power), (beep, vibrate, name) ->
            AccountSettings(
                themeMode = theme?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
                highContrast = contrast?.toBooleanStrictOrNull() == true,
                rfidPower = power?.toIntOrNull()?.coerceIn(10, 30) ?: 27,
                scanBeep = beep?.toBooleanStrictOrNull() != false,
                scanVibrate = vibrate?.toBooleanStrictOrNull() != false,
                displayName = name.orEmpty(),
            )
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) = store.set(Keys.THEME_MODE, mode.name)

    suspend fun setHighContrast(enabled: Boolean) = store.set(Keys.HIGH_CONTRAST, enabled.toString())

    suspend fun setRfidPower(power: Int) = store.set(Keys.RFID_POWER, power.coerceIn(10, 30).toString())

    suspend fun setScanBeep(enabled: Boolean) = store.set(Keys.SCAN_BEEP, enabled.toString())

    suspend fun setScanVibrate(enabled: Boolean) = store.set(Keys.SCAN_VIBRATE, enabled.toString())

    suspend fun setDisplayName(name: String) = store.set(Keys.DISPLAY_NAME, name.trim())

    // Same names as SettingKeys in :core:database, so settings saved before
    // the multiplatform move are still read on Android.
    private object Keys {
        const val RFID_POWER = "rfid_power"
        const val SCAN_BEEP = "scan_beep"
        const val SCAN_VIBRATE = "scan_vibrate"
        const val HIGH_CONTRAST = "high_contrast"
        const val THEME_MODE = "theme_mode"
        const val DISPLAY_NAME = "display_name"
    }
}
