package com.phoenixdev.babykickcounter.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Gestational age in completed weeks and days, counted from a 40-week due date. */
data class Gestation(val weeks: Int, val days: Int) {
    val totalDays: Int get() = weeks * 7 + days

    companion object {
        const val TERM_DAYS = 280
        const val COUNTING_FROM_WEEK = 28
        private const val MAX_DAYS = 44 * 7

        /** Null when the due date is more than 40 weeks away or the age passes 44 weeks. */
        fun from(dueDate: LocalDate, today: LocalDate): Gestation? {
            val total = TERM_DAYS - ChronoUnit.DAYS.between(today, dueDate)
            if (total < 0 || total > MAX_DAYS) return null
            return Gestation((total / 7).toInt(), (total % 7).toInt())
        }
    }
}
