package com.bcds.wms.feature.shops

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DayTest {

    @Test
    fun `epoch day zero is Thursday 1 January 1970`() {
        val day = Day(0)
        assertThat(day.civil).isEqualTo(Triple(1970, 1, 1))
        assertThat(day.dayOfWeek).isEqualTo(4)
        assertThat(day.label).isEqualTo("Thu 1 Jan")
    }

    @Test
    fun `dates round-trip through year, month and day`() {
        listOf(
            Triple(2026, 12, 13),
            Triple(2024, 2, 29),
            Triple(2000, 3, 1),
            Triple(1969, 12, 31),
            Triple(2100, 2, 28),
        ).forEach { (y, m, d) ->
            assertThat(Day.of(y, m, d).civil).isEqualTo(Triple(y, m, d))
        }
        assertThat(Day.of(1969, 12, 31).epochDay).isEqualTo(-1)
        assertThat(Day.of(2024, 3, 1) - 1).isEqualTo(Day.of(2024, 2, 29))
    }

    @Test
    fun `weeks run Monday to Sunday`() {
        val sunday = Day.of(2026, 12, 13)
        assertThat(sunday.dayOfWeek).isEqualTo(7)
        assertThat(sunday.weekStart).isEqualTo(Day.of(2026, 12, 7))
        assertThat(sunday.week.map { it.label })
            .containsExactly("Mon 7 Dec", "Tue 8 Dec", "Wed 9 Dec", "Thu 10 Dec", "Fri 11 Dec", "Sat 12 Dec", "Sun 13 Dec")
            .inOrder()
        assertThat(Day.of(2026, 12, 7).weekStart).isEqualTo(Day.of(2026, 12, 7))
    }

    @Test
    fun `toString is ISO`() {
        assertThat(Day.of(2026, 1, 5).toString()).isEqualTo("2026-01-05")
    }
}
