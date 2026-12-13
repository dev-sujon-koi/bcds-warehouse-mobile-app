package com.bcds.wms.feature.shops

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * A calendar date with no time of day, stored as days since 1970-01-01.
 * Reports group orders by [Day] and weeks run Monday to Sunday.
 */
data class Day(val epochDay: Int) : Comparable<Day> {

    /** ISO day of the week: 1 is Monday, 7 is Sunday. */
    val dayOfWeek: Int get() = (epochDay + 3).mod(7) + 1

    /** The Monday of this day's week. */
    val weekStart: Day get() = Day(epochDay - (dayOfWeek - 1))

    /** Monday to Sunday of this day's week. */
    val week: List<Day> get() = (0 until 7).map { weekStart + it }

    operator fun plus(days: Int) = Day(epochDay + days)

    operator fun minus(days: Int) = Day(epochDay - days)

    override fun compareTo(other: Day): Int = epochDay.compareTo(other.epochDay)

    /** Year, month (1-12) and day of month. */
    val civil: Triple<Int, Int, Int>
        get() {
            // Howard Hinnant's civil_from_days.
            val z = epochDay.toLong() + 719_468
            val era = (if (z >= 0) z else z - 146_096) / 146_097
            val doe = z - era * 146_097
            val yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
            val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
            val y = (yoe + era * 400 + if (m <= 2) 1 else 0).toInt()
            return Triple(y, m, d)
        }

    /** Short weekday name, such as "Mon". */
    val weekdayName: String get() = WEEKDAYS[dayOfWeek - 1]

    /** Such as "Mon 7 Dec". */
    val label: String
        get() {
            val (_, month, day) = civil
            return "$weekdayName $day ${MONTHS[month - 1]}"
        }

    override fun toString(): String {
        val (y, m, d) = civil
        return "$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
    }

    companion object {
        private val WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        /** The date for [year], [month] (1-12) and [day]. */
        fun of(year: Int, month: Int, day: Int): Day {
            require(month in 1..12) { "month must be 1-12, was $month" }
            require(day in 1..31) { "day must be 1-31, was $day" }
            // Howard Hinnant's days_from_civil.
            val y = (if (month <= 2) year - 1 else year).toLong()
            val era = (if (y >= 0) y else y - 399) / 400
            val yoe = y - era * 400
            val doy = (153 * (month + if (month > 2) -3 else 9) + 2) / 5 + day - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return Day((era * 146_097 + doe - 719_468).toInt())
        }

        /** Today's date in UTC. */
        @OptIn(ExperimentalTime::class)
        fun today(): Day = Day(Clock.System.now().toEpochMilliseconds().floorDiv(86_400_000L).toInt())
    }
}
