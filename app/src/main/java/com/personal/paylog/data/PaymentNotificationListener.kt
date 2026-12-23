package com.personal.paylog.data

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.personal.paylog.PaylogApp
import com.personal.paylog.domain.NotificationContent
import com.personal.paylog.domain.mentionsMoney
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PaymentNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        captureNotification(sbn)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        for (notification in activeNotifications.orEmpty()) {
            captureNotification(notification)
        }
    }

    private fun captureNotification(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        if (packageName != WALLET_PACKAGE && packageName != PLAY_SERVICES_PACKAGE) return

        val notification = sbn.notification
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = notification.extras
        val content = NotificationContent(
            title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
            subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString(),
        )
        if (content.title.isNullOrBlank() && content.text.isNullOrBlank() &&
            content.bigText.isNullOrBlank()
        ) return

        val incoming = IncomingNotification(
            packageName = packageName,
            notificationKey = sbn.key,
            postedAt = Instant.ofEpochMilli(sbn.postTime),
            content = content,
        )
        val app = application as PaylogApp
        app.applicationScope.launch {
            val settings = app.settingsStore.settings.first()
            if (incoming.packageName !in settings.sourcePackages) return@launch
            if (incoming.packageName != WALLET_PACKAGE && !incoming.content.mentionsMoney()) return@launch
            val result = app.repository.capture(incoming, settings.defaultCurrency)
            if (settings.alertsEnabled) app.paymentNotifier.notifyCapture(result)
        }
    }
}
