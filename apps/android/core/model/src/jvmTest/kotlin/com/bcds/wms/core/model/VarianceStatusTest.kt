package com.bcds.wms.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

/** TC-07: colour / variance status calculation. */
class VarianceStatusTest {

    @Test
    fun `TC-07 classifies under, match and over`() {
        val cases = listOf(
            Triple(10, 0, VarianceStatus.UNDER),
            Triple(10, 9, VarianceStatus.UNDER),
            Triple(10, 10, VarianceStatus.MATCH),
            Triple(0, 0, VarianceStatus.MATCH),
            Triple(10, 11, VarianceStatus.OVER),
            Triple(0, 3, VarianceStatus.OVER),
        )
        for ((expected, counted, status) in cases) {
            assertThat(VarianceStatus.of(expected, counted)).isEqualTo(status)
        }
    }

    @Test
    fun `rejects negative quantities`() {
        assertThrows(IllegalArgumentException::class.java) { VarianceStatus.of(-1, 0) }
        assertThrows(IllegalArgumentException::class.java) { VarianceStatus.of(0, -1) }
    }

    @Test
    fun `difference is signed`() {
        assertThat(VarianceStatus.difference(expected = 10, counted = 7)).isEqualTo(-3)
        assertThat(VarianceStatus.difference(expected = 10, counted = 12)).isEqualTo(2)
    }

    @Test
    fun `every status has a symbol and label besides its colour`() {
        assertThat(VarianceStatus.UNDER.symbol).isEqualTo("▼")
        assertThat(VarianceStatus.MATCH.symbol).isEqualTo("✓")
        assertThat(VarianceStatus.OVER.symbol).isEqualTo("▲")
        VarianceStatus.entries.forEach { assertThat(it.label).isNotEmpty() }
    }
}
