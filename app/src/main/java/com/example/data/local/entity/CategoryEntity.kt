package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    val type: String, // "INCOME", "EXPENSE", or "BOTH"
    val isDefault: Boolean = false
) {
    fun supports(transactionType: TransactionType): Boolean {
        return type == "BOTH" || type == transactionType.name
    }
}
