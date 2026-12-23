package com.personal.paylog.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

data class MoneyAmount(val amountMinor: Long, val currency: String)

private val supportedCurrencies = setOf(
    "USD", "EUR", "GBP", "JPY", "BRL", "MXN", "COP", "CLP", "ARS", "PEN",
    "UYU", "DOP", "CRC", "GTQ", "HNL", "NIO", "PAB", "BOB", "PYG", "CAD",
    "AUD", "NZD", "CHF",
)

private val dollarCurrencies = setOf(
    "USD", "MXN", "COP", "CLP", "ARS", "UYU", "DOP", "CAD", "AUD", "NZD",
)

private val symbolCurrencies = mapOf(
    "US$" to "USD", "MX$" to "MXN", "R$" to "BRL", "CA$" to "CAD",
    "A$" to "AUD", "NZ$" to "NZD", "RD$" to "DOP", "COL$" to "COP",
    "AR$" to "ARS", "CLP$" to "CLP", "\$U" to "UYU",
    "S/." to "PEN", "S/" to "PEN", "\u20AC" to "EUR",
    "\u00A3" to "GBP", "\u00A5" to "JPY", "\u20A1" to "CRC",
)

private const val NO_LETTER_BEFORE = "(?<![\\p{L}\\p{M}_])"
private const val NO_LETTER_AFTER = "(?![\\p{L}\\p{M}_])"
private const val SYMBOL = "[$\u00A5\u00A3\u20AC\u20A1]"

private val currencyCode = NO_LETTER_BEFORE + "(?:" + supportedCurrencies.joinToString("|") + ")" + NO_LETTER_AFTER

// Capitals glued to a symbol name another currency (HK$, C$, CN¥, E£, French "$CA"), never the bare symbol.
private val foreignSymbol = NO_LETTER_BEFORE + "\\p{Lu}{1,3}" + SYMBOL + "|" +
    SYMBOL + "(?!" + currencyCode + ")\\p{Lu}{1,3}" + NO_LETTER_AFTER

private val currencyMarker = Regex(
    listOf(
        symbolCurrencies.keys.sortedByDescending { it.length }.joinToString("|") { symbolPattern(it) },
        currencyCode,
        foreignSymbol,
        "\\$",
    ).joinToString("|"),
)

private val numberCandidate = Regex("[+-]?[0-9][0-9.,'\u2019\u00A0\u202F]*")
private val groupingSeparator = Regex("[.,'\u2019\u00A0\u202F]")

// Larger values can only be typos or misreads, and adding them up could overflow a Long.
private const val MAX_AMOUNT_MINOR = 999_999_999_999_999L

private val signCharacters = setOf('-', '+', '\u2212', '\u2013', '\uFE63', '\uFF0B', '\uFF0D')

private data class AmountCandidate(
    val number: String,
    val start: Int,
    val endExclusive: Int,
)

fun findAmount(text: String, defaultCurrency: String): MoneyAmount? =
    amountSequence(text, defaultCurrency).firstOrNull()

fun findAmounts(text: String, defaultCurrency: String): List<MoneyAmount> =
    amountSequence(text, defaultCurrency).toList()

/** True when a currency marker sits next to a digit, even if the amount is too doubtful to read. */
fun mentionsMoney(text: String): Boolean = currencyMarker.findAll(text).any { marker ->
    digitBeside(text, marker.range.first - 1, -1, ::isSpaceOrSign) ||
        digitBeside(text, marker.range.last + 1, 1, ::isSpaceOrSign)
}

fun parseAmountInput(input: String, currency: String): Long? =
    parseNumber(input.trim(), currency)

fun formatAmount(amountMinor: Long, currency: String, locale: Locale): String {
    val unit = Currency.getInstance(currency)
    val digits = unit.defaultFractionDigits.coerceAtLeast(0)
    val formatter = NumberFormat.getCurrencyInstance(locale).apply {
        this.currency = unit
        minimumFractionDigits = digits
        maximumFractionDigits = digits
    }
    return formatter.format(BigDecimal.valueOf(amountMinor, digits))
}

fun formatWholeNumber(amountMinor: Long, currency: String, locale: Locale): String {
    val formatter = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 0
        roundingMode = RoundingMode.HALF_UP
        isGroupingUsed = true
    }
    return formatter.format(majorUnits(amountMinor, currency))
}

fun formatCompact(amountMinor: Long, currency: String, locale: Locale): String {
    val major = majorUnits(amountMinor, currency)
    val thousand = BigDecimal.valueOf(1000)
    val million = BigDecimal.valueOf(1000000)
    val formatter = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 1
        roundingMode = RoundingMode.HALF_UP
        isGroupingUsed = false
    }
    val roundedMajor = major.setScale(1, RoundingMode.HALF_UP)
    if (roundedMajor.abs() < thousand) return formatter.format(roundedMajor)
    val thousands = major.divide(thousand, 1, RoundingMode.HALF_UP)
    val useMillions = major.abs() >= million || thousands.abs() >= thousand
    val value = if (useMillions) major.divide(million, 1, RoundingMode.HALF_UP) else thousands
    return formatter.format(value) + if (useMillions) "M" else "k"
}

