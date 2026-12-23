package com.personal.paylog.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class RawNotificationStatus { PARSED, UNPARSED, POSSIBLE_DUPLICATE, IGNORED }

@Entity(
    tableName = "raw_notifications",
    foreignKeys = [
        ForeignKey(
            entity = PaymentEntity::class,
            parentColumns = ["id"],
            childColumns = ["parsed_payment_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["package_name", "notification_key", "post_time"], unique = true),
        Index(value = ["parsed_payment_id"]),
        Index(value = ["status"]),
    ],
)
data class RawNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "notification_key") val notificationKey: String,
    @ColumnInfo(name = "post_time") val postTime: Long,
    val title: String?,
    val text: String?,
    @ColumnInfo(name = "big_text") val bigText: String?,
    @ColumnInfo(name = "sub_text") val subText: String?,
    val status: String,
    @ColumnInfo(name = "parsed_payment_id") val parsedPaymentId: Long?,
)
