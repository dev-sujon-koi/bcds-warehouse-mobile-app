package com.bcds.wms.feature.shops

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DemoDataTest {

    private val monday = Day.of(2026, 12, 7)

    @Test
    fun `codes are unique so a scan matches one product`() {
        val data = demoWarehouse(monday)
        assertThat(data.products.map { it.barcode }).containsNoDuplicates()
        assertThat(data.products.map { it.sku }).containsNoDuplicates()
        assertThat(data.products.map { it.epcPrefix }).containsNoDuplicates()
        assertThat(data.orders.map { it.id }).containsNoDuplicates()
    }

    @Test
    fun `last week is full on any day, and nothing is dated in the future`() {
        monday.week.forEach { today ->
            val data = demoWarehouse(today)
            assertThat(data.dailyOrders(today - 7).map { it.done }.min()).isGreaterThan(0)
            assertThat(data.orders.mapNotNull { it.completedOn }.max()).isEqualTo(today)
            assertThat(data.orders.all { it.placedOn <= today }).isTrue()
        }
    }

    @Test
    fun `every shop has products, finished orders and a total that adds up`() {
        val summary = demoWarehouse(monday).summary(monday)
        assertThat(summary.shopCount).isEqualTo(8)
        summary.shops.forEach {
            assertThat(it.productLines).isAtLeast(5)
            assertThat(it.scannedUnits + it.leftUnits).isEqualTo(it.expectedUnits)
        }
    }
}
