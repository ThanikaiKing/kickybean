package com.phoenixdev.babykickcounter.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class UsualTest {
    private fun min(m: Long) = m * 60_000

    @Test
    fun `no usual before three counts`() {
        assertNull(Usual.of(emptyList()))
        assertNull(Usual.of(listOf(min(10), min(20))))
    }

    @Test
    fun `median of an odd number of counts`() {
        assertEquals(min(20), Usual.of(listOf(min(30), min(10), min(20))))
    }

    @Test
    fun `median of an even number of counts averages the middle two`() {
        assertEquals(min(15), Usual.of(listOf(min(10), min(20), min(5), min(40))))
    }

    @Test
    fun `only the newest seven count`() {
        val newestFirst = listOf(1L, 2, 3, 4, 5, 6, 7, 100, 100, 100).map(::min)
        assertEquals(min(4), Usual.of(newestFirst))
    }

    @Test
    fun `comparison is close within a quarter or three minutes`() {
        assertEquals(Comparison.CLOSE, Usual.compare(min(17), min(20)))
        assertEquals(Comparison.CLOSE, Usual.compare(min(7), min(5)))
        assertEquals(Comparison.QUICKER, Usual.compare(min(10), min(20)))
        assertEquals(Comparison.SLOWER, Usual.compare(min(30), min(20)))
    }
}

class GestationTest {
    private val due = LocalDate.of(2027, 2, 6)

    @Test
    fun `due date is 40 weeks 0 days`() {
        assertEquals(Gestation(40, 0), Gestation.from(due, due))
    }

    @Test
    fun `board example is 30 weeks 5 days`() {
        // 280 - 65 = 215 days = 30 weeks 5 days.
        assertEquals(Gestation(30, 5), Gestation.from(due, due.minusDays(65)))
    }

    @Test
    fun `one day before 28 weeks`() {
        assertEquals(Gestation(27, 6), Gestation.from(due, due.minusDays(12 * 7 + 1)))
    }

    @Test
    fun `past the due date keeps counting`() {
        assertEquals(Gestation(41, 3), Gestation.from(due, due.plusDays(10)))
    }

    @Test
    fun `out of range is null`() {
        assertNull(Gestation.from(due, due.minusDays(281)))
        assertNull(Gestation.from(due, due.plusWeeks(5)))
    }
}
