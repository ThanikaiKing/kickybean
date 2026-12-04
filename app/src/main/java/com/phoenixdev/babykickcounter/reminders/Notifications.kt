package com.phoenixdev.babykickcounter.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.phoenixdev.babykickcounter.MainActivity
import com.phoenixdev.babykickcounter.R
import com.phoenixdev.babykickcounter.ui.countWord

object Notifications {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_SAFETY = "safety"

    private const val ID_REMINDER = 1
    private const val ID_TWO_HOURS = 2

    const val EXTRA_TIMED_OUT_COUNT = "timed_out_count"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.channel_reminders),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = context.getString(R.string.channel_reminders_desc) },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SAFETY,
                context.getString(R.string.channel_safety),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = context.getString(R.string.channel_safety_desc) },
        )
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showReminder(context: Context) {
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_bean)
            .setColor(0xFFF7D21A.toInt())
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(context.getString(R.string.reminder_text))
            .setContentIntent(openApp(context, requestCode = 10, intent = launchIntent(context)))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        post(context, ID_REMINDER, notification)
    }

    fun showTwoHours(context: Context, count: Int) {
        val intent = launchIntent(context).putExtra(EXTRA_TIMED_OUT_COUNT, count)
        val text = context.getString(R.string.two_hours_notification_text, countWord(count))
        val notification = NotificationCompat.Builder(context, CHANNEL_SAFETY)
            .setSmallIcon(R.drawable.ic_stat_bean)
            .setColor(0xFFFF5E63.toInt())
            .setContentTitle(context.getString(R.string.call_sheet_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(context, requestCode = 20, intent = intent))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
        post(context, ID_TWO_HOURS, notification)
    }

    fun cancelTwoHours(context: Context) = NotificationManagerCompat.from(context).cancel(ID_TWO_HOURS)

    private fun launchIntent(context: Context) =
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    private fun openApp(context: Context, requestCode: Int, intent: Intent): PendingIntent =
        PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun post(context: Context, id: Int, notification: android.app.Notification) {
        if (!canPost(context)) return
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the post; nothing more to do.
        }
    }
}