fun formatAmountInput(amountMinor: Long, currency: String): String =
    majorUnits(amountMinor, currency).toPlainString()

fun isSupportedCurrency(code: String): Boolean = code in supportedCurrencies

private fun majorUnits(amountMinor: Long, currency: String): BigDecimal =
    BigDecimal.valueOf(amountMinor, fractionDigits(currency))

private fun fractionDigits(currency: String): Int =
    Currency.getInstance(currency).defaultFractionDigits.coerceAtLeast(0)

private fun parseNumber(number: String, currency: String): Long? {
    val normalized = normalizeNumber(number) ?: return null
    return try {
        val digits = fractionDigits(currency)
        BigDecimal(normalized).setScale(digits, RoundingMode.UNNECESSARY)
            .movePointRight(digits).longValueExact().takeIf { it in 1..MAX_AMOUNT_MINOR }
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: ArithmeticException) {
        null
    }
}

private fun normalizeNumber(number: String): String? {
    if (number.isEmpty() || number.any { !isNumberCharacter(it) }) return null
    val decimal = decimalSeparator(number) ?: return null
    val decimalIndex = if (decimal == '\u0000') -1 else number.indexOf(decimal)
    val integer = if (decimalIndex < 0) number else number.substring(0, decimalIndex)
    val fraction = if (decimalIndex < 0) "" else number.substring(decimalIndex + 1)
    if (decimalIndex >= 0 && (fraction.isEmpty() || fraction.any { it !in '0'..'9' })) {
        return null
    }
    val groups = integer.split(groupingSeparator)
    if (groups.any { it.isEmpty() || it.any { digit -> digit !in '0'..'9' } }) return null
    if (groups.size > 1 && (groups.first().length !in 1..3 || groups.drop(1).any { it.length != 3 })) {
        return null
    }
    val digits = groups.joinToString("")
    return if (decimalIndex < 0) digits else digits + "." + fraction
}

private fun decimalSeparator(number: String): Char? {
    val dots = number.count { it == '.' }
    val commas = number.count { it == ',' }
    if (dots > 0 && commas > 0) {
        val decimal = if (number.lastIndexOf('.') > number.lastIndexOf(',')) '.' else ','
        return decimal.takeIf { number.count { character -> character == decimal } == 1 }
    }
    if (dots + commas != 1) return '\u0000'
    val separator = if (dots == 1) '.' else ','
    val integer = number.substringBefore(separator)
    val fraction = number.substringAfter(separator)
    if (fraction.any { it !in '0'..'9' }) return null
    return when {
        fraction.length in 1..2 -> separator
        fraction.length == 3 && integer.length in 1..3 &&
            integer.all { it in '0'..'9' } && integer != "0" -> '\u0000'
        else -> null
    }
}

private fun isNumberCharacter(character: Char): Boolean =
    character in '0'..'9' || character == '.' || character == ',' ||
        character == '\'' || character == '\u2019' ||
        character == '\u00A0' || character == '\u202F'

private fun isMarkerSpace(character: Char): Boolean =
    character == ' ' || character == '\u00A0' || character == '\u202F'

// Without these guards "$U" (UYU) would match inside the French "$US", and "£" inside "£LB".
private fun symbolPattern(symbol: String): String =
    (if (symbol.first().isLetter()) NO_LETTER_BEFORE else "") + Regex.escape(symbol) +
        if (symbol.last().isLetter()) NO_LETTER_AFTER else "(?!\\p{Lu}{1,3}$NO_LETTER_AFTER)"

private fun amountSequence(text: String, defaultCurrency: String): Sequence<MoneyAmount> {
    val candidates = amountCandidates(text)
    val markers = currencyMarker.findAll(text).toList()
    return candidates.asSequence().mapNotNull { amountAt(text, it, candidates, markers, defaultCurrency) }
}

private fun amountAt(
    text: String,
    candidate: AmountCandidate,
    candidates: List<AmountCandidate>,
    markers: List<MatchResult>,
    defaultCurrency: String,
): MoneyAmount? {
    if (touchesOtherNumber(text, candidate, markers)) return null
    val before = markersBefore(text, candidate.start, markers)
    val after = markersAfter(text, candidate.endExclusive, markers)
    val ownsBefore = ownsMarkerRun(text, candidate, candidates, before) ?: return null
    val ownsAfter = ownsMarkerRun(text, candidate, candidates, after) ?: return null
    val attachedBefore = if (ownsBefore) before else emptyList()
    val attachedAfter = if (ownsAfter) after else emptyList()
    if (attachedBefore.isEmpty() && attachedAfter.isEmpty()) return null
    val start = attachedBefore.lastOrNull()?.range?.first ?: candidate.start
    val end = attachedAfter.lastOrNull()?.range?.last?.plus(1) ?: candidate.endExclusive
    if (isSigned(text, start, end)) return null
    val currency = markedCurrency(attachedBefore + attachedAfter, defaultCurrency) ?: return null
    val amount = parseNumber(candidate.number, currency) ?: return null
    return MoneyAmount(amount, currency)
}

