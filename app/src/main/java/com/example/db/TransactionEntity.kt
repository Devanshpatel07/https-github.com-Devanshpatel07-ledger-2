package com.example.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.types.ParsedEntry
import com.example.types.TransactionCategory
import com.example.types.TransactionType

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String, // uniquely identifying text, e.g. UUID
    val timestamp: Long,
    val amount: Double,
    val type: String, // 'credit' | 'debit'
    val category: String, // dining, bills, transport...
    val party: String?,
    val notes: String,
    val photoPath: String? = null,
    val createdBy: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
) {
    fun toParsedEntry(): ParsedEntry {
        return ParsedEntry(
            amount = amount,
            type = TransactionType.fromValue(type),
            category = TransactionCategory.fromValue(category),
            party = party,
            notes = notes
        )
    }
}
