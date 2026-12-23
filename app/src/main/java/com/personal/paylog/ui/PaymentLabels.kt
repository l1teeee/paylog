package com.personal.paylog.ui

import com.personal.paylog.domain.Cadence
import com.personal.paylog.domain.PaymentSource
import com.personal.paylog.domain.PeriodRange
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

fun PaymentSource.label(): String = when (this) {
    PaymentSource.WALLET -> "Wallet"
    PaymentSource.MANUAL -> "Manual"
    PaymentSource.RECURRING -> "Recurrente"
}

fun Cadence.label(): String = when (this) {
    Cadence.WEEKLY -> "Cada semana"
    Cadence.MONTHLY -> "Cada mes"
    Cadence.YEARLY -> "Cada año"
}

fun formatMonth(month: YearMonth, locale: Locale): String =
    month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)).replaceFirstChar { it.titlecase(locale) }

fun formatShortMonth(month: YearMonth, locale: Locale): String =
    month.format(DateTimeFormatter.ofPattern("LLL", locale)).removeSuffix(".")

fun formatDate(date: LocalDate, locale: Locale, today: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern(if (date.year == today.year) "d MMM" else "d MMM yyyy", locale))

fun PeriodRange.chipLabel(): String = when (this) {
    PeriodRange.TODAY -> "Hoy"
    PeriodRange.LAST_7_DAYS -> "7d"
    PeriodRange.LAST_30_DAYS -> "30d"
    PeriodRange.LAST_3_MONTHS -> "3m"
    PeriodRange.LAST_YEAR -> "1a"
}

fun PeriodRange.longLabel(): String = when (this) {
    PeriodRange.TODAY -> "Hoy"
    PeriodRange.LAST_7_DAYS -> "Últimos 7 días"
    PeriodRange.LAST_30_DAYS -> "Últimos 30 días"
    PeriodRange.LAST_3_MONTHS -> "Últimos 3 meses"
    PeriodRange.LAST_YEAR -> "Último año"
}

fun formatTime(instant: Instant, zone: ZoneId, locale: Locale): String =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(instant.atZone(zone))

fun formatDay(instant: Instant, zone: ZoneId, locale: Locale, today: LocalDate): String {
    val date = instant.atZone(zone).toLocalDate()
    return when (date) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> formatDate(date, locale, today)
    }
}

fun formatChange(percent: Double?, locale: Locale): String? {
    if (percent == null) return null
    val formatter = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
        isGroupingUsed = false
    }
    return (if (percent >= 0) "+" else "") + formatter.format(percent) + "%"
}

fun seriesPointLabel(start: Instant, range: PeriodRange, zone: ZoneId, locale: Locale): String {
    val pattern = when (range) {
        PeriodRange.TODAY -> return formatTime(start, zone, locale)
        PeriodRange.LAST_YEAR -> "MMM yyyy"
        else -> "d MMM"
    }
    return DateTimeFormatter.ofPattern(pattern, locale).format(start.atZone(zone))
}
