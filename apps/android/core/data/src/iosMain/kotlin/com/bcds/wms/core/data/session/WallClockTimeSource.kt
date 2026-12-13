package com.bcds.wms.core.data.session

import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import kotlin.time.AbstractLongTimeSource
import kotlin.time.DurationUnit

/**
 * Keeps counting while the phone sleeps or the app is suspended, so the idle
 * timeout still applies when the user comes back. The default monotonic
 * clock on iOS stops during sleep.
 */
object WallClockTimeSource : AbstractLongTimeSource(DurationUnit.MILLISECONDS) {
    override fun read(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()
}
