package com.bcds.wms.core.model

/**
 * Result of comparing a counted quantity with the expected quantity, for
 * Goods Receipt and Stocktake lines.
 *
 * Colour is never the only signal: each status also has a [symbol] and a
 * [label] for screen readers and colour-blind users.
 */
enum class VarianceStatus(val symbol: String, val label: String) {
    /** Fewer counted than expected (red, ▼). */
    UNDER("▼", "Under"),

    /** Counted equals expected (green, ✓). */
    MATCH("✓", "Match"),

    /** More counted than expected (purple, ▲). */
    OVER("▲", "Over"),
    ;

    companion object {
        /** Compares [counted] against [expected]. Negative values are invalid. */
        fun of(expected: Int, counted: Int): VarianceStatus {
            require(expected >= 0 && counted >= 0) {
                "Quantities cannot be negative (expected: $expected, counted: $counted)"
            }
            return when {
                counted < expected -> UNDER
                counted > expected -> OVER
                else -> MATCH
            }
        }

        /** Signed difference: positive means over, negative means under. */
        fun difference(expected: Int, counted: Int): Int = counted - expected
    }
}
