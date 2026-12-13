package com.bcds.wms.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.bcds.wms.core.model.OutboxOperation
import com.bcds.wms.core.model.OutboxStatus
import com.bcds.wms.core.model.ReceiptStatus
import com.bcds.wms.core.model.StocktakeStatus
import java.time.Instant

// Local cache of server data plus the offline outbox. Screens read only from
// these tables; the sync worker keeps them up to date. IDs are the server's
// string IDs so rows can be matched during sync. Quantities are validated
// (non-negative) by the repositories before they are written.

/** A warehouse or store. */
@Entity(tableName = "stores")
data class StoreEntity(
    @PrimaryKey val id: String,
    val name: String,
    val managerEmail: String?,
    val updatedAt: Instant,
)

/** Product master data. */
@Entity(
    tableName = "items",
    indices = [Index(value = ["sku"], unique = true), Index("barcode"), Index("epcPrefix")],
)
data class ItemEntity(
    @PrimaryKey val id: String,
    val sku: String,
    val sapSku: String,
    val barcode: String?,
    /** Upper-case hex prefix shared by every RFID tag of this item. */
    val epcPrefix: String?,
    val description: String,
    @ColumnInfo(defaultValue = "EA") val unitOfMeasure: String = "EA",
    val updatedAt: Instant,
)

/** Quantity of an item held at a store. */
@Entity(
    tableName = "stock_on_hand",
    primaryKeys = ["storeId", "itemId"],
    foreignKeys = [
        ForeignKey(entity = StoreEntity::class, parentColumns = ["id"], childColumns = ["storeId"]),
        ForeignKey(entity = ItemEntity::class, parentColumns = ["id"], childColumns = ["itemId"]),
    ],
    indices = [Index("itemId")],
)
data class StockOnHandEntity(
    val storeId: String,
    val itemId: String,
    val quantity: Int,
    val updatedAt: Instant,
)

/** An inbound delivery to be received, numbered like `33xxxxxx`. */
@Entity(
    tableName = "goods_receipts",
    foreignKeys = [
        ForeignKey(entity = StoreEntity::class, parentColumns = ["id"], childColumns = ["storeId"]),
    ],
    indices = [Index(value = ["receiptNumber"], unique = true), Index(value = ["storeId", "status"])],
)
data class GoodsReceiptEntity(
    @PrimaryKey val id: String,
    val receiptNumber: String,
    val storeId: String,
    val status: ReceiptStatus,
    val supplierName: String?,
    val expectedDate: Instant?,
    /** Server version, used to detect conflicts (the server wins). */
    @ColumnInfo(defaultValue = "1") val version: Int = 1,
    val updatedAt: Instant,
)

/** One expected item on a goods receipt. */
@Entity(
    tableName = "goods_receipt_lines",
    foreignKeys = [
        ForeignKey(
            entity = GoodsReceiptEntity::class,
            parentColumns = ["id"],
            childColumns = ["receiptId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(entity = ItemEntity::class, parentColumns = ["id"], childColumns = ["itemId"]),
    ],
    indices = [Index("receiptId"), Index("itemId")],
)
data class GoodsReceiptLineEntity(
    @PrimaryKey val id: String,
    val receiptId: String,
    val itemId: String,
    val expectedQty: Int,
    @ColumnInfo(defaultValue = "0") val scannedQty: Int = 0,
    /** Required when scannedQty differs from expectedQty (missing/damaged). */
    val exceptionNote: String? = null,
)

/** A store-wide stock count started on this device. */
@Entity(
    tableName = "stocktake_sessions",
    foreignKeys = [
        ForeignKey(entity = StoreEntity::class, parentColumns = ["id"], childColumns = ["storeId"]),
    ],
    indices = [Index("storeId")],
)
data class StocktakeSessionEntity(
    @PrimaryKey val id: String,
    val storeId: String,
    val status: StocktakeStatus,
    val userId: String,
    val deviceId: String,
    val startedAt: Instant,
    val submittedAt: Instant? = null,
    /** Scans of items that are not in stock on hand (ignored, but counted). */
    @ColumnInfo(defaultValue = "0") val ignoredScans: Int = 0,
)

/** Expected vs counted quantity for one item in a stocktake. */
@Entity(
    tableName = "stocktake_lines",
    primaryKeys = ["sessionId", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = StocktakeSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(entity = ItemEntity::class, parentColumns = ["id"], childColumns = ["itemId"]),
    ],
    indices = [Index("itemId")],
)
data class StocktakeLineEntity(
    val sessionId: String,
    val itemId: String,
    val expectedQty: Int,
    @ColumnInfo(defaultValue = "0") val countedQty: Int = 0,
)

/**
 * RFID tags already counted for a receipt or stocktake. Keeps RFID counts
 * de-duplicated across app restarts.
 */
@Entity(
    tableName = "captured_epcs",
    primaryKeys = ["contextId", "epc"],
    foreignKeys = [
        ForeignKey(entity = ItemEntity::class, parentColumns = ["id"], childColumns = ["itemId"]),
    ],
    indices = [Index("itemId")],
)
data class CapturedEpcEntity(
    /** Goods receipt ID or stocktake session ID. */
    val contextId: String,
    val epc: String,
    val itemId: String,
    val capturedAt: Instant,
)

/**
 * A write waiting to reach the server. Every entry records who made the
 * change, on which device, and when.
 */
@Entity(
    tableName = "outbox_entries",
    indices = [Index(value = ["clientRequestId"], unique = true), Index(value = ["status", "nextAttemptAt"])],
)
data class OutboxEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Sent with the request so the server can ignore duplicates. */
    val clientRequestId: String,
    val operation: OutboxOperation,
    /** The receipt or stocktake the write belongs to. */
    val entityId: String,
    /** JSON request body. */
    val payload: String,
    val status: OutboxStatus,
    @ColumnInfo(defaultValue = "0") val attempts: Int = 0,
    val lastError: String? = null,
    val userId: String,
    val deviceId: String,
    val createdAt: Instant,
    val nextAttemptAt: Instant,
)

/** Push notifications and server alerts shown to the user. */
@Entity(tableName = "alert_messages")
data class AlertMessageEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val receivedAt: Instant,
    @ColumnInfo(defaultValue = "0") val isRead: Boolean = false,
)

/** Small device-level settings (RFID power, last sync time, toggles). */
@Entity(tableName = "key_values")
data class KeyValueEntity(
    @PrimaryKey val key: String,
    val value: String,
)
