package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["dateMillis"]),
        Index(value = ["categoryId"]),
        Index(value = ["walletId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    val amount: Long,
    val categoryId: Long,
    val walletId: Long,
    val note: String,
    val dateMillis: Long,
    @ColumnInfo(defaultValue = "") val tags: String = "",
    val receiptPhotoPath: String? = null
) {
    fun tagList(): List<String> =
        tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
