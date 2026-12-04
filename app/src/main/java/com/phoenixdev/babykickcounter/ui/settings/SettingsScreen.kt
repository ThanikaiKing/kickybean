package com.phoenixdev.babykickcounter.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.phoenixdev.babykickcounter.AppContainer
import com.phoenixdev.babykickcounter.data.prefs.ReminderSlot
import com.phoenixdev.babykickcounter.data.prefs.Settings
import com.phoenixdev.babykickcounter.domain.Gestation
import com.phoenixdev.babykickcounter.reminders.Notifications
import com.phoenixdev.babykickcounter.ui.capitalised
import com.phoenixdev.babykickcounter.ui.components.AppBar
import com.phoenixdev.babykickcounter.ui.components.DueDateDialog
import com.phoenixdev.babykickcounter.ui.components.KickIcons
import com.phoenixdev.babykickcounter.ui.components.KickSwitch
import com.phoenixdev.babykickcounter.ui.components.ListRow
import com.phoenixdev.babykickcounter.ui.components.PhoneDialog
import com.phoenixdev.babykickcounter.ui.components.ReminderTimeDialog
import com.phoenixdev.babykickcounter.ui.components.RowValue
import com.phoenixdev.babykickcounter.ui.components.ScreenColumn
import com.phoenixdev.babykickcounter.ui.components.TextLink
import com.phoenixdev.babykickcounter.ui.gestationLabel
import com.phoenixdev.babykickcounter.ui.kickViewModel
import com.phoenixdev.babykickcounter.ui.longDateLabel
import com.phoenixdev.babykickcounter.ui.theme.Kick
import com.phoenixdev.babykickcounter.ui.timeLabel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<Settings> = c.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    val today: LocalDate get() = LocalDate.now(c.clock)

    fun setDueDate(date: LocalDate) = viewModelScope.launch { c.settings.setDueDate(date) }
    fun setPhone(phone: String) = viewModelScope.launch { c.settings.setUnitPhone(phone) }
    fun setHaptics(on: Boolean) = viewModelScope.launch { c.settings.setHaptics(on) }
    fun setDoubleTapGuard(on: Boolean) = viewModelScope.launch { c.settings.setDoubleTapGuard(on) }

    fun setReminder(enabled: Boolean, time: LocalTime = settings.value.reminderTime) = viewModelScope.launch {
        c.settings.setReminder(enabled, time)
        if (enabled) c.reminders.schedule(time) else c.reminders.cancel()
    }
}

@Composable
fun SettingsScreen(onShare: () -> Unit, onAbout: () -> Unit) {
    val vm = kickViewModel { SettingsViewModel(it) }
    val s by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val is24h = DateFormat.is24HourFormat(context)
    var dialog by remember { mutableStateOf<String?>(null) }
    var canNotify by remember { mutableStateOf(Notifications.canPost(context)) }

    LifecycleResumeEffect(Unit) {
        canNotify = Notifications.canPost(context)
        onPauseOrDispose { }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        canNotify = granted
        if (granted) vm.setReminder(true)
    }
    val turnReminderOn = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setReminder(true)
        }
    }

    Column(Modifier.fillMaxSize()) {
        AppBar(title = "Settings")
        ScreenColumn {
            Column {
                val due = s.dueDate
                ListRow(
                    title = "Due date",
                    caption = due?.let { d -> Gestation.from(d, vm.today)?.let { gestationLabel(it) + " today" } } ?: "Shows your week on Today",
                    onClick = { dialog = "date" },
                    showDivider = false,
                ) { RowValue(due?.let(::longDateLabel) ?: "Add") }

                ListRow(
                    title = "Maternity unit",
                    caption = "Called from the safety sheet",
                    onClick = { dialog = "phone" },
                ) { RowValue(s.unitPhone ?: "Add") }

                val slot = ReminderSlot.of(s.reminderTime).name.lowercase().capitalised()
                ListRow(
                    title = "Daily reminder",
                    caption = when {
                        s.reminderEnabled && !canNotify -> "Notifications are off for this app"
                        else -> "$slot, ${timeLabel(s.reminderTime, is24h)}. Tap to change"
                    },
                    onClick = { dialog = "time" },
                ) {
                    KickSwitch(
                        checked = s.reminderEnabled,
                        onCheckedChange = { on -> if (on) turnReminderOn() else vm.setReminder(false) },
                    )
                }
                if (s.reminderEnabled && !canNotify) {
                    TextLink("Open notification settings", onClick = {
                        context.startActivity(
                            Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    })
                }

                ListRow(
                    title = "Buzz on each tap",
                    caption = "So you can count eyes closed",
                    onClick = { vm.setHaptics(!s.hapticsOn) },
                    role = Role.Switch,
                ) { KickSwitch(checked = s.hapticsOn, onCheckedChange = null) }

                ListRow(
                    title = "Ignore double taps",
                    caption = "Taps within a second count once",
                    onClick = { vm.setDoubleTapGuard(!s.doubleTapGuardOn) },
                    role = Role.Switch,
                ) { KickSwitch(checked = s.doubleTapGuardOn, onCheckedChange = null) }

                ListRow(
                    title = "Share with my midwife",
                    caption = "A PDF of every count",
                    onClick = onShare,
                ) { Icon(KickIcons.Share, contentDescription = null, tint = Kick.colors.muted) }

                ListRow(
                    title = "About counting and safety",
                    caption = "When to call, what counts",
                    onClick = onAbout,
                ) { Icon(KickIcons.Chevron, contentDescription = null, tint = Kick.colors.muted) }
            }
        }
    }

    when (dialog) {
        "date" -> DueDateDialog(s.dueDate, vm.today, onPick = { vm.setDueDate(it) }, onDismiss = { dialog = null })
        "phone" -> PhoneDialog(s.unitPhone, onSave = { vm.setPhone(it) }, onDismiss = { dialog = null })
        "time" -> ReminderTimeDialog(
            initial = s.reminderTime,
            is24h = is24h,
            onPick = { time -> if (s.reminderEnabled) vm.setReminder(true, time) else vm.setReminder(false, time) },
            onDismiss = { dialog = null },
        )
    }
}
