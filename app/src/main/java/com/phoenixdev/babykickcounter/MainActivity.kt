package com.phoenixdev.babykickcounter

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.phoenixdev.babykickcounter.reminders.Notifications
import com.phoenixdev.babykickcounter.ui.nav.AppNavHost
import com.phoenixdev.babykickcounter.ui.theme.BabyKickCounterTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var ready = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !ready }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        handleIntent(intent)

        val container = KickApp.container(this)
        lifecycleScope.launch {
            val onboarded = container.settings.current().onboarded
            setContent {
                BabyKickCounterTheme {
                    AppNavHost(onboarded = onboarded)
                }
            }
            ready = true
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** A tap on the two-hour notification opens the call sheet. */
    private fun handleIntent(intent: Intent?) {
        val count = intent?.getIntExtra(Notifications.EXTRA_TIMED_OUT_COUNT, -1) ?: -1
        if (count < 0) return
        intent?.removeExtra(Notifications.EXTRA_TIMED_OUT_COUNT)
        val container = KickApp.container(this)
        Notifications.cancelTwoHours(this)
        if (!container.countingScreenVisible) container.pendingCallSheet.value = count
    }
}
