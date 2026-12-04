package com.phoenixdev.babykickcounter.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.Clock
import java.time.LocalTime
import java.time.ZonedDateTime

/** The daily "Bean's ready when baby is" reminder. Rescheduled each time it fires. */
class ReminderScheduler(private val context: Context, private val clock: Clock) {

    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun schedule(time: LocalTime) {
        val now = ZonedDateTime.now(clock)
        var next = now.with(time).withSecond(0).withNano(0)
        if (!next.isAfter(now.plusSeconds(30))) next = next.plusDays(1)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pendingIntent())
    }

    fun cancel() = alarms.cancel(pendingIntent())

    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_CODE,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val REQUEST_CODE = 100
    }
}
