package com.bcds.wms.feature.shops

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WarehouseRepositoryTest {

    /** Thursday: Monday to Thursday of the demo week have orders done. */
    private val thursday = Day.of(2026, 12, 10)
    private val repository = WarehouseRepository(today = { thursday }, initial = testWarehouse(thursday))

    private fun product(shopId: String, sku: String) =
        repository.state.value.products.single { it.shopId == shopId && it.sku == sku }

    @Test
    fun `overview counts shops, products and units`() {
        val summary = repository.summary()
        assertThat(summary.shopCount).isEqualTo(5)
        assertThat(summary.productLines).isEqualTo(17)
        assertThat(summary.expectedUnits).isEqualTo(543)
        assertThat(summary.scannedUnits).isEqualTo(371)
        assertThat(summary.leftUnits).isEqualTo(172)
        assertThat(summary.extraUnits).isEqualTo(1)
        assertThat(summary.linesComplete).isEqualTo(8)
        assertThat(summary.linesLeft).isEqualTo(9)
    }

    @Test
    fun `shop summary totals only that shop's products`() {
        val northside = repository.summary().shops.single { it.shop.id == "northside" }
        assertThat(northside.productLines).isEqualTo(4)
        assertThat(northside.expectedUnits).isEqualTo(94)
        assertThat(northside.scannedUnits).isEqualTo(74)
        assertThat(northside.leftUnits).isEqualTo(20)
        assertThat(northside.linesLeft).isEqualTo(2)
    }

    @Test
    fun `orders done are counted day by day, Monday to Sunday`() {
        val summary = repository.summary()
        assertThat(summary.week.map { it.day }).isEqualTo(thursday.week)
        assertThat(summary.week.map { it.done }).containsExactly(3, 3, 4, 2, 0, 0, 0).inOrder()
        assertThat(summary.ordersDoneThisWeek).isEqualTo(12)
        assertThat(summary.ordersDoneToday).isEqualTo(2)
        assertThat(summary.openOrders).isEqualTo(5)
    }

    @Test
    fun `last week's orders are not in this week's report`() {
        val lastWeek = repository.state.value.orders.filter { it.completedOn != null && it.completedOn < thursday.weekStart }
        assertThat(lastWeek).hasSize(5)
        assertThat(repository.summary().ordersDoneThisWeek).isEqualTo(12)
    }

    @Test
    fun `marking an order done records today`() {
        val open = repository.state.value.ordersOf("harbour").first { !it.done }
        repository.completeOrder(open.id)

        val done = repository.state.value.orders.single { it.id == open.id }
        assertThat(done.completedOn).isEqualTo(thursday)
        val summary = repository.summary()
        assertThat(summary.ordersDoneToday).isEqualTo(3)
        assertThat(summary.openOrders).isEqualTo(4)
        assertThat(summary.week[3].done).isEqualTo(3)
    }

    @Test
    fun `completing an order twice keeps its first date`() {
        val order = repository.state.value.orders.first { it.done }
        repository.completeOrder(order.id)
        assertThat(repository.state.value.orders.single { it.id == order.id }.completedOn).isEqualTo(order.completedOn)
    }

    @Test
    fun `plus Scan counts one unit`() {
        repository.scanProduct("northside", "JKT-DEN-M")
        assertThat(product("northside", "JKT-DEN-M").scanned).isEqualTo(1)
        assertThat(product("northside", "JKT-DEN-M").left).isEqualTo(11)
        assertThat(repository.summary().leftUnits).isEqualTo(171)
    }

    @Test
    fun `barcode and SKU scans count every time`() {
        val jacket = product("northside", "JKT-DEN-M")
        assertThat(repository.scanCode("northside", jacket.barcode)).isInstanceOf(ScanResult.Counted::class.java)
        repository.scanCode("northside", " jkt-den-m ")
        assertThat(product("northside", "JKT-DEN-M").scanned).isEqualTo(2)
    }

    @Test
    fun `an RFID tag counts once however often it is read`() {
        val tag = product("northside", "JKT-DEN-M").epcPrefix + "0000A1"
        assertThat(repository.scanCode("northside", tag)).isInstanceOf(ScanResult.Counted::class.java)
        assertThat(repository.scanCode("northside", tag.lowercase())).isInstanceOf(ScanResult.AlreadyCounted::class.java)
        repository.scanCode("northside", product("northside", "JKT-DEN-M").epcPrefix + "0000A2")
        assertThat(product("northside", "JKT-DEN-M").scanned).isEqualTo(2)
    }

    @Test
    fun `a product from another shop is flagged, not counted`() {
        val mug = product("harbour", "MUG-WHT")
        val result = repository.scanCode("northside", mug.barcode)

        assertThat(result).isInstanceOf(ScanResult.WrongShop::class.java)
        assertThat((result as ScanResult.WrongShop).owner.name).isEqualTo("Harbour Homewares")
        assertThat(product("harbour", "MUG-WHT").scanned).isEqualTo(mug.scanned)
        assertThat(repository.state.value.lastScan["northside"]).isEqualTo(result)
    }

    @Test
    fun `an unknown code changes nothing`() {
        val before = repository.summary()
        assertThat(repository.scanCode("metro", "NOPE-123")).isEqualTo(ScanResult.Unknown("NOPE-123"))
        assertThat(repository.summary().scannedUnits).isEqualTo(before.scannedUnits)
    }

    @Test
    fun `scanning past expected shows as extra, not as more progress`() {
        val pens = product("metro", "PEN-BLU")
        repository.scanProduct("metro", "PEN-BLU")
        val metro = repository.summary().shops.single { it.shop.id == "metro" }
        assertThat(product("metro", "PEN-BLU").extra).isEqualTo(1)
        assertThat(metro.scannedUnits).isEqualTo(56)
        assertThat(metro.extraUnits).isEqualTo(1)
        assertThat(pens.left).isEqualTo(0)
    }
}
