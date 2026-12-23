package com.personal.paylog.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.personal.paylog.PaylogApp
import com.personal.paylog.alerts.PaymentNotifier
import com.personal.paylog.data.PLAY_SERVICES_PACKAGE
import com.personal.paylog.data.PaymentRepository
import com.personal.paylog.data.SettingsStore
import com.personal.paylog.data.WALLET_PACKAGE
import com.personal.paylog.data.canPostNotifications
import com.personal.paylog.data.hasNotificationAccess
import com.personal.paylog.data.rebindListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val hasAccess: Boolean?,
    val defaultCurrency: String,
    val sourcePackages: Set<String>,
    val alertsEnabled: Boolean,
    val alertsAllowed: Boolean,
)

class SettingsViewModel(
    private val application: Application,
    private val repository: PaymentRepository,
    private val settingsStore: SettingsStore,
    private val notifier: PaymentNotifier,
) : ViewModel() {
    private val access = MutableStateFlow<Boolean?>(null)
    private val alertsAllowed = MutableStateFlow(true)

    val state: StateFlow<SettingsUiState> = combine(
        access,
        settingsStore.settings,
        alertsAllowed,
    ) { access, settings, allowed ->
        SettingsUiState(access, settings.defaultCurrency, settings.sourcePackages, settings.alertsEnabled, allowed)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SettingsUiState(null, "USD", setOf(WALLET_PACKAGE, PLAY_SERVICES_PACKAGE), true, true),
    )

    fun refreshAccess() {
        alertsAllowed.value = canPostNotifications(application)
        val granted = hasNotificationAccess(application)
        access.value = granted
        if (granted) rebindListener(application)
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAlertsEnabled(enabled) }
    }

    fun setDefaultCurrency(currency: String) {
        viewModelScope.launch { settingsStore.setDefaultCurrency(currency) }
    }

    fun setSourceEnabled(packageName: String, enabled: Boolean) {
        viewModelScope.launch { settingsStore.setSourceEnabled(packageName, enabled) }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAll()
            notifier.cancelAll()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PaylogApp
                SettingsViewModel(app, app.repository, app.settingsStore, app.paymentNotifier)
            }
        }
    }
}
