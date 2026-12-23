package com.personal.paylog.domain

data class NotificationContent(
    val title: String?,
    val text: String?,
    val bigText: String?,
    val subText: String?,
)

data class ParsedPayment(
    val amount: MoneyAmount,
    val merchant: String,
    val cardLabel: String?,
)

// Refunds and rejections wait for real samples before they can be parsed safely.
private val REVIEW_ONLY_TERMS = listOf(
    "rechaz", "declin", "deneg", "denied", "reembols", "refund", "devoluci",
    "revers", "cancel", "fallid", "failed", "no se pudo", "couldn't", "couldn\u2019t",
)

private val cardTail = Regex(
    "(?<![0-9])(?:[\u2022\u00B7\u2219*.][ ]*){2,}([0-9]{4})(?![0-9])",
)

private val cardWord = Regex("(?<![\\p{L}\\p{M}\\p{N}_])([\\p{L}]+)[ ]*$")

fun parseWalletNotification(
    content: NotificationContent,
    defaultCurrency: String,
): ParsedPayment? {
    val merchant = content.title?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val body = content.text?.takeIf { it.isNotBlank() }
        ?: content.bigText?.takeIf { it.isNotBlank() }
        ?: return null
    if (findAmount(merchant, defaultCurrency) != null) return null
    if (content.fields().any(::requiresReview)) return null
    val amount = findAmount(body, defaultCurrency) ?: return null
    // With a second, different amount anywhere in the message, picking the paid one would be a guess.
    val mentioned = listOfNotNull(content.text, content.bigText).flatMap { findAmounts(it, defaultCurrency) }
    if (mentioned.any { it != amount }) return null
    val tail = cardTail.find(body) ?: return null
    val word = cardWord.find(body.substring(0, tail.range.first))?.groupValues?.get(1)
    val label = (word?.let { it + " " } ?: "") + "\u2022\u2022" + tail.groupValues[1]
    return ParsedPayment(amount, merchant, label)
}

/** True when any field shows money, even an amount too doubtful to parse, so it can still reach review. */
fun NotificationContent.mentionsMoney(): Boolean = fields().any { mentionsMoney(it) }

private fun NotificationContent.fields(): List<String> = listOfNotNull(title, text, bigText, subText)

private fun requiresReview(text: String): Boolean =
    REVIEW_ONLY_TERMS.any { text.contains(it, ignoreCase = true) }
