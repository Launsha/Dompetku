package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    val type: String, // "INCOME", "EXPENSE", or "BOTH"
    val isDefault: Boolean = false,
    @ColumnInfo(defaultValue = "'#64748B'") val colorHex: String = "#64748B",
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0
) {
    fun supports(transactionType: TransactionType): Boolean {
        return type == "BOTH" || type == transactionType.name
    }
}
