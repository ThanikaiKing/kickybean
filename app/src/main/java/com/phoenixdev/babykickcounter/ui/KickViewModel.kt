package com.phoenixdev.babykickcounter.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.phoenixdev.babykickcounter.AppContainer
import com.phoenixdev.babykickcounter.KickApp

/** Builds a ViewModel from the app's container; use `createSavedStateHandle()` in [create] for nav args. */
@Composable
inline fun <reified VM : ViewModel> kickViewModel(crossinline create: CreationExtras.(AppContainer) -> VM): VM {
    val container = KickApp.container(LocalContext.current)
    return viewModel(factory = viewModelFactory { initializer { create(container) } })
}
