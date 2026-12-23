package com.personal.paylog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.personal.paylog.PaylogApp
import com.personal.paylog.data.PaymentRepository
import com.personal.paylog.data.PaymentVoucher
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class VoucherViewModel(
    private val repository: PaymentRepository,
) : ViewModel() {
    private val voucher = MutableStateFlow<PaymentVoucher?>(null)
    val state: StateFlow<PaymentVoucher?> = voucher.asStateFlow()
    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = messageChannel.receiveAsFlow()
    private var watch: Job? = null

    fun open(paymentId: Long) {
        watch?.cancel()
        watch = viewModelScope.launch {
            var seen = false
            repository.observeVoucher(paymentId).collect { current ->
                if (current == null) {
                    voucher.value = null
                    if (!seen) messageChannel.send("Este pago ya no existe")
                    close()
                } else {
                    seen = true
                    voucher.value = current
                }
            }
        }
    }

    fun close() {
        watch?.cancel()
        watch = null
        voucher.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PaylogApp
                VoucherViewModel(app.repository)
            }
        }
    }
}
