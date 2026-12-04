package com.phoenixdev.kickybean.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.phoenixdev.kickybean.R
import com.phoenixdev.kickybean.ui.bean.Bean
import com.phoenixdev.kickybean.ui.bean.BeanPose
import com.phoenixdev.kickybean.ui.components.AppBar
import com.phoenixdev.kickybean.ui.components.BodyText
import com.phoenixdev.kickybean.ui.components.KickIcons
import com.phoenixdev.kickybean.ui.components.ScreenColumn
import com.phoenixdev.kickybean.ui.components.ScreenHead
import com.phoenixdev.kickybean.ui.components.SmallText
import com.phoenixdev.kickybean.ui.components.TextLink
import com.phoenixdev.kickybean.ui.theme.Kick

/** Published from PRIVACY.md and TERMS.md by the Pages workflow; also set in Play Console. */
const val PRIVACY_POLICY_URL = "https://thanikaiking.github.io/kickybean/privacy/"
const val TERMS_URL = "https://thanikaiking.github.io/kickybean/terms/"

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    // No browser installed is rare; ignore the tap rather than crash.
    val open: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }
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
            // TextLink pads 12dp each side; pull the row left so the text lines up with the body.
            Row(Modifier.offset(x = (-12).dp)) {
                TextLink(stringResource(R.string.about_privacy_link), onClick = { open(PRIVACY_POLICY_URL) })
                TextLink(stringResource(R.string.about_terms_link), onClick = { open(TERMS_URL) })
            }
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
