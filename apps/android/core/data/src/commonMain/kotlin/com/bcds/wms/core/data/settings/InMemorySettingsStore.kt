package com.bcds.wms.core.data.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Settings that last only while the app runs, for tests and previews. */
class InMemorySettingsStore : SettingsStore {
    private val values = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun watch(key: String): Flow<String?> = values.map { it[key] }.distinctUntilChanged()

    override suspend fun set(key: String, value: String) = values.update { it + (key to value) }
}
