package com.phoenixdev.babykickcounter.ui.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.phoenixdev.babykickcounter.AppContainer
import com.phoenixdev.babykickcounter.R
import com.phoenixdev.babykickcounter.data.prefs.ReminderSlot
import com.phoenixdev.babykickcounter.ui.bean.BeanPose
import com.phoenixdev.babykickcounter.ui.components.AppBar
import com.phoenixdev.babykickcounter.ui.components.AppBarMeta
import com.phoenixdev.babykickcounter.ui.components.BeanOnHill
import com.phoenixdev.babykickcounter.ui.components.BodyText
import com.phoenixdev.babykickcounter.ui.components.CardStockButton
import com.phoenixdev.babykickcounter.ui.components.DueDateDialog
import com.phoenixdev.babykickcounter.ui.components.KickIcons
import com.phoenixdev.babykickcounter.ui.components.PhoneField
import com.phoenixdev.babykickcounter.ui.components.PickerField
import com.phoenixdev.babykickcounter.ui.components.Pills
import com.phoenixdev.babykickcounter.ui.components.Push
import com.phoenixdev.babykickcounter.ui.components.ScreenColumn
import com.phoenixdev.babykickcounter.ui.components.ScreenHead
import com.phoenixdev.babykickcounter.ui.components.SmallText
import com.phoenixdev.babykickcounter.ui.kickViewModel
import com.phoenixdev.babykickcounter.ui.longDateLabel
import com.phoenixdev.babykickcounter.ui.theme.Kick
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun WelcomeScreen(onNext: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        AppBar { AppBarMeta("1 of 2") }
        ScreenColumn(centered = true) {
            Push()
            BeanOnHill(BeanPose.Idle)
            ScreenHead("Hello, I’m Bean.", centered = true)
            BodyText("I’ll help you count baby’s movements each day, from week 28.", centered = true)
            Push()
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CardStockButton("Set up counting", onClick = onNext)
                SmallText(stringResource(R.string.disclaimer_short), centered = true)
            }
        }
    }
}

data class SetupUiState(
    val dueDate: LocalDate? = null,
    val phone: String = "",
    val slot: ReminderSlot? = ReminderSlot.EVENING,
    val accepted: Boolean = false,
    val saving: Boolean = false,
)

class SetupViewModel(private val c: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(SetupUiState())
    val state: StateFlow<SetupUiState> = _state.asStateFlow()
    val today: LocalDate get() = LocalDate.now(c.clock)

    fun setDueDate(date: LocalDate) = _state.update { it.copy(dueDate = date) }
    fun setPhone(phone: String) = _state.update { it.copy(phone = phone) }
    fun setSlot(slot: ReminderSlot?) = _state.update { it.copy(slot = slot) }
    fun setAccepted(accepted: Boolean) = _state.update { it.copy(accepted = accepted) }

    /** Saves setup. The reminder is switched on only if notifications are allowed. */
    fun finish(notificationsAllowed: Boolean, then: () -> Unit) {
        val s = _state.value
        if (!s.accepted || s.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            c.settings.setDueDate(s.dueDate)
            c.settings.setUnitPhone(s.phone)
            val slot = s.slot
            val reminderOn = slot != null && notificationsAllowed
            c.settings.setReminder(reminderOn, slot?.time)
            if (reminderOn) c.reminders.schedule(slot!!.time) else c.reminders.cancel()
            c.settings.completeOnboarding(c.clock.instant())
            then()
        }
    }
}

@Composable
fun SetupScreen(onBack: () -> Unit, onDone: () -> Unit) {
    val vm = kickViewModel { SetupViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pickDate by remember { mutableStateOf(false) }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.finish(notificationsAllowed = granted, then = onDone)
    }
    val finish = {
        val needsAsk = state.slot != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsAsk) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else vm.finish(notificationsAllowed = true, then = onDone)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        AppBar(navigationIcon = KickIcons.Back, navigationLabel = "Back", onNavigate = onBack) { AppBarMeta("2 of 2") }
        ScreenColumn {
            ScreenHead("Two things, then we’re ready.")
            PickerField(
                label = "Due date",
                value = state.dueDate?.let(::longDateLabel),
                placeholder = "Choose a date",
                help = "Shows your week on the Today screen.",
                onClick = { pickDate = true },
            )
            PhoneField(
                label = "Maternity unit phone",
                value = state.phone,
                onValueChange = vm::setPhone,
                help = "So help is one tap away, day or night.",
                placeholder = "0161 496 0000",
            )
            Pills(
                legend = "Remind me each day",
                options = listOf(
                    ReminderSlot.MORNING to "Morning",
                    ReminderSlot.AFTERNOON to "Afternoon",
                    ReminderSlot.EVENING to "Evening",
                ),
                selected = state.slot,
                onSelect = vm::setSlot,
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = state.accepted, role = Role.Checkbox, onValueChange = vm::setAccepted),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Checkbox(
                    checked = state.accepted,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = Kick.colors.mint, uncheckedColor = Kick.colors.muted, checkmarkColor = Kick.colors.card),
                )
                Text(stringResource(R.string.disclaimer_accept), style = MaterialTheme.typography.bodyLarge, color = Kick.colors.ink2)
            }
            // Above the spacer, so the button doesn't jump when the hint goes.
            if (!state.accepted) SmallText("Tick the box above to finish. Everything else can wait.")
            Push()
            CardStockButton("Finish setup", onClick = finish, enabled = state.accepted, loading = state.saving)
        }
    }

    if (pickDate) {
        DueDateDialog(initial = state.dueDate, today = vm.today, onPick = vm::setDueDate, onDismiss = { pickDate = false })
    }
}
