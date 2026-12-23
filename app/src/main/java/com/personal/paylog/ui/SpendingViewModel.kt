package com.personal.paylog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.personal.paylog.PaylogApp
import com.personal.paylog.data.PaymentRepository
import com.personal.paylog.data.Settings
import com.personal.paylog.data.SettingsStore
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.PeriodRange
import com.personal.paylog.domain.SpendingSummary
import com.personal.paylog.domain.currentWindow
import com.personal.paylog.domain.summarizeSpending
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SpendingUiState(
    val isLoading: Boolean,
    val range: PeriodRange,
    val currencies: List<String>,
    val summary: SpendingSummary,
    val lastPayment: Payment?,
    val payments: List<Payment>,
    val query: String,
    val now: ZonedDateTime,
)

class SpendingViewModel(
    private val repository: PaymentRepository,
    settingsStore: SettingsStore,
) : ViewModel() {
    private val range = MutableStateFlow(PeriodRange.LAST_30_DAYS)
    private val query = MutableStateFlow("")
    private val now = MutableStateFlow(ZonedDateTime.now())
    private val selectedCurrency = MutableStateFlow<String?>(null)
    private val allPayments = repository.payments.onEach { now.value = ZonedDateTime.now() }

    // While the screen stays visible, "Hoy", the range window and the 10-minute highlight still move on.
    private val clock: Flow<Nothing> = flow {
        while (true) {
            delay(CLOCK_TICK_MILLIS)
            now.value = ZonedDateTime.now()
        }
    }
    private val controls = combine(range, query, now, selectedCurrency) { range, query, now, selected ->
        Controls(range, query, now, selected)
    }

    val state: StateFlow<SpendingUiState> = merge(
        combine(allPayments, settingsStore.settings, controls) { payments, settings, controls ->
            buildState(payments, settings, controls)
        },
        clock,
    ).flowOn(Dispatchers.Default).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SpendingUiState(
            isLoading = true,
            range = PeriodRange.LAST_30_DAYS,
            currencies = listOf("USD"),
            summary = summarizeSpending(emptyList(), PeriodRange.LAST_30_DAYS, "USD", now.value),
            lastPayment = null,
            payments = emptyList(),
            query = "",
            now = now.value,
        ),
    )

    fun selectRange(range: PeriodRange) {
        this.range.value = range
    }

    fun selectNextCurrency() {
        val current = state.value
        val index = current.currencies.indexOf(current.summary.currency)
        selectedCurrency.value = current.currencies[(index + 1) % current.currencies.size]
    }

    fun setQuery(query: String) {
        this.query.value = query
    }

    fun refreshNow() {
        now.value = ZonedDateTime.now()
    }

    fun deletePayment(paymentId: Long) {
        viewModelScope.launch { repository.delete(paymentId) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PaylogApp
                SpendingViewModel(app.repository, app.settingsStore)
            }
        }
    }
}

private const val CLOCK_TICK_MILLIS = 60_000L

private data class Controls(
    val range: PeriodRange,
    val query: String,
    val now: ZonedDateTime,
    val selected: String?,
)

private fun buildState(payments: List<Payment>, settings: Settings, controls: Controls): SpendingUiState {
    val currencies = listOf(settings.defaultCurrency) + payments.map { it.currency }
        .filter { it != settings.defaultCurrency }.distinct().sorted()
    val selected = controls.selected?.takeIf { it in currencies } ?: settings.defaultCurrency
    val sorted = payments.sortedWith(compareByDescending<Payment> { it.paidAt }.thenByDescending { it.id })
    val window = controls.range.currentWindow(controls.now)
    val query = controls.query.trim()
    return SpendingUiState(
        isLoading = false,
        range = controls.range,
        currencies = currencies,
        summary = summarizeSpending(payments, controls.range, selected, controls.now),
        lastPayment = sorted.firstOrNull(),
        payments = sorted.filter { it.paidAt in window && it.matches(query) },
        query = controls.query,
        now = controls.now,
    )
}

private fun Payment.matches(query: String): Boolean =
    listOf(merchant, cardLabel.orEmpty(), note.orEmpty()).any { it.contains(query, ignoreCase = true) }
