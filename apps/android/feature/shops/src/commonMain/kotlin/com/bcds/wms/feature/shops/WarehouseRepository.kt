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

/**
 * Sample data for demonstrations: eight shops, their products part-way through
 * scanning, and orders for the two weeks before [today] and the current week.
 * The same date always gives the same data.
 */
fun demoWarehouse(today: Day): WarehouseState {
    val shops = mutableListOf<Shop>()
    val products = mutableListOf<ShopProduct>()

    fun shop(id: String, name: String, section: String, contact: String, bay: String, vararg lines: Line) {
        shops += Shop(id, name, section, contact)
        lines.forEachIndexed { index, line ->
            val n = products.size + 11
            products += ShopProduct(
                shopId = id,
                sku = line.sku,
                name = line.name,
                barcode = "93000000${n.toString().padStart(5, '0')}",
                epcPrefix = "E280116000${n.toString().padStart(2, '0')}",
                bin = "$bay-${(index + 1).toString().padStart(2, '0')}",
                expected = line.expected,
                scanned = line.scanned,
            )
        }
    }

    shop(
        "northside", "Northside Apparel", "Section A · Bays 1-4", "Priya Sharma · 0491 570 006", "A",
        Line("TEE-NVY-M", "Cotton crew tee, navy, M", 120, 120),
        Line("TEE-NVY-L", "Cotton crew tee, navy, L", 96, 96),
        Line("JKT-DEN-M", "Denim jacket, classic, M", 40, 32),
        Line("CHN-KHK-32", "Slim chino, khaki, 32", 64, 64),
        Line("HDY-GRY-L", "Pullover hoodie, grey, L", 55, 41),
        Line("CAP-BLK", "Twill cap, black", 80, 81),
    )
    shop(
        "harbour", "Harbour Homewares", "Section B · Bays 5-8", "Leo Martins · 0491 570 156", "B",
        Line("MUG-WHT-350", "Stoneware mug, white, 350 ml", 144, 144),
        Line("PLT-DIN-27", "Dinner plate, 27 cm", 120, 96),
        Line("TWL-BTH-GRY", "Bath towel, charcoal", 90, 90),
        Line("PAN-NS-28", "Non-stick frypan, 28 cm", 36, 36),
        Line("GLS-TMB-6", "Tumbler glass, set of 6", 48, 30),
        Line("KNF-BLK-5", "Knife block set, 5 piece", 24, 0),
    )
    shop(
        "citysports", "City Sports", "Section C · Bays 9-12", "Amira Haddad · 0491 570 157", "C",
        Line("BAL-FTB-5", "Match football, size 5", 60, 60),
        Line("BTL-H2O-750", "Insulated bottle, 750 ml", 150, 132),
        Line("MAT-YGA-6", "Yoga mat, 6 mm", 72, 72),
        Line("SHO-RUN-9", "Running shoe, US 9", 45, 45),
        Line("DMB-HEX-10", "Hex dumbbell, 10 kg", 30, 22),
        Line("RKT-TNS-PRO", "Tennis racquet, pro", 20, 20),
    )
    shop(
        "pantry", "Corner Pantry", "Section D · Bays 13-15", "Thomas Nguyen · 0491 570 158", "D",
        Line("RCE-BSM-5KG", "Basmati rice, 5 kg", 100, 100),
        Line("OIL-OLV-2L", "Extra virgin olive oil, 2 L", 72, 72),
        Line("PST-PNN-500", "Penne pasta, 500 g", 240, 216),
        Line("COF-BN-1KG", "Coffee beans, 1 kg", 60, 60),
        Line("TOM-CAN-400", "Diced tomatoes, 400 g", 288, 288),
    )
    shop(
        "metro", "Metro Stationery", "Section E · Bays 16-18", "Grace Okafor · 0491 570 159", "E",
        Line("PEN-BLU-12", "Ballpoint pen, blue, box of 12", 160, 160),
        Line("NTB-A4-120", "A4 notebook, 120 pages", 200, 175),
        Line("LBL-SHF-50", "Shelf label roll, 50 mm", 60, 60),
        Line("PPR-A4-500", "Copy paper A4, ream", 180, 180),
        Line("STP-HVY", "Heavy-duty stapler", 25, 18),
    )
    shop(
        "summit", "Summit Electronics", "Section F · Bays 19-22", "Daniel Reyes · 0491 570 110", "F",
        Line("HDP-BT-NC", "Wireless headphones", 48, 48),
        Line("SPK-PRT-20", "Portable speaker, 20 W", 36, 33),
        Line("CHG-USBC-65", "USB-C charger, 65 W", 120, 120),
        Line("CBL-HDMI-2M", "HDMI cable, 2 m", 150, 150),
        Line("MSE-WL-ERG", "Wireless ergonomic mouse", 64, 52),
    )
    shop(
        "greenleaf", "GreenLeaf Pharmacy", "Section G · Bays 23-25", "Hannah Weiss · 0491 570 313", "G",
        Line("VIT-C-1000", "Vitamin C 1000 mg, 60 tablets", 130, 130),
        Line("SUN-SPF50", "Sunscreen SPF 50+, 200 ml", 96, 96),
        Line("SAN-HND-500", "Hand sanitiser, 500 ml", 110, 104),
        Line("BND-ADH-100", "Adhesive dressings, box of 100", 75, 75),
        Line("THM-DIG", "Digital thermometer", 40, 40),
    )
    shop(
        "littlesteps", "Little Steps Kids", "Section H · Bays 26-28", "Sofia Rossi · 0491 570 737", "H",
        Line("TOY-BLK-100", "Building blocks, 100 piece", 54, 54),
        Line("BKP-KID-BLU", "Children's backpack, blue", 42, 36),
        Line("PJM-KID-6", "Cotton pyjama set, age 6", 68, 68),
        Line("BTL-SIP-350", "Sipper bottle, 350 ml", 90, 84),
        Line("PZL-WD-48", "Wooden puzzle, 48 piece", 33, 33),
    )

    // Orders completed per weekday, Monday first: busier mid-week, quieter at weekends.
    val perDay = listOf(14, 17, 19, 16, 21, 11, 8)
    val ids = shops.map { it.id }
    var number = 7001
    val orders = buildList {
        val first = today.weekStart - 14
        for (offset in 0..(today.epochDay - first.epochDay)) {
            val day = first + offset
            // Each week is a little busier than the one before it.
            val count = perDay[day.dayOfWeek - 1] - 2 + offset / 7
            repeat(count) { i ->
                val shopId = ids[(i * 3 + offset) % ids.size]
                add(ShopOrder("SO-${number++}", shopId, items = 8 + (i * 7 + offset * 5) % 33, placedOn = day - (1 + i % 2), completedOn = day))
            }
        }
        repeat(18) { i ->
            val shopId = ids[(i * 5) % ids.size]
            add(ShopOrder("SO-${number++}", shopId, items = 6 + (i * 11) % 29, placedOn = today - i % 3))
        }
    }
    return WarehouseState(shops, products, orders)
}

private data class Line(val sku: String, val name: String, val expected: Int, val scanned: Int)
