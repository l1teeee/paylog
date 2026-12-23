package com.personal.paylog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.personal.paylog.PaylogApp
import com.personal.paylog.alerts.RecurringCharges
import com.personal.paylog.data.PaymentRepository
import com.personal.paylog.data.Settings
import com.personal.paylog.data.SettingsStore
import com.personal.paylog.domain.DetectedRecurring
import com.personal.paylog.domain.MonthDetail
import com.personal.paylog.domain.MonthTotal
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.ScheduledPayment
import com.personal.paylog.domain.detectRecurring
import com.personal.paylog.domain.monthlyTotals
import com.personal.paylog.domain.summarizeMonth
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MonthsUiState(
    val isLoading: Boolean,
    val currency: String,
    val currencies: List<String>,
    val months: List<MonthTotal>,
    val detail: MonthDetail,
    val scheduled: List<ScheduledPayment>,
    val detected: List<DetectedRecurring>,
    val today: LocalDate,
)

class MonthsViewModel(
    private val repository: PaymentRepository,
    settingsStore: SettingsStore,
    private val recurringCharges: RecurringCharges,
) : ViewModel() {
    private val selectedMonth = MutableStateFlow<YearMonth?>(null)
    private val selectedCurrency = MutableStateFlow<String?>(null)
    private val now = MutableStateFlow(ZonedDateTime.now())
    private val allPayments = repository.payments.onEach { now.value = ZonedDateTime.now() }
    private val controls = combine(selectedMonth, selectedCurrency, now) { month, currency, now ->
        MonthsControls(month, currency, now)
    }

    val state: StateFlow<MonthsUiState> = combine(
        allPayments,
        settingsStore.settings,
        repository.scheduledPayments,
        controls,
    ) { payments, settings, scheduled, controls ->
        buildState(payments, settings, scheduled, controls)
    }.flowOn(Dispatchers.Default).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        MonthsUiState(
            isLoading = true,
            currency = "USD",
            currencies = listOf("USD"),
            months = monthlyTotals(emptyList(), "USD", now.value),
            detail = summarizeMonth(emptyList(), YearMonth.from(now.value), "USD", now.value),
            scheduled = emptyList(),
            detected = detectRecurring(emptyList(), now.value),
            today = now.value.toLocalDate(),
        ),
    )

    fun selectMonth(month: YearMonth) {
        selectedMonth.value = month
    }

    fun selectNextCurrency() {
        val current = state.value
        val index = current.currencies.indexOf(current.currency)
        selectedCurrency.value = current.currencies[(index + 1) % current.currencies.size]
    }

    fun stopScheduled(scheduledId: Long) {
        viewModelScope.launch { repository.stopScheduled(scheduledId) }
    }

    fun refresh() {
        val current = ZonedDateTime.now()
        now.value = current
        viewModelScope.launch { recurringCharges.registerDue(current) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PaylogApp
                MonthsViewModel(app.repository, app.settingsStore, app.recurringCharges)
            }
        }
    }
}

private data class MonthsControls(
    val month: YearMonth?,
    val currency: String?,
    val now: ZonedDateTime,
)

private fun buildState(
    payments: List<Payment>,
    settings: Settings,
    scheduled: List<ScheduledPayment>,
    controls: MonthsControls,
): MonthsUiState {
    val currencies = listOf(settings.defaultCurrency) + payments.map { it.currency }
        .filter { it != settings.defaultCurrency }.distinct().sorted()
    val currency = controls.currency?.takeIf { it in currencies } ?: settings.defaultCurrency
    val months = monthlyTotals(payments, currency, controls.now)
    val requestedMonth = controls.month ?: YearMonth.from(controls.now)
    val month = requestedMonth.takeIf { requested -> months.any { it.month == requested } } ?: months.first().month
    return MonthsUiState(
        isLoading = false,
        currency = currency,
        currencies = currencies,
        months = months,
        detail = summarizeMonth(payments, month, currency, controls.now),
        scheduled = scheduled,
        detected = detectRecurring(payments, controls.now),
        today = controls.now.toLocalDate(),
    )
}
