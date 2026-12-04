package com.phoenixdev.babykickcounter.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.phoenixdev.babykickcounter.ui.theme.InputShape
import com.phoenixdev.babykickcounter.ui.theme.Kick
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = Kick.colors.ink2)
}

@Composable
fun FieldHelp(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = Kick.colors.muted)
}

/** A read-only field that opens a picker, drawn like the board's inputs. */
@Composable
fun PickerField(label: String, value: String?, placeholder: String, help: String?, onClick: () -> Unit) {
    val c = Kick.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FieldLabel(label)
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(InputShape)
                .background(c.card)
                .border(1.dp, c.muted, InputShape)
                .clickable(role = Role.Button, onClickLabel = "Choose", onClick = onClick)
                .semantics { contentDescription = "$label, ${value ?: "not set"}" }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                value ?: placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = if (value != null) c.ink else c.muted,
            )
        }
        if (help != null) FieldHelp(help)
    }
}

@Composable
fun PhoneField(label: String, value: String, onValueChange: (String) -> Unit, help: String?, placeholder: String) {
    val c = Kick.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FieldLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it.filter { ch -> ch.isDigit() || ch in "+ ()-#*" }.take(24)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = c.muted) },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            shape = InputShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = c.card,
                unfocusedContainerColor = c.card,
                focusedBorderColor = c.link,
                unfocusedBorderColor = c.muted,
                cursorColor = c.ink,
            ),
        )
        if (help != null) FieldHelp(help)
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

/** Due-date picker: from four weeks ago to about 42 weeks ahead. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueDateDialog(initial: LocalDate?, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val c = Kick.colors
    val earliest = remember(today) { today.minusWeeks(4).toUtcMillis() }
    val latest = remember(today) { today.plusWeeks(42).toUtcMillis() }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.toUtcMillis(),
        initialDisplayedMonthMillis = (initial ?: today.plusWeeks(12)).toUtcMillis(),
        yearRange = today.year..today.plusWeeks(42).year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis in earliest..latest
        },
    )
    val colors = DatePickerDefaults.colors(
        containerColor = c.card,
        selectedDayContainerColor = c.ink,
        selectedDayContentColor = c.paper,
        todayDateBorderColor = c.muted,
        todayContentColor = c.ink,
        selectedYearContainerColor = c.ink,
        selectedYearContentColor = c.paper,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = colors,
        confirmButton = {
            TextLink("Done", onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onDismiss()
            })
        },
        dismissButton = { TextLink("Cancel", onClick = onDismiss, color = c.ink2) },
    ) {
        DatePicker(state = state, colors = colors, title = {
            Text("Due date", style = MaterialTheme.typography.labelMedium, color = c.ink2, modifier = Modifier.padding(start = 24.dp, top = 16.dp))
        })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeDialog(initial: LocalTime, is24h: Boolean, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val c = Kick.colors
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = is24h)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("Reminder time", style = MaterialTheme.typography.headlineSmall) },
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = c.paper2,
                    selectorColor = c.ink,
                    timeSelectorSelectedContainerColor = c.pear,
                    timeSelectorSelectedContentColor = c.ink,
                    timeSelectorUnselectedContainerColor = c.paper2,
                    periodSelectorSelectedContainerColor = c.pear,
                    periodSelectorSelectedContentColor = c.ink,
                    periodSelectorBorderColor = c.muted,
                ),
            )
        },
        confirmButton = { TextLink("Done", onClick = { onPick(LocalTime.of(state.hour, state.minute)); onDismiss() }) },
        dismissButton = { TextLink("Cancel", onClick = onDismiss, color = c.ink2) },
    )
}

/** A text-entry dialog for the maternity unit's number. */
@Composable
fun PhoneDialog(initial: String?, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val text = remember { androidx.compose.runtime.mutableStateOf(initial.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Kick.colors.card,
        title = { Text("Maternity unit", style = MaterialTheme.typography.headlineSmall) },
        text = {
            PhoneField(
                label = "Phone number",
                value = text.value,
                onValueChange = { text.value = it },
                help = "Called from the safety sheet. Leave empty to remove it.",
                placeholder = "0161 496 0000",
            )
        },
        confirmButton = { TextLink("Save", onClick = { onSave(text.value); onDismiss() }) },
        dismissButton = { TextLink("Cancel", onClick = onDismiss, color = Kick.colors.ink2) },
    )
}
