package com.bcds.wms.scanner

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Turns a noisy stream of raw RFID reads into small batches of new tags.
 *
 * A reader can report the same tag hundreds of times per second. This class
 * remembers every EPC already seen, drops repeats, and emits newly seen EPCs
 * at most once per [flushInterval]. The UI then updates about five times a
 * second instead of once per read, so 500+ reads/s does not freeze it.
 *
 * [add] is thread-safe: the Zebra SDK delivers reads on its own threads.
 */
class RfidTagAggregator(
    private val scope: CoroutineScope,
    private val flushInterval: Duration = 200.milliseconds,
) {
    private val lock = SynchronizedObject()
    private val seen = HashSet<String>()
    private val pending = ArrayList<String>()
    private var flushJob: Job? = null
    private var reads = 0

    private val batches = MutableSharedFlow<List<String>>(extraBufferCapacity = 64)

    /** Lists of EPCs seen for the first time, emitted every [flushInterval]. */
    val newTags: SharedFlow<List<String>> = batches.asSharedFlow()

    /** Number of distinct EPCs seen since the last [reset]. */
    val uniqueCount: Int get() = synchronized(lock) { seen.size }

    /** Number of raw RFID reads received, including repeats. */
    val totalReads: Int get() = synchronized(lock) { reads }

    fun hasSeen(epc: String): Boolean = synchronized(lock) {
        ScanEvent.normalise(epc, ScanType.RFID) in seen
    }

    /**
     * Registers EPCs already counted (for example, restored from the database
     * after an app restart) so they are not counted again.
     */
    fun markSeen(epcs: Iterable<String>) = synchronized(lock) {
        epcs.mapTo(seen) { ScanEvent.normalise(it, ScanType.RFID) }
    }

    /** Feeds one scan in. Barcode and text scans are ignored. */
    fun add(event: ScanEvent) {
        if (event.type != ScanType.RFID) return
        synchronized(lock) {
            reads++
            if (!seen.add(event.code)) return
            pending += event.code
            if (flushJob == null) {
                flushJob = scope.launch {
                    delay(flushInterval)
                    flush()
                }
            }
        }
    }

    /** Emits any pending EPCs now. */
    fun flush() {
        val batch = synchronized(lock) {
            flushJob?.cancel()
            flushJob = null
            pending.toList().also { pending.clear() }
        }
        if (batch.isNotEmpty()) batches.tryEmit(batch)
    }

    /** Forgets every EPC, for example when a new receipt is opened. */
    fun reset() = synchronized(lock) {
        flushJob?.cancel()
        flushJob = null
        seen.clear()
        pending.clear()
        reads = 0
    }
}
