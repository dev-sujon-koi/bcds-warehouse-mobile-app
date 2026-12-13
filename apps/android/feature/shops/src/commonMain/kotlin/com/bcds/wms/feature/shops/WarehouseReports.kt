package com.bcds.wms.feature.shops

/** Scanning and order totals for one shop. */
data class ShopSummary(
    val shop: Shop,
    /** Product lines the shop holds. */
    val productLines: Int,
    /** Product lines fully scanned. */
    val linesComplete: Int,
    val expectedUnits: Int,
    /** Scanned units that count towards [expectedUnits]. */
    val scannedUnits: Int,
    val leftUnits: Int,
    /** Units scanned beyond what was expected. */
    val extraUnits: Int,
    val ordersDoneToday: Int,
    val ordersDoneThisWeek: Int,
    val openOrders: Int,
) {
    /** Product lines that still need scanning. */
    val linesLeft: Int get() = productLines - linesComplete

    /** 0 to 1: how much of the expected stock is scanned. */
    val progress: Float get() = if (expectedUnits == 0) 1f else scannedUnits.toFloat() / expectedUnits
}

/** Orders done on one day. */
data class DailyOrders(val day: Day, val done: Int, val units: Int)

/** The whole warehouse: totals, each shop, and orders done day by day this week. */
data class WarehouseSummary(
    val today: Day,
    val shops: List<ShopSummary>,
    /** Monday to Sunday of the week that holds [today]. */
    val week: List<DailyOrders>,
) {
    val shopCount: Int get() = shops.size
    val productLines: Int get() = shops.sumOf { it.productLines }
    val linesComplete: Int get() = shops.sumOf { it.linesComplete }
    val linesLeft: Int get() = productLines - linesComplete
    val expectedUnits: Int get() = shops.sumOf { it.expectedUnits }
    val scannedUnits: Int get() = shops.sumOf { it.scannedUnits }
    val leftUnits: Int get() = shops.sumOf { it.leftUnits }
    val extraUnits: Int get() = shops.sumOf { it.extraUnits }
    val ordersDoneToday: Int get() = shops.sumOf { it.ordersDoneToday }
    val ordersDoneThisWeek: Int get() = week.sumOf { it.done }
    val openOrders: Int get() = shops.sumOf { it.openOrders }
    val progress: Float get() = if (expectedUnits == 0) 1f else scannedUnits.toFloat() / expectedUnits
}

/** Totals for [shop] as of [today]. */
fun WarehouseState.summaryOf(shop: Shop, today: Day): ShopSummary {
    val products = productsOf(shop.id)
    val orders = ordersOf(shop.id)
    val week = today.weekStart..today.weekStart + 6
    return ShopSummary(
        shop = shop,
        productLines = products.size,
        linesComplete = products.count { it.complete },
        expectedUnits = products.sumOf { it.expected },
        scannedUnits = products.sumOf { it.counted },
        leftUnits = products.sumOf { it.left },
        extraUnits = products.sumOf { it.extra },
        ordersDoneToday = orders.count { it.completedOn == today },
        ordersDoneThisWeek = orders.count { it.completedOn != null && it.completedOn in week },
        openOrders = orders.count { !it.done },
    )
}

/** Orders done on each day, Monday to Sunday, of the week that holds [day]. */
fun WarehouseState.dailyOrders(day: Day): List<DailyOrders> = day.week.map { date ->
    val done = orders.filter { it.completedOn == date }
    DailyOrders(date, done.size, done.sumOf { it.items })
}

/** The warehouse report as of [today]. */
fun WarehouseState.summary(today: Day): WarehouseSummary = WarehouseSummary(
    today = today,
    shops = shops.map { summaryOf(it, today) },
    week = dailyOrders(today),
)
