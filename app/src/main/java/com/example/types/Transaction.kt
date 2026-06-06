package com.example.types

enum class TransactionType(val value: String) {
    CREDIT("credit"),
    DEBIT("debit");

    companion object {
        fun fromValue(value: String): TransactionType {
            return values().firstOrNull { it.value.equals(value, ignoreCase = true) } ?: DEBIT
        }
    }
}

enum class TransactionCategory(val value: String, val displayName: String, val emoji: String) {
    DINING("dining", "Dining", "🍽️"),
    TRANSPORT("transport", "Transport", "🚗"),
    SHOPPING("shopping", "Shopping", "🛒"),
    HEALTH("health", "Health", "💊"),
    ENTERTAINMENT("entertainment", "Entertainment", "🎬"),
    UTILITIES("utilities", "Utilities", "💡"),
    SALARY("salary", "Salary", "💰"),
    TRANSFER("transfer", "Transfer", "🏦"),
    OTHER("other", "Other", "📦");

    companion object {
        fun fromValue(value: String): TransactionCategory {
            return values().firstOrNull { it.value.equals(value, ignoreCase = true) } ?: OTHER
        }
    }
}

data class ParsedEntry(
    val amount: Double?,
    val type: TransactionType,
    val category: TransactionCategory,
    val party: String?,
    val notes: String,
    
    // Extracted Fields for Scan Bill Feature
    val billDate: String? = null,
    val invoiceNumber: String? = null,
    val customerName: String? = null,
    val mobileNumber: String? = null,
    val productDetails: String? = null,
    val quantity: String? = null,
    val price: String? = null,
    val gstTax: String? = null,
    val localPhotoPath: String? = null
)