// A separator the number pattern does not know, as in "1 234,56" or "123⹁456", would cut off part of the
// amount, and ".50" would read as 50.
private fun touchesOtherNumber(text: String, candidate: AmountCandidate, markers: List<MatchResult>): Boolean {
    val markerBefore = markers.any { it.range.last + 1 == candidate.start }
    val markerAfter = markers.any { it.range.first == candidate.endExclusive }
    return (!markerBefore && joinsDigit(text, candidate.start - 1, -1)) ||
        (!markerAfter && joinsDigit(text, candidate.endExclusive, 1))
}

private fun joinsDigit(text: String, from: Int, step: Int): Boolean {
    val next = text.getOrNull(from) ?: return false
    return when {
        next.isWhitespace() -> digitBeside(text, from, step, Char::isWhitespace)
        next.isLetterOrDigit() -> false
        step < 0 && (next == '.' || next == ',') -> true
        else -> text.getOrNull(from + step)?.isDigit() == true
    }
}

private fun digitBeside(text: String, from: Int, step: Int, skip: (Char) -> Boolean): Boolean {
    var index = from
    while (text.getOrNull(index)?.let(skip) == true) index += step
    return text.getOrNull(index)?.isDigit() == true
}

private fun isSpaceOrSign(character: Char): Boolean = character.isWhitespace() || character in signCharacters

private fun amountCandidates(text: String): List<AmountCandidate> =
    numberCandidate.findAll(text).map { match ->
        val token = match.value.trimEnd { it == '\u00A0' || it == '\u202F' }
        val number = if (token.endsWith('.') || token.endsWith(',')) token.dropLast(1) else token
        AmountCandidate(number, match.range.first, match.range.first + number.length)
    }.toList()

private fun ownsMarkerRun(
    text: String,
    candidate: AmountCandidate,
    candidates: List<AmountCandidate>,
    markers: List<MatchResult>,
): Boolean? {
    if (markers.isEmpty()) return false
    val start = markers.minOf { it.range.first }
    val end = markers.maxOf { it.range.last + 1 }
    val left = candidates.lastOrNull {
        it.endExclusive <= start && text.substring(it.endExclusive, start).all(::isMarkerSpace)
    }
    val right = candidates.firstOrNull {
        it.start >= end && text.substring(end, it.start).all(::isMarkerSpace)
    }
    if (left == null || right == null) return true
    val touchesLeft = left.endExclusive == start
    val touchesRight = right.start == end
    if (touchesLeft == touchesRight) return null
    return candidate == if (touchesLeft) left else right
}

private fun markersBefore(text: String, start: Int, markers: List<MatchResult>): List<MatchResult> {
    val attached = mutableListOf<MatchResult>()
    var boundary = start
    for (marker in markers.asReversed()) {
        val end = marker.range.last + 1
        if (end > boundary) continue
        if (!text.substring(end, boundary).all(::isMarkerSpace)) break
        attached.add(marker)
        boundary = marker.range.first
    }
    return attached
}

private fun markersAfter(text: String, end: Int, markers: List<MatchResult>): List<MatchResult> {
    val attached = mutableListOf<MatchResult>()
    var boundary = end
    for (marker in markers) {
        if (marker.range.first < boundary) continue
        if (!text.substring(boundary, marker.range.first).all(::isMarkerSpace)) break
        attached.add(marker)
        boundary = marker.range.last + 1
    }
    return attached
}

// Every marker must name the same currency; a bare "$" only agrees with a dollar currency.
private fun markedCurrency(markers: List<MatchResult>, defaultCurrency: String): String? {
    val named = markers.map { it.value }.filter { it != "$" }
        .map { symbolCurrencies[it] ?: it }.distinct()
    if (named.size > 1 || named.any { it !in supportedCurrencies }) return null
    val currency = named.singleOrNull()
        ?: return defaultCurrency.takeIf { it in dollarCurrencies } ?: "USD"
    val hasBareDollar = markers.any { it.value == "$" }
    return currency.takeIf { !hasBareDollar || it in dollarCurrencies }
}

// A minus of any kind, before or glued after, or accounting parentheses mark a refund or credit, not a payment.
private fun isSigned(text: String, start: Int, end: Int): Boolean {
    val before = text.substring(0, start).trimEnd(::isMarkerSpace).lastOrNull()
    val after = text.substring(end).trimStart(::isMarkerSpace).firstOrNull()
    val glued = text.getOrNull(end)
    return (before != null && before in signCharacters) || (glued != null && glued in signCharacters) ||
        (before == '(' && after == ')')
}
