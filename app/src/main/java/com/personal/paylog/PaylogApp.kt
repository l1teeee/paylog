package com.personal.paylog

import android.app.Application
import com.personal.paylog.alerts.PaymentNotifier
import com.personal.paylog.alerts.RecurringCharges
import com.personal.paylog.alerts.scheduleRecurringCharges
import com.personal.paylog.data.PaymentRepository
import com.personal.paylog.data.SettingsStore
import com.personal.paylog.data.db.PaylogDatabase
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PaylogApp : Application() {
    val database: PaylogDatabase by lazy { PaylogDatabase.create(this) }
    val repository: PaymentRepository by lazy { PaymentRepository(database) }
    val settingsStore: SettingsStore by lazy { SettingsStore(this) }
    val paymentNotifier: PaymentNotifier by lazy { PaymentNotifier(this) }
    val recurringCharges: RecurringCharges by lazy { RecurringCharges(repository, settingsStore, paymentNotifier) }
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        scheduleRecurringCharges(this)
        applicationScope.launch {
            val settings = settingsStore.settings.first()
            repository.reprocessPending(settings.defaultCurrency)
            recurringCharges.registerDue(ZonedDateTime.now())
        }
    }
}
