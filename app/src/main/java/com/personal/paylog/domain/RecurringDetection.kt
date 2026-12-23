package com.personal.paylog.domain

import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

private const val WEEKLY_MIN_GAP_DAYS = 6L
private const val WEEKLY_MAX_GAP_DAYS = 8L
private const val MONTHLY_MIN_GAP_DAYS = 26L
private const val MONTHLY_MAX_GAP_DAYS = 35L
private const val YEARLY_MIN_GAP_DAYS = 358L
private const val YEARLY_MAX_GAP_DAYS = 372L
private const val WEEKLY_FIXED_MIN_DATES = 4
private const val MONTHLY_FIXED_MIN_DATES = 2
private const val YEARLY_FIXED_MIN_DATES = 2
private const val WEEKLY_VARIABLE_MIN_DATES = 5
private const val MONTHLY_VARIABLE_MIN_DATES = 3
private const val YEARLY_VARIABLE_MIN_DATES = 3
private const val WEEKLY_GRACE_DAYS = 3L
private const val MONTHLY_GRACE_DAYS = 10L
private const val YEARLY_GRACE_DAYS = 30L
private const val VARIABLE_AMOUNT_TOLERANCE_PERCENT = 25L

private data class DatedPayment(val payment: Payment, val date: LocalDate)

private data class DetectionRule(
    val cadence: Cadence,
    val gapDays: LongRange,
    val fixedMinDates: Int,
    val variableMinDates: Int,
    val graceDays: Long,
)

private val DETECTION_RULES = listOf(
    DetectionRule(
        Cadence.WEEKLY,
        WEEKLY_MIN_GAP_DAYS..WEEKLY_MAX_GAP_DAYS,
        WEEKLY_FIXED_MIN_DATES,
        WEEKLY_VARIABLE_MIN_DATES,
        WEEKLY_GRACE_DAYS,
    ),
    DetectionRule(
        Cadence.MONTHLY,
        MONTHLY_MIN_GAP_DAYS..MONTHLY_MAX_GAP_DAYS,
        MONTHLY_FIXED_MIN_DATES,
        MONTHLY_VARIABLE_MIN_DATES,
        MONTHLY_GRACE_DAYS,
    ),
    DetectionRule(
        Cadence.YEARLY,
        YEARLY_MIN_GAP_DAYS..YEARLY_MAX_GAP_DAYS,
        YEARLY_FIXED_MIN_DATES,
        YEARLY_VARIABLE_MIN_DATES,
        YEARLY_GRACE_DAYS,
    ),
)

fun detectRecurring(payments: List<Payment>, now: ZonedDateTime): List<DetectedRecurring> {
    val groups = payments.filter { it.source != PaymentSource.RECURRING }
        .map { DatedPayment(it, it.paidAt.atZone(now.zone).toLocalDate()) }
        .groupBy { it.payment.currency to merchantKey(it.payment.merchant) }
    val candidates = groups.values.flatMap { group ->
        val fixed = group.groupBy { it.payment.amountMinor }.values
            .mapNotNull { detectGroup(it, isAmountVariable = false) }
        fixed.ifEmpty { listOfNotNull(detectGroup(group, isAmountVariable = true)) }
    }
    return candidates.filter { candidate ->
        val rule = DETECTION_RULES.first { it.cadence == candidate.cadence }
        !candidate.nextExpected.plusDays(rule.graceDays).isBefore(now.toLocalDate())
    }.sortedWith(compareBy<DetectedRecurring> { it.nextExpected }.thenBy { it.merchant })
}

private fun detectGroup(group: List<DatedPayment>, isAmountVariable: Boolean): DetectedRecurring? {
    val dates = group.map { it.date }.distinct().sorted()
    for (rule in DETECTION_RULES) {
        val runStart = runStart(dates, rule.gapDays)
        val minimumDates = if (isAmountVariable) rule.variableMinDates else rule.fixedMinDates
        if (dates.size - runStart < minimumDates) continue
        val run = group.filter { it.date >= dates[runStart] }
        if (isAmountVariable && !amountsWithinTolerance(run)) continue
        val newest = run.maxWith(compareBy<DatedPayment> { it.payment.paidAt }.thenBy { it.payment.id })
        return DetectedRecurring(
            merchant = merchantLabel(newest.payment.merchant),
            currency = newest.payment.currency,
            amountMinor = newest.payment.amountMinor,
            isAmountVariable = isAmountVariable,
            cardLabel = newest.payment.cardLabel,
            cadence = rule.cadence,
            nextExpected = rule.cadence.nextAfter(newest.date, newest.date),
        )
    }
    return null
}

private fun runStart(dates: List<LocalDate>, gapDays: LongRange): Int {
    var index = dates.lastIndex
    while (index > 0 && ChronoUnit.DAYS.between(dates[index - 1], dates[index]) in gapDays) {
        index--
    }
    return index
}

private fun amountsWithinTolerance(run: List<DatedPayment>): Boolean {
    val amounts = run.map { it.payment.amountMinor }.sorted()
    val middle = amounts.size / 2
    val upperMiddle = BigDecimal.valueOf(amounts[middle])
    val median = if (amounts.size % 2 == 0) {
        upperMiddle.add(BigDecimal.valueOf(amounts[middle - 1])).divide(BigDecimal.valueOf(2))
    } else {
        upperMiddle
    }
    val tolerance = median.abs().multiply(BigDecimal.valueOf(VARIABLE_AMOUNT_TOLERANCE_PERCENT))
        .divide(BigDecimal.valueOf(100))
    return amounts.all { BigDecimal.valueOf(it).subtract(median).abs() <= tolerance }
}
