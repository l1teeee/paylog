package com.personal.paylog.domain

import java.time.YearMonth
import java.time.ZonedDateTime
import java.util.Locale

data class MonthTotal(val month: YearMonth, val totalMinor: Long, val count: Int)

data class GroupTotal(val label: String?, val totalMinor: Long, val count: Int)

data class MonthDetail(
    val month: YearMonth,
    val totalMinor: Long,
    val count: Int,
    val previousTotalMinor: Long,
    val changePercent: Double?,
    val byCard: List<GroupTotal>,
    val byMerchant: List<GroupTotal>,
)

private val GROUP_TOTAL_ORDER = compareByDescending<GroupTotal> { it.totalMinor }.thenBy { it.label }

fun monthlyTotals(payments: List<Payment>, currency: String, now: ZonedDateTime): List<MonthTotal> {
    val currentMonth = YearMonth.from(now)
    val groups = payments.filter { it.currency == currency }
        .groupBy { YearMonth.from(it.paidAt.atZone(now.zone)) }
        .filterKeys { it <= currentMonth }
    val oldestMonth = groups.keys.minOrNull() ?: currentMonth
    val totals = mutableListOf<MonthTotal>()
    var month = currentMonth
    while (true) {
        val matching = groups[month].orEmpty()
        totals.add(MonthTotal(month, sumAmounts(matching), matching.size))
        if (month == oldestMonth) break
        month = month.minusMonths(1)
    }
    return totals
}

fun summarizeMonth(
    payments: List<Payment>,
    month: YearMonth,
    currency: String,
    now: ZonedDateTime,
): MonthDetail {
    val start = month.atDay(1).atStartOfDay(now.zone).toInstant()
    val end = month.plusMonths(1).atDay(1).atStartOfDay(now.zone).toInstant()
    val previousStart = month.minusMonths(1).atDay(1).atStartOfDay(now.zone).toInstant()
    // Compare the current partial month with the same day and local time in the previous month.
    val previousEnd = if (month == YearMonth.from(now)) now.minusMonths(1).toInstant() else start
    val matching = payments.filter { it.currency == currency }
    val current = matching.filter { it.paidAt >= start && it.paidAt < end }
    val previous = matching.filter { it.paidAt >= previousStart && it.paidAt < previousEnd }
    val total = sumAmounts(current)
    val previousTotal = sumAmounts(previous)
    return MonthDetail(
        month = month,
        totalMinor = total,
        count = current.size,
        previousTotalMinor = previousTotal,
        changePercent = percentageChange(total, previousTotal),
        byCard = cardTotals(current),
        byMerchant = merchantTotals(current),
    )
}

internal fun merchantLabel(merchant: String): String = buildString {
    for (character in merchant.trim()) {
        if (!character.isWhitespace()) {
            append(character)
        } else if (isNotEmpty() && last() != ' ') {
            append(' ')
        }
    }
}

internal fun merchantKey(merchant: String): String = merchantLabel(merchant).lowercase(Locale.ROOT)

private fun cardTotals(payments: List<Payment>): List<GroupTotal> =
    payments.groupBy { it.cardLabel?.trim()?.takeIf(String::isNotEmpty) }
        .map { (label, group) -> GroupTotal(label, sumAmounts(group), group.size) }
        .sortedWith(GROUP_TOTAL_ORDER)

private fun merchantTotals(payments: List<Payment>): List<GroupTotal> =
    payments.groupBy { merchantKey(it.merchant) }
        .values.map { group ->
            val newest = group.maxWith(compareBy<Payment> { it.paidAt }.thenBy { it.id })
            GroupTotal(merchantLabel(newest.merchant), sumAmounts(group), group.size)
        }
        .sortedWith(GROUP_TOTAL_ORDER)
