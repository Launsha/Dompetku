package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val amount: Long,
    val paidAmount: Long = 0L,
    val type: String, // "OWED_TO_ME" or "I_OWE"
    val dueDateMillis: Long,
    val isPaid: Boolean = false
) {
    val remainingAmount: Long
        get() = (amount - paidAmount).coerceAtLeast(0L)
}
