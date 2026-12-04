package com.phoenixdev.kickybean

import android.app.Application
import android.content.Context
import com.phoenixdev.kickybean.data.SessionRepository
import com.phoenixdev.kickybean.data.db.KickDatabase
import com.phoenixdev.kickybean.data.prefs.SettingsRepository
import com.phoenixdev.kickybean.export.PdfExporter
import com.phoenixdev.kickybean.reminders.Notifications
import com.phoenixdev.kickybean.reminders.ReminderScheduler
import com.phoenixdev.kickybean.reminders.TwoHourAlarm
import com.phoenixdev.kickybean.ui.Haptics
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
