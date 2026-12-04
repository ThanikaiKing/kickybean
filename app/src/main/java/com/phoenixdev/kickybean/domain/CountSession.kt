package com.phoenixdev.kickybean.domain

import java.time.Duration
import java.time.Instant

/**
 * [TIMED_OUT] only comes from version 1.0, which stopped counts at two hours. New counts never
 * get it; it stays so those records still load, and they show as "N of 10".
 */
enum class Outcome { IN_PROGRESS, COMPLETED, TIMED_OUT, DISCARDED }

enum class Feel { STRONG, GENTLE, USUAL }

const val TARGET_MOVEMENTS = 10
const val DOUBLE_TAP_GUARD_MS = 1_000L

/**
 * One counting session as a pure, immutable state machine.
 *
 * Elapsed time is always computed from timestamps, never from a ticking counter,
 * so a restored session reads the same as one that never left memory.
 * The session starts on the first tap ([startedAt] is null until then).
 */
data class CountSession(
    val id: Long = 0,
    val startedAt: Instant? = null,
    val endedAt: Instant? = null,
    val pausedMs: Long = 0,
    val pausedAt: Instant? = null,
    val target: Int = TARGET_MOVEMENTS,
    val outcome: Outcome = Outcome.IN_PROGRESS,
    val feel: Feel? = null,
    val movements: List<Instant> = emptyList(),
) {
    val count: Int get() = movements.size
    val isStarted: Boolean get() = startedAt != null
    val isPaused: Boolean get() = pausedAt != null
    val isOpen: Boolean get() = outcome == Outcome.IN_PROGRESS
    val isRunning: Boolean get() = isStarted && !isPaused && isOpen
    val reachedTarget: Boolean get() = count >= target

    /** Counting time, excluding pauses. Frozen while paused and once ended. */
    fun activeMs(now: Instant): Long {
        val start = startedAt ?: return 0
        val end = endedAt ?: pausedAt ?: now
        return (Duration.between(start, end).toMillis() - pausedMs).coerceAtLeast(0)
    }

    /**
     * Records a movement. A tap while paused resumes the clock first.
     * Taps within [DOUBLE_TAP_GUARD_MS] of the previous one are ignored when [guardOn].
     * Reaching [target] completes the session at once, so a ten is never lost.
     */
    fun tap(now: Instant, guardOn: Boolean = true): CountSession {
        if (!isOpen || reachedTarget) return this
        val last = movements.lastOrNull()
        if (guardOn && last != null && Duration.between(last, now).toMillis() < DOUBLE_TAP_GUARD_MS) {
            return this
        }
        val resumed = resume(now)
        val started = if (resumed.startedAt == null) resumed.copy(startedAt = now) else resumed
        val next = started.copy(movements = started.movements + now)
        return if (next.reachedTarget) next.copy(endedAt = now, outcome = Outcome.COMPLETED) else next
    }

    /** Removes the last movement. At zero the clock keeps running from the first tap. */
    fun undo(): CountSession =
        if (!isOpen || movements.isEmpty()) this else copy(movements = movements.dropLast(1))

    fun pause(now: Instant): CountSession = if (!isRunning) this else copy(pausedAt = now)

    fun resume(now: Instant): CountSession {
        val at = pausedAt ?: return this
        val gap = Duration.between(at, now).toMillis().coerceAtLeast(0)
        return copy(pausedMs = pausedMs + gap, pausedAt = null)
    }

    fun discard(now: Instant): CountSession {
        if (!isOpen) return copy(outcome = Outcome.DISCARDED)
        val folded = resume(now)
        return folded.copy(endedAt = folded.endedAt ?: now, outcome = Outcome.DISCARDED)
    }

    /** Time to ten for a completed session. */
    val durationMs: Long? get() = endedAt?.let { activeMs(it) }
}
