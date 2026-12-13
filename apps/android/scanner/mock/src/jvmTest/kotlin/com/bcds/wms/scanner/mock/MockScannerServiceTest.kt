package com.bcds.wms.scanner.mock

import app.cash.turbine.test
import com.bcds.wms.scanner.RfidPowerRange
import com.bcds.wms.scanner.ScanEvent
import com.bcds.wms.scanner.ScanType
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MockScannerServiceTest {

    @Test
    fun `re-reads in-range tags while RFID is running`() = runTest {
        val scanner = MockScannerService(backgroundScope)
        scanner.placeTag("e200aa", rssi = -40)
        scanner.placeTag("E200BB")
        val events = mutableListOf<ScanEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            scanner.scans.toList(events)
        }

        scanner.startRfid()
        advanceTimeBy(160) // three read cycles at 50, 100 and 150 ms
        scanner.stopRfid()
        advanceTimeBy(1_000)

        assertThat(events).hasSize(6)
        assertThat(events.map { it.code }.toSet()).containsExactly("E200AA", "E200BB")
        assertThat(events.first().type).isEqualTo(ScanType.RFID)
        assertThat(events.first().rssi).isEqualTo(-40)
        assertThat(scanner.isRfidRunning).isFalse()
    }

    @Test
    fun `emits barcode and text scans and ignores blank text`() = runTest {
        val scanner = MockScannerService(backgroundScope)

        scanner.scans.test {
            scanner.emitBarcode(" 9300000000001 ")
            scanner.submitText("SKU-42")
            scanner.submitText("   ")

            assertThat(awaitItem().let { it.type to it.code })
                .isEqualTo(ScanType.BARCODE to "9300000000001")
            assertThat(awaitItem().let { it.type to it.code })
                .isEqualTo(ScanType.TEXT to "SKU-42")
            expectNoEvents()
        }
    }

    @Test
    fun `clamps RFID power to the reported range`() = runTest {
        val scanner = MockScannerService(backgroundScope, powerRange = RfidPowerRange(10, 270))
        assertThat(scanner.getRfidPower()).isEqualTo(270)

        scanner.setRfidPower(500)
        assertThat(scanner.getRfidPower()).isEqualTo(270)
        scanner.setRfidPower(-5)
        assertThat(scanner.getRfidPower()).isEqualTo(10)
        assertThat(scanner.getRfidPowerRange()).isEqualTo(RfidPowerRange(10, 270))
    }

    @Test
    fun `locateTag reports proximity from RSSI until cancelled`() = runTest {
        val scanner = MockScannerService(backgroundScope)
        scanner.placeTag("3034ABC0001", rssi = -30)

        scanner.locateTag("3034abc").test {
            assertThat(awaitItem()).isEqualTo(100)
            scanner.placeTag("3034ABC0001", rssi = -80)
            assertThat(awaitItem()).isEqualTo(0)
            scanner.setSimulatedProximity(55)
            assertThat(awaitItem()).isEqualTo(55)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `locate reports 0 when no tag matches`() = runTest {
        val scanner = MockScannerService(backgroundScope)
        scanner.placeTag("AAAA0001")

        scanner.locateTag("BBBB").test {
            assertThat(awaitItem()).isEqualTo(0)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `proximityFromRssi maps the read range onto 0-100`() {
        assertThat(MockScannerService.proximityFromRssi(-20)).isEqualTo(100)
        assertThat(MockScannerService.proximityFromRssi(-55)).isEqualTo(50)
        assertThat(MockScannerService.proximityFromRssi(-90)).isEqualTo(0)
    }

    @Test
    fun `trigger presses are published`() = runTest {
        val scanner = MockScannerService(backgroundScope)

        scanner.triggerPressed.test {
            scanner.pressTrigger()
            scanner.releaseTrigger()
            assertThat(awaitItem()).isTrue()
            assertThat(awaitItem()).isFalse()
        }
    }

    @Test
    fun `cannot be used after close`() = runTest {
        val scanner = MockScannerService(backgroundScope)
        scanner.close()

        assertThrows(IllegalStateException::class.java) { scanner.locateTag("X") }
    }
}
