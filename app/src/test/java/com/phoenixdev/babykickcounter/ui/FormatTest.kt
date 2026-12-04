package com.phoenixdev.babykickcounter.ui

import com.phoenixdev.babykickcounter.domain.CountSession
import com.phoenixdev.babykickcounter.domain.Outcome
import com.phoenixdev.babykickcounter.ui.history.HistoryViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class FormatTest {
    @Test
    fun clock() {
        assertEquals("00:00", clockText(0))
        assertEquals("12:40", clockText((12 * 60 + 40) * 1000L))
        assertEquals("2:00:00", clockText(2 * 3600 * 1000L))
    }

    @Test
    fun spoken() {
        assertEquals("45 seconds", minutesSpoken(45_000))
        assertEquals("1 minute", minutesSpoken(61_000))
        assertEquals("17 minutes", minutesSpoken(17 * 60_000L + 2_000))
        assertEquals("1 hour 5 minutes", minutesSpoken(65 * 60_000L))
    }

    @Test
    fun words() {
        assertEquals("no movements", countWord(0))
        assertEquals("one movement", countWord(1))
        assertEquals("six movements", countWord(6))
    }

    @Test
    fun `chart keeps the latest completed count of each day`() {
        val today = LocalDate.of(2026, 12, 4)
        fun session(id: Long, day: LocalDate, hour: Int, minutes: Long, outcome: Outcome = Outcome.COMPLETED): CountSession {
            val start = day.atTime(hour, 0).toInstant(ZoneOffset.UTC)
            return CountSession(
                id = id,
                startedAt = start,
                endedAt = start.plusSeconds(minutes * 60),
                outcome = outcome,
                movements = List(10) { start },
            )
        }
        val days = HistoryViewModel.chartDays(
            listOf(
                session(1, today, 9, 30),
                session(2, today, 19, 17),
                session(3, today.minusDays(2), 19, 22),
                session(4, today.minusDays(1), 19, 120, Outcome.TIMED_OUT),
            ),
            today,
            ZoneOffset.UTC,
        )
        assertEquals(14, days.size)
        assertEquals(today, days.last().date)
        assertEquals(17 * 60_000L, days.last().ms)
        assertNull(days[12].ms)
        assertEquals(22 * 60_000L, days[11].ms)
    }
}
