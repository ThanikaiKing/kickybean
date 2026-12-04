package com.phoenixdev.babykickcounter.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.phoenixdev.babykickcounter.domain.CountSession

/**
 * Background half of the two-hour check: an alarm at start + 2h + paused time.
 * The foreground half runs in the counting ViewModel.
 */
class TwoHourAlarm(private val context: Context) {

    private val alarms = context.getSystemService(AlarmManager::class.java)

    /** Schedules for a running session and cancels otherwise. */
    fun sync(session: CountSession) {
        val at = session.timeoutAt()
        if (session.id != 0L && at != null) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), pendingIntent(session.id))
        } else {
            cancel()
        }
    }

    fun cancel() = alarms.cancel(pendingIntent(0))

    private fun pendingIntent(sessionId: Long): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_CODE,
        Intent(context, TwoHourReceiver::class.java).putExtra(TwoHourReceiver.EXTRA_SESSION_ID, sessionId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val REQUEST_CODE = 200
    }
}
