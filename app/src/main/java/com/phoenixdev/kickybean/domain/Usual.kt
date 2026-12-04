package com.phoenixdev.kickybean.domain

/**
 * "Typical time": the median time to ten of the last seven completed counts, shown from three.
 * Plain statistics for the user's own record; the app never judges a count against it.
 */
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
}
