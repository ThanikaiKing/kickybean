package com.phoenixdev.babykickcounter.ui

import com.phoenixdev.babykickcounter.domain.Gestation
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val numberWords = listOf(
    "no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
)

fun numberWord(n: Int): String = numberWords.getOrElse(n) { n.toString() }

/** "six movements", "one movement", "no movements". */
fun countWord(n: Int): String = numberWord(n) + if (n == 1) " movement" else " movements"

fun String.capitalised(): String = replaceFirstChar { it.titlecase(Locale.getDefault()) }

/** Stopwatch text: 07:42, or 1:05:09 past the hour. */
fun clockText(ms: Long): String {
    val total = ms.coerceAtLeast(0) / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun roundedMinutes(ms: Long): Long = (ms + 30_000) / 60_000

/** "17 min", or "under 1 min". */
fun minutesShort(ms: Long): String {
    val m = roundedMinutes(ms)
    return if (m < 1) "under 1 min" else "$m min"
}

/** "17 minutes", "1 minute", "45 seconds". */
fun minutesSpoken(ms: Long): String {
    if (ms < 60_000) {
        val s = ms.coerceAtLeast(0) / 1000
        return if (s == 1L) "1 second" else "$s seconds"
    }
    val m = roundedMinutes(ms)
    if (m >= 60) {
        val h = m / 60
        val r = m % 60
        val hours = if (h == 1L) "1 hour" else "$h hours"
        return if (r == 0L) hours else "$hours ${if (r == 1L) "1 minute" else "$r minutes"}"
    }
    return if (m == 1L) "1 minute" else "$m minutes"
}

// Built per call so a change of device language applies without a restart.
private fun pattern(p: String) = DateTimeFormatter.ofPattern(p, Locale.getDefault())

/** "Today", "Yesterday", "Thu 3 Dec". */
fun dayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> if (date.year == today.year) date.format(pattern("EEE d MMM")) else date.format(pattern("EEE d MMM yyyy"))
}

fun shortDateLabel(date: LocalDate): String = date.format(pattern("d MMM"))

fun longDateLabel(date: LocalDate): String = date.format(pattern("d MMM yyyy"))

fun timeLabel(time: LocalTime, is24h: Boolean): String =
    time.format(DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm a", Locale.getDefault()))

fun timeLabel(instant: Instant, zone: ZoneId, is24h: Boolean): String =
    timeLabel(instant.atZone(zone).toLocalTime(), is24h)

fun timeWithSeconds(instant: Instant, zone: ZoneId, is24h: Boolean): String =
    instant.atZone(zone).toLocalTime()
        .format(DateTimeFormatter.ofPattern(if (is24h) "HH:mm:ss" else "h:mm:ss a", Locale.getDefault()))

/** "30 weeks, 5 days". */
fun gestationLabel(g: Gestation): String {
    val weeks = if (g.weeks == 1) "1 week" else "${g.weeks} weeks"
    return when (g.days) {
        0 -> weeks
        1 -> "$weeks, 1 day"
        else -> "$weeks, ${g.days} days"
    }
}
