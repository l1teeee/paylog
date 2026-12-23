package com.personal.paylog.data

import androidx.room.withTransaction
import com.personal.paylog.data.db.PaymentEntity
import com.personal.paylog.data.db.PaylogDatabase
import com.personal.paylog.data.db.RawNotificationEntity
import com.personal.paylog.data.db.RawNotificationStatus
import com.personal.paylog.data.db.ScheduledPaymentEntity
import com.personal.paylog.data.db.toPayment
import com.personal.paylog.data.db.toScheduledPayment
import com.personal.paylog.domain.Cadence
import com.personal.paylog.domain.MoneyAmount
import com.personal.paylog.domain.NotificationContent
import com.personal.paylog.domain.ParsedPayment
import com.personal.paylog.domain.Payment
import com.personal.paylog.domain.PaymentDraft
import com.personal.paylog.domain.PaymentSource
import com.personal.paylog.domain.ScheduledPayment
import com.personal.paylog.domain.nextAfter
import com.personal.paylog.domain.parseWalletNotification
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class IncomingNotification(
    val packageName: String,
    val notificationKey: String,
    val postedAt: Instant,
    val content: NotificationContent,
)

data class PendingNotification(
    val id: Long,
    val packageName: String,
    val postedAt: Instant,
    val content: NotificationContent,
    val isPossibleDuplicate: Boolean,
)

sealed interface CaptureResult {
    data class Registered(val payment: Payment) : CaptureResult
    data class NeedsReview(
        val pendingId: Long,
        val content: NotificationContent,
        val isPossibleDuplicate: Boolean,
    ) : CaptureResult
    data object AlreadyKnown : CaptureResult
}

data class OriginalNotice(val packageName: String, val content: NotificationContent)
data class PaymentVoucher(val payment: Payment, val notice: OriginalNotice?)

// Apps re-post a notification under the same key with a new post time; this close it is the same payment.
private const val REPOST_WINDOW_MILLIS = 10_000L

// A match this close may be a second real purchase or one payment announced twice, so the user decides.
private const val DUPLICATE_WINDOW_MILLIS = 2 * 60 * 1000L

class PaymentRepository(private val database: PaylogDatabase) {
    private val paymentDao = database.paymentDao()
    private val rawNotificationDao = database.rawNotificationDao()
    private val scheduledPaymentDao = database.scheduledPaymentDao()

    val payments: Flow<List<Payment>> = paymentDao.observeAll().map { rows ->
        rows.map { it.toPayment() }
    }

    val scheduledPayments: Flow<List<ScheduledPayment>> = scheduledPaymentDao.observeAll().map { rows ->
        rows.map { it.toScheduledPayment() }
    }

    val pendingNotifications: Flow<List<PendingNotification>> =
        rawNotificationDao.observePending().map { rows ->
            rows.map { row ->
                PendingNotification(
                    id = row.id,
                    packageName = row.packageName,
                    postedAt = Instant.ofEpochMilli(row.postTime),
                    content = row.toContent(),
                    isPossibleDuplicate = row.status == RawNotificationStatus.POSSIBLE_DUPLICATE.name,
                )
            }
        }

    fun observeVoucher(paymentId: Long): Flow<PaymentVoucher?> = combine(
        paymentDao.observeById(paymentId),
        rawNotificationDao.observeByPaymentId(paymentId),
    ) { payment, raw ->
        payment?.let {
            val notice = raw?.takeUnless { row ->
                row.title.isNullOrBlank() && row.text.isNullOrBlank() && row.bigText.isNullOrBlank()
            }?.let { row -> OriginalNotice(row.packageName, row.toContent()) }
            PaymentVoucher(it.toPayment(), notice)
        }
    }

    suspend fun capture(notification: IncomingNotification, defaultCurrency: String): CaptureResult =
        database.withTransaction {
            val raw = RawNotificationEntity(
                packageName = notification.packageName,
                notificationKey = notification.notificationKey,
                postTime = notification.postedAt.toEpochMilli(),
                title = notification.content.title,
                text = notification.content.text,
                bigText = notification.content.bigText,
                subText = notification.content.subText,
                status = RawNotificationStatus.UNPARSED.name,
                parsedPaymentId = null,
            )
            val id = rawNotificationDao.insertIfNew(raw)
            if (id == -1L) return@withTransaction CaptureResult.AlreadyKnown
            classify(raw.copy(id = id), defaultCurrency)
        }

    suspend fun addManual(draft: PaymentDraft) {
        paymentDao.insert(draft.toEntity(PaymentSource.MANUAL, sourcePackage = null))
    }

