package com.personal.paylog.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.StateFlow

private const val TAB_KEY = "tab"

internal enum class Tab { INICIO, MOVIMIENTOS, MESES, PENDIENTES, AJUSTES }

internal class NavigationViewModel(
    private val savedState: SavedStateHandle,
) : ViewModel() {
    val tab: StateFlow<Tab> = savedState.getStateFlow(TAB_KEY, Tab.INICIO)

    fun select(tab: Tab) {
        savedState[TAB_KEY] = tab
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                NavigationViewModel(createSavedStateHandle())
            }
        }
    }
}
