package com.phoenixdev.babykickcounter.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CountSessionTest {

    private val t0: Instant = Instant.parse("2026-12-04T19:00:00Z")
    private fun at(seconds: Long): Instant = t0.plusSeconds(seconds)
    private val minute = 60L

    private fun tapTimes(vararg seconds: Long, guard: Boolean = true): CountSession =
        seconds.fold(CountSession()) { s, sec -> s.tap(at(sec), guard) }

    @Test
    fun `session starts on the first tap, not before`() {
        val fresh = CountSession()
        assertFalse(fresh.isStarted)
        assertEquals(0, fresh.activeMs(at(600)))

        val s = fresh.tap(at(30))
        assertEquals(at(30), s.startedAt)
        assertEquals(1, s.count)
        assertEquals(60_000, s.activeMs(at(90)))
    }

    @Test
    fun `taps within a second are ignored when the guard is on`() {
        val s = CountSession().tap(at(0))
        val again = s.tap(at(0).plusMillis(900))
        assertSame(s, again)
        assertEquals(2, s.tap(at(1)).count)
    }

    @Test
    fun `guard off counts rapid taps`() {
        val s = CountSession().tap(at(0), guardOn = false).tap(at(0).plusMillis(200), guardOn = false)
        assertEquals(2, s.count)
    }

    @Test
    fun `tenth tap completes the session and further taps are ignored`() {
        val s = tapTimes(*LongArray(10) { it * 60L })
        assertEquals(10, s.count)
        assertEquals(Outcome.COMPLETED, s.outcome)
        assertEquals(at(9 * 60), s.endedAt)
        assertEquals(9 * 60_000L, s.durationMs)
        assertSame(s, s.tap(at(20 * 60)))
        assertEquals(9 * 60_000L, s.activeMs(at(99 * 60)))
    }

    @Test
    fun `undo removes the last movement and the clock keeps running at zero`() {
        val s = tapTimes(0, 60).undo()
        assertEquals(1, s.count)
        val zero = s.undo()
        assertEquals(0, zero.count)
        assertEquals(at(0), zero.startedAt)
        assertEquals(5 * 60_000L, zero.activeMs(at(5 * minute)))
        assertSame(zero, zero.undo())
    }

    @Test
    fun `pause stops the clock and resume excludes the paused time`() {
        val paused = tapTimes(0).pause(at(10 * minute))
        assertTrue(paused.isPaused)
        assertNull(paused.timeoutAt())
        assertEquals(10 * 60_000L, paused.activeMs(at(50 * minute)))

        val resumed = paused.resume(at(40 * minute))
        assertEquals(30 * 60_000L, resumed.pausedMs)
        assertEquals(15 * 60_000L, resumed.activeMs(at(45 * minute)))
    }

    @Test
    fun `a tap while paused resumes first`() {
        val s = tapTimes(0).pause(at(5 * minute)).tap(at(15 * minute))
        assertFalse(s.isPaused)
        assertEquals(10 * 60_000L, s.pausedMs)
        assertEquals(2, s.count)
    }

    @Test
    fun `two-hour limit excludes paused time`() {
        val s = tapTimes(0).pause(at(60 * minute)).resume(at(90 * minute))
        assertEquals(at(150 * minute), s.timeoutAt())
        assertFalse(s.isTimedOut(at(149 * minute)))
        assertTrue(s.isTimedOut(at(150 * minute)))
    }

    @Test
    fun `timeout ends at the exact limit even when detected late`() {
        val s = tapTimes(0, 60, 120)
        val out = s.timeOut(at(5 * 60 * minute))
        assertEquals(Outcome.TIMED_OUT, out.outcome)
        assertEquals(at(120 * minute), out.endedAt)
        assertEquals(TWO_HOURS_MS, out.activeMs(at(9 * 60 * minute)))
        assertSame(out, out.tap(at(6 * 60 * minute)))
    }

    @Test
    fun `taps after the limit are refused`() {
        val s = tapTimes(0)
        assertSame(s, s.tap(at(121 * minute)))
    }

    @Test
    fun `a completed ten never times out`() {
        val s = tapTimes(*LongArray(10) { it * 10 * minute })
        assertFalse(s.isTimedOut(at(500 * minute)))
    }

    @Test
    fun `discard folds an open pause and ends the session`() {
        val s = tapTimes(0).pause(at(10 * minute)).discard(at(20 * minute))
        assertEquals(Outcome.DISCARDED, s.outcome)
        assertNull(s.pausedAt)
        assertEquals(at(20 * minute), s.endedAt)
    }

    @Test
    fun `a restored copy reads the same as the original`() {
        val live = tapTimes(0, 60, 180).pause(at(5 * minute)).resume(at(8 * minute))
        val restored = CountSession(
            id = 7,
            startedAt = live.startedAt,
            pausedMs = live.pausedMs,
            movements = live.movements.toList(),
        )
        assertEquals(live.activeMs(at(30 * minute)), restored.activeMs(at(30 * minute)))
        assertEquals(live.timeoutAt(), restored.timeoutAt())
        assertNotNull(restored.timeoutAt())
    }
}