    suspend fun addScheduled(draft: PaymentDraft, cadence: Cadence, now: ZonedDateTime) {
        database.withTransaction {
            val anchor = draft.paidAt.atZone(now.zone).toLocalDate()
            val today = now.toLocalDate()
            val nextDue = if (anchor > today) {
                anchor
            } else {
                paymentDao.insert(draft.toEntity(PaymentSource.RECURRING, sourcePackage = null))
                cadence.nextAfter(anchor, maxOf(anchor, today.minusYears(1)))
            }
            scheduledPaymentDao.insert(draft.toScheduledEntity(cadence, nextDue, now))
            registerDuePaymentsInTransaction(now)
        }
    }

    suspend fun stopScheduled(scheduledId: Long) {
        scheduledPaymentDao.deleteById(scheduledId)
    }

    suspend fun registerDuePayments(now: ZonedDateTime): List<Payment> =
        database.withTransaction {
            registerDuePaymentsInTransaction(now)
        }

    suspend fun update(paymentId: Long, draft: PaymentDraft): Boolean =
        paymentDao.updateEditable(
            id = paymentId,
            amountMinor = draft.amountMinor,
            currency = draft.currency,
            merchant = draft.merchant,
            cardLabel = draft.cardLabel,
            note = draft.note,
            paidAt = draft.paidAt.toEpochMilli(),
        ) > 0

    suspend fun delete(paymentId: Long) {
        paymentDao.deleteById(paymentId)
    }

    suspend fun convertPending(pendingId: Long, draft: PaymentDraft): Boolean {
        return try {
            database.withTransaction {
                val raw = rawNotificationDao.getPendingById(pendingId)
                    ?: return@withTransaction false
                val paymentId = paymentDao.insert(
                    draft.toEntity(PaymentSource.WALLET, raw.packageName),
                )
                if (rawNotificationDao.markConverted(pendingId, paymentId) == 0) {
                    // Throw out of the transaction so the inserted payment is rolled back.
                    throw PendingAlreadyHandledException()
                }
                true
            }
        } catch (_: PendingAlreadyHandledException) {
            false
        }
    }

    suspend fun ignorePending(pendingId: Long) {
        rawNotificationDao.markIgnored(pendingId)
    }

    suspend fun reprocessPending(defaultCurrency: String) {
        database.withTransaction {
            // Oldest first, so a later re-post finds the row parsed before it in this same pass.
            for (raw in rawNotificationDao.getUnparsed()) {
                classify(raw, defaultCurrency)
            }
        }
    }

    suspend fun deleteAll() {
        database.withTransaction {
            // Keep ledger keys so notifications still in the status bar cannot restore deleted payments on reconnect.
            rawNotificationDao.eraseContent()
            scheduledPaymentDao.deleteAll()
            paymentDao.deleteAll()
        }
    }

    private suspend fun registerDuePaymentsInTransaction(now: ZonedDateTime): List<Payment> {
        val created = mutableListOf<Payment>()
        val today = now.toLocalDate()
        for (schedule in scheduledPaymentDao.getDue(today.toEpochDay())) {
            val cadence = Cadence.valueOf(schedule.cadence)
            val anchor = LocalDate.ofEpochDay(schedule.anchorDay)
            var due = LocalDate.ofEpochDay(schedule.nextDueDay)
            while (due <= today) {
                val next = cadence.nextAfter(anchor, due)
                val payment = schedule.paymentOn(due, now)
                val id = paymentDao.insert(payment)
                created.add(payment.copy(id = id).toPayment())
                // Advancing with the insert prevents duplicate charges and keeps deleted charges from returning.
                check(scheduledPaymentDao.advanceNextDue(schedule.id, due.toEpochDay(), next.toEpochDay()) == 1) {
                    "Scheduled payment is no longer due"
                }
                due = next
            }
        }
        return created
    }

    // Windows reach both ways because captures and reprocessing do not run in post-time order.
    private suspend fun classify(raw: RawNotificationEntity, defaultCurrency: String): CaptureResult {
        val repost = findRepost(raw)
        if (repost != null) {
            markParsed(raw, repost.parsedPaymentId)
            return CaptureResult.AlreadyKnown
        }
        if (hasRepeat(raw)) {
            markPossibleDuplicate(raw)
            return CaptureResult.NeedsReview(
                pendingId = raw.id,
                content = raw.toContent(),
                isPossibleDuplicate = true,
            )
        }
        val parsed = parseWalletNotification(raw.toContent(), defaultCurrency)
            ?: return CaptureResult.NeedsReview(
                pendingId = raw.id,
                content = raw.toContent(),
                isPossibleDuplicate = false,
            )
        if (hasCapturedPayment(raw, parsed.amount)) {
            markPossibleDuplicate(raw)
            return CaptureResult.NeedsReview(
                pendingId = raw.id,
                content = raw.toContent(),
                isPossibleDuplicate = true,
            )
        }
        val payment = parsed.toEntity(raw)
        val id = paymentDao.insert(payment)
        markParsed(raw, id)
        return CaptureResult.Registered(payment.copy(id = id).toPayment())
    }

