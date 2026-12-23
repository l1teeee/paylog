package com.personal.paylog.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.PaymentSource
import java.time.Instant

@Entity(tableName = "payments", indices = [Index(value = ["paid_at"])])
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
    val currency: String,
    val merchant: String,
    @ColumnInfo(name = "card_label") val cardLabel: String?,
    val note: String?,
    @ColumnInfo(name = "paid_at") val paidAt: Long,
    val source: String,
    @ColumnInfo(name = "source_package") val sourcePackage: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

fun PaymentEntity.toPayment(): Payment = Payment(
    id = id,
    amountMinor = amountMinor,
    currency = currency,
    merchant = merchant,
    cardLabel = cardLabel,
    note = note,
    paidAt = Instant.ofEpochMilli(paidAt),
    source = PaymentSource.valueOf(source),
)
