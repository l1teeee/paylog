package com.personal.paylog.alerts

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.personal.paylog.MainActivity
import com.personal.paylog.R
import com.personal.paylog.data.CaptureResult
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.formatAmount
import com.personal.paylog.domain.mentionsMoney

private const val PAYMENTS_CHANNEL = "payments"
private const val REVIEW_CHANNEL = "review"
private const val RECURRING_CHANNEL = "recurring"

class PaymentNotifier(private val context: Context) {
    private val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))

    init {
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(PAYMENTS_CHANNEL, "Pagos guardados", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(REVIEW_CHANNEL, "Pagos por revisar", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(RECURRING_CHANNEL, "Pagos recurrentes", NotificationManager.IMPORTANCE_LOW),
            ),
        )
    }

    fun notifyCapture(result: CaptureResult) {
        when (result) {
            is CaptureResult.Registered -> notifyRegistered(result.payment)
            is CaptureResult.NeedsReview -> notifyReview(result)
            CaptureResult.AlreadyKnown -> Unit
        }
    }

    fun notifyRecurring(payments: List<Payment>) {
        if (payments.isEmpty()) return
        if (payments.size == 1) {
            notifySingleCharge(payments.first())
        } else {
            notifySeveralCharges(payments)
        }
    }

    fun cancelAll() = manager.cancelAll()

    private fun notifyRegistered(payment: Payment) {
        val notification = builder(PAYMENTS_CHANNEL, "Pago guardado", AlertDestination.Voucher(payment.id))
            .setContentTitle("Pago guardado: ${amount(payment)}")
            .setContentText(joinDetails(payment.merchant, payment.cardLabel))
            .setWhen(payment.paidAt.toEpochMilli())
            .setShowWhen(true)
            .build()
        post("payment", payment.id, notification)
    }

    private fun notifyReview(review: CaptureResult.NeedsReview) {
        if (!review.isPossibleDuplicate && !review.content.mentionsMoney()) return
        val notification = builder(REVIEW_CHANNEL, "Pago por revisar", AlertDestination.Pending)
            .setContentTitle(if (review.isPossibleDuplicate) "¿Pago repetido?" else "Revisa este pago")
            .setContentText(joinDetails(review.content.title, review.content.text))
        review.content.bigText?.takeIf { it.isNotBlank() }?.let {
            notification.setStyle(Notification.BigTextStyle().bigText(it))
        }
        post("review", review.pendingId, notification.build())
    }

    private fun notifySingleCharge(payment: Payment) {
        val notification = builder(
            RECURRING_CHANNEL,
            "Pago recurrente registrado",
            AlertDestination.Voucher(payment.id),
        )
            .setContentTitle("Se registró ${payment.merchant}")
            .setContentText(joinDetails(amount(payment), payment.cardLabel))
            .build()
        post("recurring", payment.id, notification)
    }

    private fun notifySeveralCharges(payments: List<Payment>) {
        val notification = builder(RECURRING_CHANNEL, "Pago recurrente registrado", AlertDestination.Months)
            .setContentTitle("Se registraron ${payments.size} pagos recurrentes")
            .setContentText(payments.map { it.merchant }.distinct().joinToString(", "))
            .build()
        post("recurring", payments.first().id, notification)
    }

    private fun joinDetails(vararg details: String?): String =
        details.filterNotNull().filter { it.isNotBlank() }.joinToString(" · ")

    private fun amount(payment: Payment): String =
        formatAmount(payment.amountMinor, payment.currency, context.resources.configuration.locales[0])

    private fun builder(channel: String, publicTitle: String, destination: AlertDestination): Notification.Builder {
        val intent = Intent(context, MainActivity::class.java)
            .setData(destination.toUri())
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val publicVersion = Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(publicTitle)
            .build()
        return Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setAutoCancel(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .setContentIntent(pendingIntent)
    }

    private fun post(tag: String, id: Long, notification: Notification) {
        if (manager.areNotificationsEnabled()) manager.notify(tag, id.toInt(), notification)
    }
}
