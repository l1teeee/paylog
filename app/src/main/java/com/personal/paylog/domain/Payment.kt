package com.personal.paylog.domain

import java.time.Instant

enum class PaymentSource { WALLET, MANUAL, RECURRING }

data class Payment(
    val id: Long,
    val amountMinor: Long,
    val currency: String,
    val merchant: String,
    val cardLabel: String?,
    val note: String?,
    val paidAt: Instant,
    val source: PaymentSource,
)

/** The user-editable part of a payment, before it has an id or a source. */
data class PaymentDraft(
    val amountMinor: Long,
    val currency: String,
    val merchant: String,
    val cardLabel: String?,
    val note: String?,
    val paidAt: Instant,
)
