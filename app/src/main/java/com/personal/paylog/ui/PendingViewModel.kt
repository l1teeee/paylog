package com.personal.paylog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.personal.paylog.PaylogApp
import com.personal.paylog.data.PaymentRepository
import com.personal.paylog.data.PendingNotification
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PendingViewModel(private val repository: PaymentRepository) : ViewModel() {
    /** Null until the first query returns, so the screen never claims there is nothing pending while loading. */
    val pending: StateFlow<List<PendingNotification>?> = repository.pendingNotifications.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null,
    )

    fun ignore(pendingId: Long) {
        viewModelScope.launch { repository.ignorePending(pendingId) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PaylogApp
                PendingViewModel(app.repository)
            }
        }
    }
}
