package com.phoenixdev.babykickcounter.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.phoenixdev.babykickcounter.KickApp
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

class TwoHourReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = KickApp.container(context)
        // Both read on the main thread, where onReceive runs.
        val inForeground = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        if (inForeground && container.countingScreenVisible) return // That screen opens the call sheet itself.
        runAsync {
            val now = container.clock.instant()
            val timedOut = container.sessions.timeOutStale(now).maxByOrNull { it.startedAt!! } ?: return@runAsync
            if (inForeground) {
                container.pendingCallSheet.value = timedOut.count
            } else {
                Notifications.showTwoHours(context, timedOut.count)
            }
        }
    }

    companion object {
        const val EXTRA_SESSION_ID = "session_id"
    }
}

/** Restores alarms after a reboot, an app update, or a clock or time-zone change. */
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
            container.sessions.active()?.let { container.twoHourAlarm.sync(it) }
        }
    }
}
