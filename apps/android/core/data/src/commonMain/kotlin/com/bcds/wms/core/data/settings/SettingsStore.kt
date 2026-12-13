package com.bcds.wms.core.data.settings

import kotlinx.coroutines.flow.Flow

/**
 * Device-local string settings. Android keeps them in the Room key-value
 * table; iOS uses NSUserDefaults.
 */
interface SettingsStore {
    /** Emits the current value (null when unset) and every later change. */
    fun watch(key: String): Flow<String?>

    suspend fun set(key: String, value: String)
}
