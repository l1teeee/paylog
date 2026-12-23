package com.personal.paylog.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

data class TimeWindow(val start: Instant, val endExclusive: Instant) {
    operator fun contains(instant: Instant): Boolean =
        instant >= start && instant < endExclusive
}

enum class PeriodRange { TODAY, LAST_7_DAYS, LAST_30_DAYS, LAST_3_MONTHS, LAST_YEAR }

fun PeriodRange.firstDay(today: LocalDate): LocalDate = when (this) {
    PeriodRange.TODAY -> today
    PeriodRange.LAST_7_DAYS -> today.minusDays(6)
    PeriodRange.LAST_30_DAYS -> today.minusDays(29)
    PeriodRange.LAST_3_MONTHS -> today.minusMonths(3).plusDays(1)
    PeriodRange.LAST_YEAR -> today.minusYears(1).plusDays(1)
}

fun PeriodRange.dayCount(today: LocalDate): Long =
    ChronoUnit.DAYS.between(firstDay(today), today) + 1

fun PeriodRange.currentWindow(now: ZonedDateTime): TimeWindow {
    val today = now.toLocalDate()
    return TimeWindow(
        start = firstDay(today).atStartOfDay(now.zone).toInstant(),
        endExclusive = today.plusDays(1).atStartOfDay(now.zone).toInstant(),
    )
}

fun PeriodRange.previousWindow(now: ZonedDateTime): TimeWindow {
    val today = now.toLocalDate()
    val days = dayCount(today)
    // Stop at the same local time to compare the same partial day in the earlier period.
    return TimeWindow(
        start = firstDay(today).minusDays(days).atStartOfDay(now.zone).toInstant(),
        endExclusive = now.minusDays(days).toInstant(),
    )
}
