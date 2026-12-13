package com.bcds.wms.feature.shops

/** A shop whose stock is held in the warehouse. */
data class Shop(
    val id: String,
    val name: String,
    /** Where the shop's stock sits in the warehouse, such as "Section A · Bays 1-4". */
    val section: String,
    val contact: String,
)

/** One product line a shop holds in the warehouse, and how much of it has been scanned. */
data class ShopProduct(
    val shopId: String,
    val sku: String,
    val name: String,
    val barcode: String,
    /** RFID tags for this product start with this EPC prefix. */
    val epcPrefix: String,
    val bin: String,
    /** Units that should be in the warehouse. */
    val expected: Int,
    /** Units scanned so far. Can pass [expected] when extra stock is found. */
    val scanned: Int,
) {
    /** Units still to scan. */
    val left: Int get() = (expected - scanned).coerceAtLeast(0)

    /** Scanned units that count towards [expected]. */
    val counted: Int get() = scanned.coerceAtMost(expected)

    /** Units scanned beyond [expected]. */
    val extra: Int get() = (scanned - expected).coerceAtLeast(0)

    val complete: Boolean get() = scanned >= expected

    /** True when [code] is this product's barcode or SKU (any case), or one of its RFID tags. */
    fun matches(code: String): Boolean {
        val c = code.trim()
        return c.equals(barcode, ignoreCase = true) ||
            c.equals(sku, ignoreCase = true) ||
            (epcPrefix.isNotEmpty() && c.length > epcPrefix.length && c.startsWith(epcPrefix, ignoreCase = true))
    }

    /** True when [code] is an RFID tag of this product (not a barcode or SKU). */
    fun isTag(code: String): Boolean =
        code.trim().length > epcPrefix.length && code.trim().startsWith(epcPrefix, ignoreCase = true)
}

/** An order the warehouse fulfils for a shop. */
data class ShopOrder(
    val id: String,
    val shopId: String,
    /** Units in the order. */
    val items: Int,
    val placedOn: Day,
    /** The day the order was done; null while it is still open. */
    val completedOn: Day? = null,
) {
    val done: Boolean get() = completedOn != null
}

/** What happened to the last scan on a shop's screen. */
sealed interface ScanResult {
    val code: String

    /** One unit of [product] was counted. */
    data class Counted(override val code: String, val product: ShopProduct) : ScanResult

    /** This RFID tag was already counted, so it was not counted again. */
    data class AlreadyCounted(override val code: String, val product: ShopProduct) : ScanResult

    /** The product belongs to another shop: put it back with [owner]. */
    data class WrongShop(override val code: String, val product: ShopProduct, val owner: Shop) : ScanResult

    /** No product in the warehouse has this code. */
    data class Unknown(override val code: String) : ScanResult
}

/** Everything the shop screens and reports show. */
data class WarehouseState(
    val shops: List<Shop>,
    val products: List<ShopProduct>,
    val orders: List<ShopOrder>,
    /** RFID tags already counted, so a tag read many times counts once. */
    val countedTags: Set<String> = emptySet(),
    /** The last scan per shop id, shown on that shop's screen. */
    val lastScan: Map<String, ScanResult> = emptyMap(),
) {
    fun shop(id: String): Shop? = shops.firstOrNull { it.id == id }

    fun productsOf(shopId: String): List<ShopProduct> = products.filter { it.shopId == shopId }

    fun ordersOf(shopId: String): List<ShopOrder> = orders.filter { it.shopId == shopId }
}
