package com.bcds.wms.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.bcds.wms.core.database.entity.KeyValueEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant

/** Keys for values stored through [SettingsDao]. */
object SettingKeys {
    const val RFID_POWER = "rfid_power"
    const val SCAN_BEEP = "scan_beep"
    const val SCAN_VIBRATE = "scan_vibrate"
    const val TEXT_SCALE = "text_scale"
    const val HIGH_CONTRAST = "high_contrast"
    const val THEME_MODE = "theme_mode"
    const val DISPLAY_NAME = "display_name"
    const val LAST_SYNC_AT = "last_sync_at"
    const val DEVICE_ID = "device_id"
}

/** Simple typed key-value store for device settings. */
@Dao
abstract class SettingsDao {

    @Query("SELECT value FROM key_values WHERE `key` = :key")
    abstract suspend fun getString(key: String): String?

    @Query("SELECT value FROM key_values WHERE `key` = :key")
    abstract fun watchString(key: String): Flow<String?>

    @Upsert
    protected abstract suspend fun upsert(entry: KeyValueEntity)

    suspend fun setString(key: String, value: String) = upsert(KeyValueEntity(key, value))

    @Query("DELETE FROM key_values WHERE `key` = :key")
    abstract suspend fun remove(key: String)

    suspend fun getInt(key: String): Int? = getString(key)?.toIntOrNull()

    suspend fun setInt(key: String, value: Int) = setString(key, value.toString())

    suspend fun getFloat(key: String): Float? = getString(key)?.toFloatOrNull()

    suspend fun setFloat(key: String, value: Float) = setString(key, value.toString())

    suspend fun getBoolean(key: String): Boolean? = getString(key)?.toBooleanStrictOrNull()

    fun watchBoolean(key: String): Flow<Boolean?> = watchString(key).map { it?.toBooleanStrictOrNull() }

    suspend fun setBoolean(key: String, value: Boolean) = setString(key, value.toString())

    suspend fun getInstant(key: String): Instant? = getString(key)?.let(::parseInstant)

    fun watchInstant(key: String): Flow<Instant?> = watchString(key).map { it?.let(::parseInstant) }

    suspend fun setInstant(key: String, value: Instant) = setString(key, value.toString())

    private fun parseInstant(raw: String): Instant? = runCatching { Instant.parse(raw) }.getOrNull()
}
