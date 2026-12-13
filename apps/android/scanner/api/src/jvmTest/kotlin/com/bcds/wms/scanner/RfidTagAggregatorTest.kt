package com.bcds.wms.scanner

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** TC-04: RFID de-duplication (same EPC counted once), plus batching. */
@OptIn(ExperimentalCoroutinesApi::class)
class RfidTagAggregatorTest {

    private fun rfid(epc: String) = ScanEvent.of(epc, ScanType.RFID)

    /** Creates an aggregator on the test clock and records every batch it emits. */
    private fun TestScope.aggregatorWithBatches(): Pair<RfidTagAggregator, List<List<String>>> {
        val aggregator = RfidTagAggregator(backgroundScope)
        val batches = mutableListOf<List<String>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            aggregator.newTags.toList(batches)
        }
        return aggregator to batches
    }

    @Test
    fun `TC-04 counts the same EPC only once`() = runTest {
        val (aggregator, batches) = aggregatorWithBatches()

        repeat(100) { aggregator.add(rfid("3034ABC0001")) }
        aggregator.add(rfid("3034abc0001")) // same tag, different case
        advanceTimeBy(250)

        assertThat(batches).containsExactly(listOf("3034ABC0001"))
        assertThat(aggregator.uniqueCount).isEqualTo(1)
        assertThat(aggregator.totalReads).isEqualTo(101)
    }

    @Test
    fun `batches new tags into one update per 200 ms`() = runTest {
        val (aggregator, batches) = aggregatorWithBatches()

        aggregator.add(rfid("A1"))
        advanceTimeBy(100)
        aggregator.add(rfid("A2"))
        runCurrent()
        assertThat(batches).isEmpty()

        advanceTimeBy(101)
        assertThat(batches).containsExactly(listOf("A1", "A2"))

        aggregator.add(rfid("A3"))
        advanceTimeBy(201)
        assertThat(batches.last()).containsExactly("A3")
    }

    @Test
    fun `600 reads in one second become a handful of UI updates`() = runTest {
        val (aggregator, batches) = aggregatorWithBatches()

        // 60 distinct tags, each read 10 times, spread over one second.
        for (tick in 0 until 100) {
            repeat(6) { i -> aggregator.add(rfid("TAG${(tick * 6 + i) % 60}")) }
            advanceTimeBy(10)
        }
        advanceTimeBy(201)

        assertThat(aggregator.totalReads).isEqualTo(600)
        assertThat(batches.sumOf { it.size }).isEqualTo(60)
        assertThat(batches.size).isAtMost(6)
    }

    @Test
    fun `ignores barcode and text scans`() = runTest {
        val (aggregator, batches) = aggregatorWithBatches()

        aggregator.add(ScanEvent.of("9300000000001", ScanType.BARCODE))
        aggregator.add(ScanEvent.of("SKU-1", ScanType.TEXT))
        advanceTimeBy(1_000)

        assertThat(batches).isEmpty()
        assertThat(aggregator.totalReads).isEqualTo(0)
    }

    @Test
    fun `tags restored with markSeen are not counted again`() = runTest {
        val (aggregator, batches) = aggregatorWithBatches()
        aggregator.markSeen(listOf("e1"))

        aggregator.add(rfid("E1"))
        aggregator.add(rfid("E2"))
        advanceTimeBy(201)

        assertThat(batches).containsExactly(listOf("E2"))
        assertThat(aggregator.hasSeen("e1")).isTrue()
    }

    @Test
    fun `reset forgets seen tags`() = runTest {
        val (aggregator, batches) = aggregatorWithBatches()

        aggregator.add(rfid("E1"))
        advanceTimeBy(201)
        aggregator.reset()
        aggregator.add(rfid("E1"))
        advanceTimeBy(201)

        assertThat(batches).containsExactly(listOf("E1"), listOf("E1")).inOrder()
        assertThat(aggregator.uniqueCount).isEqualTo(1)
    }
}
