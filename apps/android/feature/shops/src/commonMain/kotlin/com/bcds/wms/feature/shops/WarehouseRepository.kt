package com.bcds.wms.feature.shops

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The warehouse's shops, their products and orders. Demo data held in memory
 * until the Supabase tables arrive; keep one instance for the app's lifetime.
 *
 * @param today the current date; tests pass a fixed one.
 */
class WarehouseRepository(
    private val today: () -> Day = Day::today,
    initial: WarehouseState = demoWarehouse(today()),
) {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<WarehouseState> = _state.asStateFlow()

    fun today(): Day = today.invoke()

    /** The report as of today. */
    fun summary(): WarehouseSummary = state.value.summary(today())

    /** Counts one unit of [sku] in [shopId] (the "+ Scan" button). */
    fun scanProduct(shopId: String, sku: String) = _state.update { state ->
        val product = state.products.firstOrNull { it.shopId == shopId && it.sku == sku } ?: return@update state
        state.withCount(product).copy(lastScan = state.lastScan + (shopId to ScanResult.Counted(sku, product.plusOne())))
    }

    /**
     * Counts a scanned barcode, SKU or RFID tag against [shopId]'s products.
     * An RFID tag counts once however often it is read; a barcode counts
     * every time it is scanned.
     */
    fun scanCode(shopId: String, code: String): ScanResult {
        val trimmed = code.trim()
        var result: ScanResult = ScanResult.Unknown(trimmed)
        _state.update { state ->
            val inShop = state.productsOf(shopId).firstOrNull { it.matches(trimmed) }
            val tagKey = trimmed.uppercase()
            result = when {
                inShop == null -> {
                    val elsewhere = state.products.firstOrNull { it.matches(trimmed) }
                    val owner = elsewhere?.let { state.shop(it.shopId) }
                    if (elsewhere != null && owner != null) {
                        ScanResult.WrongShop(trimmed, elsewhere, owner)
                    } else {
                        ScanResult.Unknown(trimmed)
                    }
                }
                inShop.isTag(trimmed) && tagKey in state.countedTags -> ScanResult.AlreadyCounted(trimmed, inShop)
                else -> ScanResult.Counted(trimmed, inShop.plusOne())
            }
            val counted = result as? ScanResult.Counted
            val next = if (counted != null && inShop != null) {
                state.withCount(inShop).let { if (inShop.isTag(trimmed)) it.copy(countedTags = it.countedTags + tagKey) else it }
            } else {
                state
            }
            next.copy(lastScan = next.lastScan + (shopId to result))
        }
        return result
    }

    /** Marks [orderId] done today. Orders already done keep their date. */
    fun completeOrder(orderId: String) = _state.update { state ->
        val day = today()
        state.copy(orders = state.orders.map { if (it.id == orderId && !it.done) it.copy(completedOn = day) else it })
    }

    private fun WarehouseState.withCount(product: ShopProduct) = copy(
        products = products.map {
            if (it.shopId == product.shopId && it.sku == product.sku) it.plusOne() else it
        },
    )

    private fun ShopProduct.plusOne() = copy(scanned = scanned + 1)
}

/** Five shops with products part-way through scanning, and orders around [today]. */
fun demoWarehouse(today: Day): WarehouseState {
    val shops = listOf(
        Shop("northside", "Northside Apparel", "Section A · Bays 1-4", "Priya, 0400 111 201"),
        Shop("harbour", "Harbour Homewares", "Section B · Bays 5-8", "Leo, 0400 111 202"),
        Shop("citysports", "City Sports", "Section C · Bays 9-12", "Amira, 0400 111 203"),
        Shop("pantry", "Corner Pantry", "Section D · Bays 13-15", "Tom, 0400 111 204"),
        Shop("metro", "Metro Stationery", "Section E · Bays 16-18", "Grace, 0400 111 205"),
    )

    fun product(shop: String, sku: String, name: String, n: Int, bin: String, expected: Int, scanned: Int) =
        ShopProduct(
            shopId = shop,
            sku = sku,
            name = name,
            barcode = "93000000${n.toString().padStart(5, '0')}",
            epcPrefix = "E280116000${n.toString().padStart(2, '0')}",
            bin = bin,
            expected = expected,
            scanned = scanned,
        )

    val products = listOf(
        product("northside", "TEE-NVY-M", "Navy tee, medium", 11, "A-01", 24, 24),
        product("northside", "TEE-NVY-L", "Navy tee, large", 12, "A-02", 18, 10),
        product("northside", "JKT-DEN-M", "Denim jacket, medium", 13, "A-03", 12, 0),
        product("northside", "CAP-BLK", "Black cap", 14, "A-04", 40, 41),
        product("harbour", "MUG-WHT", "White mug 350ml", 21, "B-05", 60, 60),
        product("harbour", "TWL-BTH", "Bath towel", 22, "B-06", 30, 12),
        product("harbour", "PLT-DIN", "Dinner plate", 23, "B-07", 48, 0),
        product("citysports", "BAL-FTB", "Football size 5", 31, "C-09", 20, 20),
        product("citysports", "BTL-H2O", "Water bottle 750ml", 32, "C-10", 50, 35),
        product("citysports", "MAT-YGA", "Yoga mat", 33, "C-11", 15, 15),
        product("citysports", "SHO-RUN-9", "Running shoe, size 9", 34, "C-12", 16, 4),
        product("pantry", "RCE-5KG", "Rice 5kg", 41, "D-13", 25, 25),
        product("pantry", "OIL-2L", "Olive oil 2L", 42, "D-14", 18, 18),
        product("pantry", "PST-500", "Pasta 500g", 43, "D-15", 80, 52),
        product("metro", "PEN-BLU", "Blue pen, box of 12", 51, "E-16", 36, 36),
        product("metro", "NTB-A4", "A4 notebook", 52, "E-17", 45, 20),
        product("metro", "LBL-50", "Shelf label roll", 53, "E-18", 6, 0),
    )

    val monday = today.weekStart
    // Done orders on each day of this week up to today, plus last week's for contrast.
    val doneOffsets = listOf(
        "northside" to listOf(0, 1, 2, 4),
        "harbour" to listOf(0, 3),
        "citysports" to listOf(1, 2, 2, 5),
        "pantry" to listOf(0, 1, 3, 4, 6),
        "metro" to listOf(2, 5),
    )
    var next = 7001
    val orders = buildList {
        doneOffsets.forEach { (shop, offsets) ->
            offsets.map { monday + it }.filter { it <= today }.forEach { day ->
                add(ShopOrder("SO-${next++}", shop, items = 6 + next % 9, placedOn = day - 1, completedOn = day))
            }
            add(ShopOrder("SO-${next++}", shop, items = 10, placedOn = monday - 5, completedOn = monday - 3))
        }
        listOf("northside", "harbour", "harbour", "citysports", "metro").forEach { shop ->
            add(ShopOrder("SO-${next++}", shop, items = 4 + next % 7, placedOn = today))
        }
    }
    return WarehouseState(shops, products, orders)
}
