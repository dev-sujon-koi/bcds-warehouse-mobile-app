package com.bcds.wms.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bcds.wms.core.database.dao.OutboxDao
import com.bcds.wms.core.database.dao.SettingsDao
import com.bcds.wms.core.database.entity.AlertMessageEntity
import com.bcds.wms.core.database.entity.CapturedEpcEntity
import com.bcds.wms.core.database.entity.GoodsReceiptEntity
import com.bcds.wms.core.database.entity.GoodsReceiptLineEntity
import com.bcds.wms.core.database.entity.ItemEntity
import com.bcds.wms.core.database.entity.KeyValueEntity
import com.bcds.wms.core.database.entity.OutboxEntryEntity
import com.bcds.wms.core.database.entity.StockOnHandEntity
import com.bcds.wms.core.database.entity.StocktakeLineEntity
import com.bcds.wms.core.database.entity.StocktakeSessionEntity
import com.bcds.wms.core.database.entity.StoreEntity

/**
 * The on-device SQLite database: offline cache and sync outbox.
 *
 * After changing an entity, bump [version], add a migration (or an
 * AutoMigration) and commit the new schema JSON from `schemas/`.
 */
@Database(
    entities = [
        StoreEntity::class,
        ItemEntity::class,
        StockOnHandEntity::class,
        GoodsReceiptEntity::class,
        GoodsReceiptLineEntity::class,
        StocktakeSessionEntity::class,
        StocktakeLineEntity::class,
        CapturedEpcEntity::class,
        OutboxEntryEntity::class,
        AlertMessageEntity::class,
        KeyValueEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class BcdsDatabase : RoomDatabase() {
    abstract fun outboxDao(): OutboxDao

    abstract fun settingsDao(): SettingsDao

    companion object {
        const val FILE_NAME = "bcds_wms.db"

        /** Opens the app database. Keep one instance for the app's lifetime. */
        fun create(context: Context): BcdsDatabase =
            Room.databaseBuilder(context, BcdsDatabase::class.java, FILE_NAME)
                .addCallback(RequeueInterruptedWrites)
                .build()
    }

    /** Writes left "in flight" were interrupted by an app kill; queue them again. */
    private object RequeueInterruptedWrites : Callback() {
        override fun onOpen(db: SupportSQLiteDatabase) {
            db.execSQL("UPDATE outbox_entries SET status = 'PENDING' WHERE status = 'IN_FLIGHT'")
        }
    }
}
