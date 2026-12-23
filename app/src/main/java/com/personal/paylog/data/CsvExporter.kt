package com.personal.paylog.data

import android.content.ContentResolver
import android.net.Uri
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.PaymentSource
import com.personal.paylog.domain.formatAmountInput
import java.io.IOException
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CsvExporter(private val contentResolver: ContentResolver) {
    suspend fun export(payments: List<Payment>, destination: Uri) = withContext(Dispatchers.IO) {
        val stream = contentResolver.openOutputStream(destination, "wt")
            ?: throw IOException("Unable to open destination")
        stream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write("\uFEFFfecha,comercio,monto,moneda,tarjeta,nota,origen\r\n")
            val zone = ZoneId.systemDefault()
            payments.forEach { writer.write(csvRow(it, zone) + "\r\n") }
        }
    }
}

private fun csvRow(payment: Payment, zone: ZoneId): String = listOf(
    payment.paidAt.atZone(zone).truncatedTo(ChronoUnit.SECONDS).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
    neutralizeFormula(payment.merchant),
    formatAmountInput(payment.amountMinor, payment.currency),
    payment.currency,
    neutralizeFormula(payment.cardLabel.orEmpty()),
    neutralizeFormula(payment.note.orEmpty()),
    when (payment.source) {
        PaymentSource.WALLET -> "Wallet"
        PaymentSource.MANUAL -> "Manual"
        PaymentSource.RECURRING -> "Recurrente"
    },
).joinToString(",", transform = ::quoteField)

// Spreadsheet applications can execute externally supplied text as formulas.
private fun neutralizeFormula(value: String): String =
    if (value.firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$value" else value

private fun quoteField(value: String): String =
    if (value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }
