package com.bcds.wms.core.data.settings

import com.bcds.wms.core.database.dao.SettingsDao
import kotlinx.coroutines.flow.Flow

/** Android settings, stored in the Room key-value table. */
class RoomSettingsStore(private val dao: SettingsDao) : SettingsStore {
    override fun watch(key: String): Flow<String?> = dao.watchString(key)

    override suspend fun set(key: String, value: String) = dao.setString(key, value)
}
