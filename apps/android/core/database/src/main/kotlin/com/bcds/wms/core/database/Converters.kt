package com.bcds.wms.core.database

import androidx.room.TypeConverter
import java.time.Instant

/** Stores [Instant] as epoch milliseconds (UTC). Enums are stored by name by Room. */
internal class Converters {
    @TypeConverter
    fun instantToMillis(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun millisToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)
}
