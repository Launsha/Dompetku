package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recurring_bills")
data class RecurringBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Long,
    val categoryId: Long,
    val walletId: Long,
    val dueDay: Int, // 1..31 for MONTHLY/YEARLY, or 1..7 (Calendar.SUNDAY..SATURDAY) for WEEKLY
    val repeat: String, // "MONTHLY", "WEEKLY", "YEARLY"
    val reminderDaysBefore: Int = 3,
    val isActive: Boolean = true,
    val lastPaidPeriodKey: String? = null
)
