package com.phoenixdev.kickybean.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

data class Settings(
    val dueDate: LocalDate? = null,
    val reminderEnabled: Boolean = false,
    val reminderTime: LocalTime = ReminderSlot.EVENING.time,
    val hapticsOn: Boolean = true,
    val doubleTapGuardOn: Boolean = true,
    val onboarded: Boolean = false,
    val disclaimerAcceptedAt: Instant? = null,
)

enum class ReminderSlot(val time: LocalTime) {
    MORNING(LocalTime.of(9, 0)),
    AFTERNOON(LocalTime.of(14, 0)),
    EVENING(LocalTime.of(19, 30));

    companion object {
        fun of(time: LocalTime): ReminderSlot = when {
            time.hour < 12 -> MORNING
            time.hour < 17 -> AFTERNOON
            else -> EVENING
        }
    }
}

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {

    private val store = context.applicationContext.settingsStore

    private object Keys {
        val dueDate = stringPreferencesKey("due_date")
        /** The maternity unit's number, stored by version 1.0 only. */
        val removedUnitPhone = stringPreferencesKey("unit_phone")
        val reminderEnabled = booleanPreferencesKey("reminder_enabled")
        val reminderTime = stringPreferencesKey("reminder_time")
        val hapticsOn = booleanPreferencesKey("haptics_on")
        val doubleTapGuardOn = booleanPreferencesKey("double_tap_guard_on")
        val onboarded = booleanPreferencesKey("onboarded")
        val disclaimerAcceptedAt = longPreferencesKey("disclaimer_accepted_at")
    }

    val settings: Flow<Settings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            Settings(
                dueDate = p[Keys.dueDate]?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                reminderEnabled = p[Keys.reminderEnabled] ?: false,
                reminderTime = p[Keys.reminderTime]?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                    ?: ReminderSlot.EVENING.time,
                hapticsOn = p[Keys.hapticsOn] ?: true,
                doubleTapGuardOn = p[Keys.doubleTapGuardOn] ?: true,
                onboarded = p[Keys.onboarded] ?: false,
                disclaimerAcceptedAt = p[Keys.disclaimerAcceptedAt]?.let(Instant::ofEpochMilli),
            )
        }

    suspend fun current(): Settings = settings.first()

    suspend fun setDueDate(date: LocalDate?) = store.edit {
        if (date == null) it.remove(Keys.dueDate) else it[Keys.dueDate] = date.toString()
    }

    /** Deletes settings that older versions stored and this one no longer uses. */
    suspend fun dropRemovedSettings() {
        if (store.data.first().contains(Keys.removedUnitPhone)) store.edit { it.remove(Keys.removedUnitPhone) }
    }

    suspend fun setReminder(enabled: Boolean, time: LocalTime? = null) = store.edit {
        it[Keys.reminderEnabled] = enabled
        if (time != null) it[Keys.reminderTime] = time.toString()
    }

    suspend fun setHaptics(on: Boolean) = store.edit { it[Keys.hapticsOn] = on }

    suspend fun setDoubleTapGuard(on: Boolean) = store.edit { it[Keys.doubleTapGuardOn] = on }

    suspend fun completeOnboarding(acceptedAt: Instant) = store.edit {
        it[Keys.onboarded] = true
        it[Keys.disclaimerAcceptedAt] = acceptedAt.toEpochMilli()
    }
}