    private suspend fun findRepost(raw: RawNotificationEntity): RawNotificationEntity? =
        rawNotificationDao.findRepost(
            packageName = raw.packageName,
            notificationKey = raw.notificationKey,
            title = raw.title,
            text = raw.text,
            bigText = raw.bigText,
            postTime = raw.postTime,
            fromPostTime = raw.postTime - REPOST_WINDOW_MILLIS,
            toPostTime = raw.postTime + REPOST_WINDOW_MILLIS,
            excludedId = raw.id,
        )

    private suspend fun hasRepeat(raw: RawNotificationEntity): Boolean =
        rawNotificationDao.hasRepeat(
            packageName = raw.packageName,
            notificationKey = raw.notificationKey,
            title = raw.title,
            text = raw.text,
            bigText = raw.bigText,
            fromPostTime = raw.postTime - DUPLICATE_WINDOW_MILLIS,
            toPostTime = raw.postTime + DUPLICATE_WINDOW_MILLIS,
            excludedId = raw.id,
        )

    private suspend fun hasCapturedPayment(raw: RawNotificationEntity, amount: MoneyAmount): Boolean =
        rawNotificationDao.hasCapturedPayment(
            packageName = raw.packageName,
            notificationKey = raw.notificationKey,
            amountMinor = amount.amountMinor,
            currency = amount.currency,
            fromPostTime = raw.postTime - DUPLICATE_WINDOW_MILLIS,
            toPostTime = raw.postTime + DUPLICATE_WINDOW_MILLIS,
            excludedId = raw.id,
        )

    private suspend fun markParsed(raw: RawNotificationEntity, paymentId: Long?) {
        check(rawNotificationDao.markParsed(raw.id, paymentId) == 1) { "Notification is no longer pending" }
    }

    private suspend fun markPossibleDuplicate(raw: RawNotificationEntity) {
        check(rawNotificationDao.markPossibleDuplicate(raw.id) == 1) { "Notification is no longer pending" }
    }

    private class PendingAlreadyHandledException : RuntimeException()
}

private fun RawNotificationEntity.toContent(): NotificationContent = NotificationContent(
    title = title,
    text = text,
    bigText = bigText,
    subText = subText,
)

private fun ParsedPayment.toEntity(raw: RawNotificationEntity): PaymentEntity = PaymentEntity(
    amountMinor = amount.amountMinor,
    currency = amount.currency,
    merchant = merchant,
    cardLabel = cardLabel,
    note = null,
    paidAt = raw.postTime,
    source = PaymentSource.WALLET.name,
    sourcePackage = raw.packageName,
    createdAt = System.currentTimeMillis(),
)

private fun PaymentDraft.toEntity(source: PaymentSource, sourcePackage: String?): PaymentEntity =
    PaymentEntity(
        amountMinor = amountMinor,
        currency = currency,
        merchant = merchant,
        cardLabel = cardLabel,
        note = note,
        paidAt = paidAt.toEpochMilli(),
        source = source.name,
        sourcePackage = sourcePackage,
        createdAt = System.currentTimeMillis(),
    )

private fun PaymentDraft.toScheduledEntity(
    cadence: Cadence,
    nextDue: LocalDate,
    now: ZonedDateTime,
): ScheduledPaymentEntity = ScheduledPaymentEntity(
    amountMinor = amountMinor,
    currency = currency,
    merchant = merchant,
    cardLabel = cardLabel,
    note = note,
    cadence = cadence.name,
    anchorDay = paidAt.atZone(now.zone).toLocalDate().toEpochDay(),
    nextDueDay = nextDue.toEpochDay(),
    createdAt = now.toInstant().toEpochMilli(),
)

private fun ScheduledPaymentEntity.paymentOn(due: LocalDate, now: ZonedDateTime): PaymentEntity {
    val noon = due.atTime(12, 0).atZone(now.zone).toInstant()
    return PaymentEntity(
        amountMinor = amountMinor,
        currency = currency,
        merchant = merchant,
        cardLabel = cardLabel,
        note = note,
        paidAt = minOf(noon, now.toInstant()).toEpochMilli(),
        source = PaymentSource.RECURRING.name,
        sourcePackage = null,
        createdAt = now.toInstant().toEpochMilli(),
    )
}
