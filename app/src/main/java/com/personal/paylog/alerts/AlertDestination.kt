package com.personal.paylog.alerts

import android.content.Intent
import android.net.Uri

sealed interface AlertDestination {
    data class Voucher(val paymentId: Long) : AlertDestination
    data object Pending : AlertDestination
    data object Months : AlertDestination
}

fun AlertDestination.toUri(): Uri = Uri.parse(
    when (this) {
        is AlertDestination.Voucher -> "paylog://voucher/$paymentId"
        AlertDestination.Pending -> "paylog://pending"
        AlertDestination.Months -> "paylog://months"
    },
)

fun Intent.alertDestination(): AlertDestination? {
    val uri = data ?: return null
    if (uri.scheme != "paylog" || uri.userInfo != null || uri.port != -1 ||
        uri.query != null || uri.fragment != null
    ) return null
    return when (uri.host) {
        "voucher" -> {
            val segments = uri.pathSegments
            val id = segments.singleOrNull()?.toLongOrNull()
            if (id != null && id > 0 && uri.encodedPath == "/$id") AlertDestination.Voucher(id) else null
        }
        "pending" -> if (uri.path.isNullOrEmpty()) AlertDestination.Pending else null
        "months" -> if (uri.path.isNullOrEmpty()) AlertDestination.Months else null
        else -> null
    }
}
