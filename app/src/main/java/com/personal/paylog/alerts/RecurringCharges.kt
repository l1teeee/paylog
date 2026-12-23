package com.personal.paylog.alerts

import com.personal.paylog.data.PaymentRepository
import com.personal.paylog.data.SettingsStore
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first

class RecurringCharges(
    private val repository: PaymentRepository,
    private val settingsStore: SettingsStore,
    private val notifier: PaymentNotifier,
) {
    suspend fun registerDue(now: ZonedDateTime) {
        val payments = repository.registerDuePayments(now)
        if (settingsStore.settings.first().alertsEnabled) notifier.notifyRecurring(payments)
    }
}
