package com.phoenixdev.kickybean

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.phoenixdev.kickybean.ui.nav.AppNavHost
import com.phoenixdev.kickybean.ui.theme.BabyKickCounterTheme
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
        val container = KickApp.container(this)
        lifecycleScope.launch {
            container.settings.dropRemovedSettings()
            val onboarded = container.settings.current().onboarded
            setContent {
                BabyKickCounterTheme {
                    AppNavHost(onboarded = onboarded)
                }
            }
            ready = true
        }
    }
}
