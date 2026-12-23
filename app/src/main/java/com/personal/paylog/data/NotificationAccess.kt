package com.personal.paylog.data

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.service.notification.NotificationListenerService

fun canPostNotifications(context: Context): Boolean =
    checkNotNull(context.getSystemService(NotificationManager::class.java)).areNotificationsEnabled()

fun appNotificationSettingsIntent(context: Context): Intent =
    Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)

fun hasNotificationAccess(context: Context): Boolean =
    checkNotNull(context.getSystemService(NotificationManager::class.java))
        .isNotificationListenerAccessGranted(listenerComponent(context))

fun notificationAccessIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
            AndroidSettings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            listenerComponent(context).flattenToString(),
        )
    } else {
        Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

fun appDetailsIntent(context: Context): Intent = Intent(
    AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
    Uri.fromParts("package", context.packageName, null),
)

fun rebindListener(context: Context) {
    if (hasNotificationAccess(context)) {
        NotificationListenerService.requestRebind(listenerComponent(context))
    }
}

private fun listenerComponent(context: Context): ComponentName =
    ComponentName(context, PaymentNotificationListener::class.java)
