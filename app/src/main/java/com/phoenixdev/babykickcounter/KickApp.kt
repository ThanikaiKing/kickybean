package com.phoenixdev.babykickcounter

import android.app.Application
import android.content.Context
import com.phoenixdev.babykickcounter.data.SessionRepository
import com.phoenixdev.babykickcounter.data.db.KickDatabase
import com.phoenixdev.babykickcounter.data.prefs.SettingsRepository
import com.phoenixdev.babykickcounter.export.PdfExporter
import com.phoenixdev.babykickcounter.reminders.Notifications
import com.phoenixdev.babykickcounter.reminders.ReminderScheduler
import com.phoenixdev.babykickcounter.reminders.TwoHourAlarm
import com.phoenixdev.babykickcounter.ui.Haptics
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Clock

class KickApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.createChannels(this)
    }

    companion object {
        fun container(context: Context): AppContainer =
            (context.applicationContext as KickApp).container
    }
}

/** Manual DI root. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val clock: Clock = Clock.systemDefaultZone()
    val database: KickDatabase = KickDatabase.create(context)
    val sessions = SessionRepository(database.sessionDao())
    val settings = SettingsRepository(context)
    val reminders = ReminderScheduler(context, clock)
    val twoHourAlarm = TwoHourAlarm(context)
    val haptics = Haptics(context)
    val pdfExporter = PdfExporter(context)

    /** Movement count of a session that timed out while the counting screen wasn't showing. */
    val pendingCallSheet = MutableStateFlow<Int?>(null)

    /** Set by the counting screen while it is on top; main thread only. */
    @Volatile var countingScreenVisible: Boolean = false
}
