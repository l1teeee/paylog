package com.personal.paylog.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduledPaymentDao {
    @Query("SELECT * FROM scheduled_payments ORDER BY next_due_day ASC, id ASC")
    fun observeAll(): Flow<List<ScheduledPaymentEntity>>

    @Query("SELECT * FROM scheduled_payments WHERE next_due_day <= :today ORDER BY next_due_day ASC, id ASC")
    suspend fun getDue(today: Long): List<ScheduledPaymentEntity>

    @Insert
    suspend fun insert(schedule: ScheduledPaymentEntity): Long

    @Query(
        """
        UPDATE scheduled_payments SET next_due_day = :next
        WHERE id = :id AND next_due_day = :expected
        """,
    )
    suspend fun advanceNextDue(id: Long, expected: Long, next: Long): Int

    @Query("DELETE FROM scheduled_payments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scheduled_payments")
    suspend fun deleteAll()
}
