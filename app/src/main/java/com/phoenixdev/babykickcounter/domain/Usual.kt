package com.phoenixdev.babykickcounter.domain

import kotlin.math.abs

enum class Comparison { QUICKER, CLOSE, SLOWER }

/** "Your usual": the median time to ten of the last seven completed counts, shown from three. */
object Usual {
    const val WINDOW = 7
    const val MINIMUM = 3

    /** [newestFirst] holds durations in ms of completed sessions, newest first. */
    fun of(newestFirst: List<Long>): Long? {
        val recent = newestFirst.take(WINDOW)
        if (recent.size < MINIMUM) return null
        val sorted = recent.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
    }

    /**
     * Compares one count to the usual. "Close" means within a quarter of the usual
     * or within three minutes, whichever is wider, so short usuals don't flip on seconds.
     */
    fun compare(durationMs: Long, usualMs: Long): Comparison {
        val diff = durationMs - usualMs
        val tolerance = maxOf(usualMs / 4, 3L * 60 * 1000)
        return when {
            abs(diff) <= tolerance -> Comparison.CLOSE
            diff < 0 -> Comparison.QUICKER
            else -> Comparison.SLOWER
        }
    }
}
