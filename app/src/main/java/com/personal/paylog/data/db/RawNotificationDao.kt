package com.personal.paylog.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RawNotificationDao {
    @Query("SELECT * FROM raw_notifications WHERE parsed_payment_id = :paymentId ORDER BY post_time, id LIMIT 1")
    fun observeByPaymentId(paymentId: Long): Flow<RawNotificationEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(notification: RawNotificationEntity): Long

    @Query(
        """
        SELECT * FROM raw_notifications WHERE status IN ('UNPARSED', 'POSSIBLE_DUPLICATE')
        ORDER BY post_time DESC, id DESC
        """,
    )
    fun observePending(): Flow<List<RawNotificationEntity>>

    @Query("SELECT * FROM raw_notifications WHERE status = 'UNPARSED' ORDER BY post_time ASC, id ASC")
    suspend fun getUnparsed(): List<RawNotificationEntity>

    @Query("SELECT * FROM raw_notifications WHERE id = :id AND status IN ('UNPARSED', 'POSSIBLE_DUPLICATE')")
    suspend fun getPendingById(id: Long): RawNotificationEntity?

    @Query(
        """
        SELECT * FROM raw_notifications
        WHERE status = 'PARSED'
          AND package_name = :packageName AND notification_key = :notificationKey
          AND title IS :title AND text IS :text AND big_text IS :bigText
          AND post_time BETWEEN :fromPostTime AND :toPostTime
          AND id != :excludedId
        ORDER BY ABS(post_time - :postTime), id DESC
        LIMIT 1
        """,
    )
    suspend fun findRepost(
        packageName: String,
        notificationKey: String,
        title: String?,
        text: String?,
        bigText: String?,
        postTime: Long,
        fromPostTime: Long,
        toPostTime: Long,
        excludedId: Long,
    ): RawNotificationEntity?

    // Rows erased by deleteAll keep only their key, so a re-post of one is matched on the key alone.
    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM raw_notifications
            WHERE status != 'UNPARSED'
              AND package_name = :packageName AND notification_key = :notificationKey
              AND post_time BETWEEN :fromPostTime AND :toPostTime
              AND id != :excludedId
              AND (
                (title IS :title AND text IS :text AND big_text IS :bigText)
                OR (status = 'IGNORED' AND title IS NULL AND text IS NULL AND big_text IS NULL)
              )
        )
        """,
    )
    suspend fun hasRepeat(
        packageName: String,
        notificationKey: String,
        title: String?,
        text: String?,
        bigText: String?,
        fromPostTime: Long,
        toPostTime: Long,
        excludedId: Long,
    ): Boolean

    // Post time is when the payment was captured and, unlike paid_at, the user cannot edit it.
    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM raw_notifications AS raw
            INNER JOIN payments AS payment ON payment.id = raw.parsed_payment_id
            WHERE raw.status = 'PARSED'
              AND (raw.package_name != :packageName OR raw.notification_key = :notificationKey)
              AND raw.post_time BETWEEN :fromPostTime AND :toPostTime
              AND raw.id != :excludedId
              AND payment.amount_minor = :amountMinor AND payment.currency = :currency
        )
        """,
    )
    suspend fun hasCapturedPayment(
        packageName: String,
        notificationKey: String,
        amountMinor: Long,
        currency: String,
        fromPostTime: Long,
        toPostTime: Long,
        excludedId: Long,
    ): Boolean

    @Query(
        """
        UPDATE raw_notifications SET status = 'PARSED', parsed_payment_id = :paymentId
        WHERE id = :id AND status = 'UNPARSED'
        """,
    )
    suspend fun markParsed(id: Long, paymentId: Long?): Int

    @Query("UPDATE raw_notifications SET status = 'POSSIBLE_DUPLICATE' WHERE id = :id AND status = 'UNPARSED'")
    suspend fun markPossibleDuplicate(id: Long): Int

    @Query(
        """
        UPDATE raw_notifications SET status = 'PARSED', parsed_payment_id = :paymentId
        WHERE id = :id AND status IN ('UNPARSED', 'POSSIBLE_DUPLICATE')
        """,
    )
    suspend fun markConverted(id: Long, paymentId: Long): Int

    @Query(
        """
        UPDATE raw_notifications SET status = 'IGNORED'
        WHERE id = :id AND status IN ('UNPARSED', 'POSSIBLE_DUPLICATE')
        """,
    )
    suspend fun markIgnored(id: Long): Int

    @Query(
        """
        UPDATE raw_notifications
        SET title = NULL, text = NULL, big_text = NULL, sub_text = NULL, status = 'IGNORED'
        """,
    )
    suspend fun eraseContent()
}
