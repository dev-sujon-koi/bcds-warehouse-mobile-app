package com.bcds.wms.core.data.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import platform.Foundation.NSUserDefaults

/** iOS settings, stored in NSUserDefaults under a "bcds." prefix. */
class UserDefaultsSettingsStore(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : SettingsStore {

    private val version = MutableStateFlow(0)

    override fun watch(key: String): Flow<String?> =
        version.map { defaults.stringForKey(PREFIX + key) }.distinctUntilChanged()

    override suspend fun set(key: String, value: String) {
        defaults.setObject(value, forKey = PREFIX + key)
        version.update { it + 1 }
    }

    private companion object {
        const val PREFIX = "bcds."
    }
}
