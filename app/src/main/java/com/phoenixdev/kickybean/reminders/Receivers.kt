package com.phoenixdev.kickybean.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.phoenixdev.kickybean.KickApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Runs [block] off the main thread while keeping the broadcast alive. */
private fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = KickApp.container(context)
        runAsync {
            val settings = container.settings.current()
            if (!settings.reminderEnabled) return@runAsync
            // Skip the nudge if a count is already under way.
            if (container.sessions.active()?.isStarted != true) Notifications.showReminder(context)
            container.reminders.schedule(settings.reminderTime)
        }
    }
}

/** Restores the daily reminder after a reboot, an app update, or a clock or time-zone change. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> Unit
            else -> return
        }
        val container = KickApp.container(context)
        runAsync {
            val settings = container.settings.current()
            if (settings.reminderEnabled) container.reminders.schedule(settings.reminderTime)
        }
    }
}
