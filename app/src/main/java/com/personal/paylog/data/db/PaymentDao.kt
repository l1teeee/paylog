package com.personal.paylog.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE id = :id")
    fun observeById(id: Long): Flow<PaymentEntity?>

    @Query("SELECT * FROM payments ORDER BY paid_at DESC, id DESC")
    fun observeAll(): Flow<List<PaymentEntity>>

    @Insert
    suspend fun insert(payment: PaymentEntity): Long

    @Query(
        """
        UPDATE payments
        SET amount_minor = :amountMinor, currency = :currency, merchant = :merchant,
            card_label = :cardLabel, note = :note, paid_at = :paidAt
        WHERE id = :id
        """,
    )
    suspend fun updateEditable(
        id: Long,
        amountMinor: Long,
        currency: String,
        merchant: String,
        cardLabel: String?,
        note: String?,
        paidAt: Long,
    ): Int

    @Query("DELETE FROM payments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM payments")
    suspend fun deleteAll()
}
