package com.personal.paylog.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.personal.paylog.PaylogApp
import com.personal.paylog.data.CsvExporter
import com.personal.paylog.data.PaymentRepository
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

fun suggestedFileName(today: LocalDate): String = "paylog-$today.csv"

private const val EXPORT_FAILED = "No se pudo exportar el archivo"

class ExportViewModel(
    private val repository: PaymentRepository,
    private val exporter: CsvExporter,
) : ViewModel() {
    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    fun export(destination: Uri) {
        viewModelScope.launch {
            // Document providers report a refused or unsupported write with any of these exceptions.
            val message = try {
                val payments = repository.payments.first()
                exporter.export(payments, destination)
                val count = payments.size
                "Exportados $count ${if (count == 1) "pago" else "pagos"}"
            } catch (_: IOException) {
                EXPORT_FAILED
            } catch (_: SecurityException) {
                EXPORT_FAILED
            } catch (_: IllegalArgumentException) {
                EXPORT_FAILED
            } catch (_: UnsupportedOperationException) {
                EXPORT_FAILED
            }
            messageChannel.send(message)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PaylogApp
                ExportViewModel(app.repository, CsvExporter(app.contentResolver))
            }
        }
    }
}
