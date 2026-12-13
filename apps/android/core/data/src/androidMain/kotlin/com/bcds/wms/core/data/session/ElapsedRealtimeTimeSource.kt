package com.bcds.wms.core.data.session

import android.os.SystemClock
import kotlin.time.AbstractLongTimeSource
import kotlin.time.DurationUnit

/** Keeps counting while the device sleeps, unlike the default monotonic clock. */
object ElapsedRealtimeTimeSource : AbstractLongTimeSource(DurationUnit.MILLISECONDS) {
    override fun read(): Long = SystemClock.elapsedRealtime()
}
