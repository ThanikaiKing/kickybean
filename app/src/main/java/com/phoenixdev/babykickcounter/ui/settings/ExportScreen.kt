package com.phoenixdev.babykickcounter.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.text.format.DateFormat
import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.phoenixdev.babykickcounter.AppContainer
import com.phoenixdev.babykickcounter.domain.CountSession
import com.phoenixdev.babykickcounter.ui.components.AlertBox
import com.phoenixdev.babykickcounter.ui.components.AppBar
import com.phoenixdev.babykickcounter.ui.components.BodyText
import com.phoenixdev.babykickcounter.ui.components.CardStockButton
import com.phoenixdev.babykickcounter.ui.components.KickIcons
import com.phoenixdev.babykickcounter.ui.components.Push
import com.phoenixdev.babykickcounter.ui.components.ScreenColumn
import com.phoenixdev.babykickcounter.ui.components.ScreenHead
import com.phoenixdev.babykickcounter.ui.components.SkeletonBar
import com.phoenixdev.babykickcounter.ui.kickViewModel
import com.phoenixdev.babykickcounter.ui.longDateLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class ExportUiState(
    val loading: Boolean = true,
    val sessions: List<CountSession> = emptyList(),
    val busy: Boolean = false,
    val error: Boolean = false,
)

class ExportViewModel(private val c: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(ExportUiState())
    val state: StateFlow<ExportUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { _state.update { it.copy(loading = false, sessions = c.sessions.finished()) } }
    }

    fun export(is24h: Boolean, onReady: (Intent) -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = false) }
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val sessions = c.sessions.finished()
                    val uri = c.pdfExporter.write(sessions, c.settings.current(), LocalDate.now(c.clock), c.clock.zone, is24h)
                    c.pdfExporter.shareIntent(uri)
                }
            }
            result.exceptionOrNull()?.let { Log.e("Export", "PDF export failed", it) }
            _state.update { it.copy(busy = false, error = result.isFailure) }
            result.getOrNull()?.let(onReady)
        }
    }
}

@Composable
fun ExportScreen(onBack: () -> Unit) {
    val vm = kickViewModel { ExportViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val is24h = DateFormat.is24HourFormat(context)

    Column(Modifier.fillMaxSize()) {
        AppBar(title = "Share with my midwife", navigationIcon = KickIcons.Back, navigationLabel = "Back", onNavigate = onBack)
        ScreenColumn {
            if (state.error) {
                AlertBox(
                    "The PDF wasn’t saved.",
                    "Your phone may be low on space. Free some up, then try again. Your counts are safe.",
                )
            } else {
                ScreenHead("A PDF of every count.")
                BodyText("It lists each count’s date and time, how long ten took, and how the movements felt, so your midwife can see your pattern.")
                when {
                    state.loading -> SkeletonBar()
                    state.sessions.isEmpty() -> BodyText("There are no counts to share yet.")
                    else -> {
                        val first = state.sessions.minOf { it.startedAt!! }.atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        val n = state.sessions.size
                        BodyText("$n ${if (n == 1) "count" else "counts"} since ${longDateLabel(first)}.")
                    }
                }
            }
            Push()
            CardStockButton(
                text = if (state.error) "Try again" else "Create PDF and share",
                onClick = {
                    vm.export(is24h) { intent ->
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            // No app can receive a PDF; the file stays in the cache.
                        }
                    }
                },
                icon = KickIcons.Share,
                loading = state.busy,
                enabled = !state.loading && state.sessions.isNotEmpty(),
            )
        }
    }
}
