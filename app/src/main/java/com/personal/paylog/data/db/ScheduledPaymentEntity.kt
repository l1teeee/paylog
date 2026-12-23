package com.personal.paylog.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personal.paylog.domain.Cadence
import com.personal.paylog.domain.ScheduledPayment
import java.time.LocalDate

@Entity(tableName = "scheduled_payments", indices = [Index(value = ["next_due_day"])])
data class ScheduledPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
    val currency: String,
    val merchant: String,
    @ColumnInfo(name = "card_label") val cardLabel: String?,
    val note: String?,
    val cadence: String,
    @ColumnInfo(name = "anchor_day") val anchorDay: Long,
    @ColumnInfo(name = "next_due_day") val nextDueDay: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

fun ScheduledPaymentEntity.toScheduledPayment(): ScheduledPayment = ScheduledPayment(
    id = id,
    amountMinor = amountMinor,
    currency = currency,
    merchant = merchant,
    cardLabel = cardLabel,
    note = note,
    cadence = Cadence.valueOf(cadence),
    nextDue = LocalDate.ofEpochDay(nextDueDay),
)
