package com.phoenixdev.babykickcounter.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.phoenixdev.babykickcounter.R
import com.phoenixdev.babykickcounter.ui.bean.Bean
import com.phoenixdev.babykickcounter.ui.bean.BeanPose
import com.phoenixdev.babykickcounter.ui.components.AppBar
import com.phoenixdev.babykickcounter.ui.components.BodyText
import com.phoenixdev.babykickcounter.ui.components.KickIcons
import com.phoenixdev.babykickcounter.ui.components.ScreenColumn
import com.phoenixdev.babykickcounter.ui.components.ScreenHead
import com.phoenixdev.babykickcounter.ui.components.SmallText
import com.phoenixdev.babykickcounter.ui.theme.Kick

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        AppBar(title = "About counting", navigationIcon = KickIcons.Back, navigationLabel = "Back", onNavigate = onBack)
        ScreenColumn {
            Bean(BeanPose.Calm, Modifier.width(96.dp))
            ScreenHead("Counting with Bean, and when to call.")
            Section(R.string.about_when_title, R.string.about_when_body)
            Section(R.string.about_what_title, R.string.about_what_body)
            Section(R.string.about_how_title, R.string.about_how_body)
            Section(R.string.about_not_title, R.string.about_not_body)
            Section(R.string.about_privacy_title, R.string.about_privacy_body)
            SmallText(stringResource(R.string.about_credits))
        }
    }
}

@Composable
private fun Section(title: Int, body: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            color = Kick.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        BodyText(stringResource(body))
    }
}
