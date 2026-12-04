package com.phoenixdev.babykickcounter.ui.safety

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.phoenixdev.babykickcounter.R
import com.phoenixdev.babykickcounter.ui.bean.Bean
import com.phoenixdev.babykickcounter.ui.bean.BeanPose
import com.phoenixdev.babykickcounter.ui.components.BodyText
import com.phoenixdev.babykickcounter.ui.components.CardStockButton
import com.phoenixdev.babykickcounter.ui.components.KickIcons
import com.phoenixdev.babykickcounter.ui.components.ScreenHead
import com.phoenixdev.babykickcounter.ui.components.SmallText
import com.phoenixdev.babykickcounter.ui.components.StockStyle
import com.phoenixdev.babykickcounter.ui.components.TextLink
import com.phoenixdev.babykickcounter.ui.countWord
import com.phoenixdev.babykickcounter.ui.theme.Kick
import com.phoenixdev.babykickcounter.ui.theme.PillShape
import com.phoenixdev.babykickcounter.ui.theme.SheetShape
import com.phoenixdev.babykickcounter.ui.theme.Scrim

/** Why the call sheet is open. */
sealed interface CallReason {
    /** Two hours passed with fewer than ten movements. */
    data class TimedOut(val count: Int) : CallReason

    /** The user tapped "Movements feel different?". */
    data object FeelsDifferent : CallReason
}

/**
 * "Call your maternity unit now." Calm Bean, plain words, and the one Coral button.
 * Uses ACTION_DIAL, so no phone permission is needed; with no saved number the dialer opens empty.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallSheet(reason: CallReason, unitPhone: String?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val c = Kick.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SheetShape,
        containerColor = c.card,
        scrimColor = Scrim,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 16.dp, bottom = 8.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(PillShape)
                    .background(c.rule),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Bean(BeanPose.Calm, Modifier.width(96.dp))
            ScreenHead(stringResource(R.string.call_sheet_title), centered = true)
            val body = when (reason) {
                is CallReason.TimedOut -> stringResource(R.string.call_sheet_timed_out, countWord(reason.count))
                CallReason.FeelsDifferent -> stringResource(R.string.call_sheet_feel_different)
            }
            BodyText(body, centered = true)
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CardStockButton(
                    text = stringResource(if (unitPhone != null) R.string.call_unit else R.string.call_your_unit),
                    onClick = { dial(context, unitPhone) },
                    style = StockStyle.Loud,
                    icon = KickIcons.Phone,
                )
                if (unitPhone == null) {
                    SmallText(stringResource(R.string.call_sheet_no_number), centered = true)
                }
                TextLink(
                    text = stringResource(
                        if (reason is CallReason.TimedOut) R.string.call_sheet_already_called else R.string.close,
                    ),
                    onClick = onDismiss,
                )
            }
        }
    }
}

fun dial(context: Context, phone: String?) {
    val uri = if (phone.isNullOrBlank()) Uri.parse("tel:") else Uri.parse("tel:" + Uri.encode(phone))
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, context.getString(R.string.no_dialer, phone ?: ""), Toast.LENGTH_LONG).show()
    }
}
