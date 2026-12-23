package com.personal.paylog.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class Cadence { WEEKLY, MONTHLY, YEARLY }

fun Cadence.nextAfter(anchor: LocalDate, after: LocalDate): LocalDate {
    var step = when (this) {
        Cadence.WEEKLY -> ChronoUnit.WEEKS.between(anchor, after)
        Cadence.MONTHLY -> ChronoUnit.MONTHS.between(anchor, after)
        Cadence.YEARLY -> ChronoUnit.YEARS.between(anchor, after)
    }.coerceAtLeast(1L)
    var next = dateAt(anchor, step)
    while (next <= after) {
        step++
        next = dateAt(anchor, step)
    }
    return next
}

private fun Cadence.dateAt(anchor: LocalDate, step: Long): LocalDate = when (this) {
    Cadence.WEEKLY -> anchor.plusWeeks(step)
    Cadence.MONTHLY -> anchor.plusMonths(step)
    Cadence.YEARLY -> anchor.plusYears(step)
}

data class ScheduledPayment(
    val id: Long,
    val amountMinor: Long,
    val currency: String,
    val merchant: String,
    val cardLabel: String?,
    val note: String?,
    val cadence: Cadence,
    val nextDue: LocalDate,
)

data class DetectedRecurring(
    val merchant: String,
    val currency: String,
    val amountMinor: Long,
    val isAmountVariable: Boolean,
    val cardLabel: String?,
    val cadence: Cadence,
    val nextExpected: LocalDate,
)
