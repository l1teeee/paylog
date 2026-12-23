package com.personal.paylog.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.Instant
import java.time.ZonedDateTime

data class SeriesPoint(val start: Instant, val totalMinor: Long)

data class SpendingSummary(
    val currency: String,
    val totalMinor: Long,
    val count: Int,
    val previousTotalMinor: Long,
    val changePercent: Double?,
    val dailyAverageMinor: Long,
    val series: List<SeriesPoint>,
)

fun summarizeSpending(
    payments: List<Payment>,
    range: PeriodRange,
    currency: String,
    now: ZonedDateTime,
): SpendingSummary {
    val currentWindow = range.currentWindow(now)
    val previousWindow = range.previousWindow(now)
    val matching = payments.filter { it.currency == currency }
    val current = matching.filter { it.paidAt in currentWindow }
    val total = sumAmounts(current)
    val previous = sumAmounts(matching.filter { it.paidAt in previousWindow })
    return SpendingSummary(
        currency = currency,
        totalMinor = total,
        count = current.size,
        previousTotalMinor = previous,
        changePercent = percentageChange(total, previous),
        dailyAverageMinor = BigDecimal.valueOf(total).divide(
            BigDecimal.valueOf(range.dayCount(now.toLocalDate())),
            0,
            RoundingMode.HALF_UP,
        ).longValueExact(),
        series = spendingSeries(current, range, currentWindow, now),
    )
}

internal fun sumAmounts(payments: List<Payment>): Long =
    payments.fold(0L) { total, payment -> Math.addExact(total, payment.amountMinor) }

internal fun percentageChange(total: Long, previous: Long): Double? {
    if (previous == 0L) return null
    return BigDecimal.valueOf(total).subtract(BigDecimal.valueOf(previous))
        .multiply(BigDecimal.valueOf(100))
        .divide(BigDecimal.valueOf(previous), MathContext.DECIMAL128)
        .toDouble()
}

private fun spendingSeries(
    payments: List<Payment>,
    range: PeriodRange,
    window: TimeWindow,
    now: ZonedDateTime,
): List<SeriesPoint> {
    val windowStart = window.start.atZone(now.zone)
    val starts = mutableListOf<Instant>()
    var index = 0L
    while (true) {
        val start = bucketStart(windowStart, range, index).toInstant()
        if (start >= window.endExclusive || start > now.toInstant()) break
        starts.add(start)
        index++
    }
    val totals = LongArray(starts.size)
    for (payment in payments) {
        val found = starts.binarySearch(payment.paidAt)
        val bucket = if (found >= 0) found else -found - 2
        totals[bucket] = Math.addExact(totals[bucket], payment.amountMinor)
    }
    return starts.mapIndexed { bucket, start -> SeriesPoint(start, totals[bucket]) }
}

private fun bucketStart(
    start: ZonedDateTime,
    range: PeriodRange,
    index: Long,
): ZonedDateTime = when (range) {
    PeriodRange.TODAY -> start.plusHours(index)
    PeriodRange.LAST_7_DAYS, PeriodRange.LAST_30_DAYS -> start.plusDays(index)
    PeriodRange.LAST_3_MONTHS -> start.plusWeeks(index)
    PeriodRange.LAST_YEAR -> start.plusMonths(index)
}
