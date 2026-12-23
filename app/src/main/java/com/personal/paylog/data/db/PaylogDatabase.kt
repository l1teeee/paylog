package com.personal.paylog.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PaymentEntity::class, RawNotificationEntity::class, ScheduledPaymentEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
abstract class PaylogDatabase : RoomDatabase() {
    abstract fun paymentDao(): PaymentDao
    abstract fun rawNotificationDao(): RawNotificationDao
    abstract fun scheduledPaymentDao(): ScheduledPaymentDao

    companion object {
        fun create(context: Context): PaylogDatabase = Room.databaseBuilder(
            context.applicationContext,
            PaylogDatabase::class.java,
            "paylog.db",
        ).build()
    }
}
