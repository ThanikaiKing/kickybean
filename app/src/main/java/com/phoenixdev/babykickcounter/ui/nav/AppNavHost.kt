package com.phoenixdev.babykickcounter.ui.nav

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.phoenixdev.babykickcounter.KickApp
import com.phoenixdev.babykickcounter.data.prefs.Settings
import com.phoenixdev.babykickcounter.ui.components.KickIcons
import com.phoenixdev.babykickcounter.ui.counting.CountingScreen
import com.phoenixdev.babykickcounter.ui.counting.DoneScreen
import com.phoenixdev.babykickcounter.ui.history.HistoryScreen
import com.phoenixdev.babykickcounter.ui.history.SessionDetailScreen
import com.phoenixdev.babykickcounter.ui.onboarding.SetupScreen
import com.phoenixdev.babykickcounter.ui.onboarding.WelcomeScreen
import com.phoenixdev.babykickcounter.ui.safety.CallReason
import com.phoenixdev.babykickcounter.ui.safety.CallSheet
import com.phoenixdev.babykickcounter.ui.settings.AboutScreen
import com.phoenixdev.babykickcounter.ui.settings.ExportScreen
import com.phoenixdev.babykickcounter.ui.settings.SettingsScreen
import com.phoenixdev.babykickcounter.ui.theme.Kick
import com.phoenixdev.babykickcounter.ui.theme.paper
import com.phoenixdev.babykickcounter.ui.today.TodayScreen

object Routes {
    const val WELCOME = "welcome"
    const val SETUP = "setup"
    const val TODAY = "today"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val COUNTING = "counting"
    const val DONE = "done/{id}"
    const val SESSION = "session/{id}"
    const val EXPORT = "export"
    const val ABOUT = "about"

    fun done(id: Long) = "done/$id"
    fun session(id: Long) = "session/$id"
}

private const val DISCARDED_KEY = "discarded"

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.TODAY, "Today", KickIcons.Today),
    Tab(Routes.HISTORY, "History", KickIcons.History),
    Tab(Routes.SETTINGS, "Settings", KickIcons.Settings),
)

@Composable
fun AppNavHost(onboarded: Boolean) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val container = KickApp.container(LocalContext.current)
    val pendingTimeout by container.pendingCallSheet.collectAsStateWithLifecycle()
    val settings by container.settings.settings.collectAsStateWithLifecycle(Settings())

    Box(Modifier.fillMaxSize().paper(Kick.colors.paper)) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(snackbar) { data ->
                    Snackbar(
                        data,
                        containerColor = Kick.colors.ink,
                        contentColor = Kick.colors.paper,
                        actionColor = Kick.colors.pear,
                    )
                }
            },
            bottomBar = { if (route in tabs.map { it.route }) BottomBar(nav, route) },
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = if (onboarded) Routes.TODAY else Routes.WELCOME,
                modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                enterTransition = { fadeIn(tween(220)) },
                exitTransition = { fadeOut(tween(120)) },
                popEnterTransition = { fadeIn(tween(220)) },
                popExitTransition = { fadeOut(tween(120)) },
            ) {
                composable(Routes.WELCOME) { WelcomeScreen(onNext = { nav.navigate(Routes.SETUP) }) }
                composable(Routes.SETUP) {
                    SetupScreen(
                        onBack = { nav.popBackStack() },
                        onDone = {
                            nav.navigate(Routes.TODAY) { popUpTo(Routes.WELCOME) { inclusive = true } }
                        },
                    )
                }
                composable(Routes.TODAY) { backStackEntry ->
                    val discarded by backStackEntry.savedStateHandle
                        .getStateFlow<Long?>(DISCARDED_KEY, null)
                        .collectAsStateWithLifecycle()
                    TodayScreen(
                        snackbar = snackbar,
                        discardedId = discarded,
                        onDiscardHandled = { backStackEntry.savedStateHandle[DISCARDED_KEY] = null },
                        onStartCounting = { nav.navigate(Routes.COUNTING) { launchSingleTop = true } },
                    )
                }
                composable(Routes.HISTORY) {
                    HistoryScreen(
                        onStartCounting = { nav.navigate(Routes.COUNTING) { launchSingleTop = true } },
                        onOpenSession = { nav.navigate(Routes.session(it)) },
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onShare = { nav.navigate(Routes.EXPORT) },
                        onAbout = { nav.navigate(Routes.ABOUT) },
                    )
                }
                composable(Routes.COUNTING) {
                    CountingScreen(
                        onClose = { nav.popBackStack() },
                        onCompleted = { id ->
                            nav.navigate(Routes.done(id)) { popUpTo(Routes.COUNTING) { inclusive = true } }
                        },
                    )
                }
                composable(Routes.DONE, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                    DoneScreen(
                        onSaved = { backToToday(nav) },
                        onDiscarded = { id ->
                            backToToday(nav)
                            nav.getBackStackEntry(Routes.TODAY).savedStateHandle[DISCARDED_KEY] = id
                        },
                    )
                }
                composable(Routes.SESSION, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                    SessionDetailScreen(onBack = { nav.popBackStack() })
                }
                composable(Routes.EXPORT) { ExportScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.ABOUT) { AboutScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }

    // A count that timed out while the counting screen wasn't showing (from the notification,
    // or found on launch). The counting screen handles its own timeouts.
    pendingTimeout?.let { count ->
        if (route != Routes.COUNTING) {
            CallSheet(CallReason.TimedOut(count), settings.unitPhone, onDismiss = { container.pendingCallSheet.value = null })
        }
    }
}

private fun backToToday(nav: NavHostController) {
    if (!nav.popBackStack(Routes.TODAY, inclusive = false)) {
        nav.navigate(Routes.TODAY) { launchSingleTop = true }
    }
}

@Composable
private fun BottomBar(nav: NavHostController, current: String?) {
    val c = Kick.colors
    Column {
        HorizontalDivider(thickness = 1.dp, color = c.rule)
        NavigationBar(containerColor = c.paper2, tonalElevation = 0.dp) {
            tabs.forEach { tab ->
                val selected = current == tab.route
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        if (!selected) {
                            nav.navigate(tab.route) {
                                popUpTo(Routes.TODAY) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    icon = { Icon(tab.icon, contentDescription = null) },
                    label = {
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = c.ink,
                        selectedTextColor = c.ink,
                        indicatorColor = c.pear,
                        unselectedIconColor = c.ink2,
                        unselectedTextColor = c.ink2,
                    ),
                )
            }
        }
    }
}
