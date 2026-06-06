package com.example.utils

import com.example.db.TransactionEntity
import java.util.Calendar
import java.util.Locale

object NlpSearchFilter {

    data class ParsedSearch(
        val originalQuery: String,
        val amountThresholdMin: Double? = null,
        val amountThresholdMax: Double? = null,
        val typeFilter: String? = null, // "debit", "credit"
        val monthFilter: Int? = null, // Calendar.JANUARY through Calendar.DECEMBER
        val searchTokens: List<String> = emptyList(),
        val unpaidOnly: Boolean = false
    )

    fun parseQuery(query: String): ParsedSearch {
        val q = query.lowercase(Locale.getDefault()).trim()
        if (q.isEmpty()) return ParsedSearch("")

        var minAmt: Double? = null
        var maxAmt: Double? = null
        var type: String? = null
        var month: Int? = null
        var unpaid = false

        // 1. Detect Amount Thresholds
        // Expenses above 5000 / greater than 2000 / > 1000
        val abovePatterns = listOf(
            Regex("(?:above|greater than|more than|>|above\\s*₹|₹\\s*above)\\s*(\\d+)"),
            Regex("(\\d+)\\s*(?:plus|\\+)")
        )
        for (pattern in abovePatterns) {
            val match = pattern.find(q)
            if (match != null) {
                minAmt = match.groupValues[1].toDoubleOrNull()
                break
            }
        }

        val belowPatterns = listOf(
            Regex("(?:below|less than|under|<|below\\s*₹|₹\\s*below)\\s*(\\d+)")
        )
        for (pattern in belowPatterns) {
            val match = pattern.find(q)
            if (match != null) {
                maxAmt = match.groupValues[1].toDoubleOrNull()
                break
            }
        }

        // 2. Detect Types / Statuses
        if (q.contains("expense") || q.contains("spend") || q.contains("debit") || q.contains("paid")) {
            type = "debit"
        }
        if (q.contains("income") || q.contains("earning") || q.contains("credit") || q.contains("revenue") || q.contains("deposit")) {
            type = "credit"
        }
        if (q.contains("unpaid") || q.contains("due") || q.contains("lend") || q.contains("bill") || q.contains("debt")) {
            unpaid = true
            type = "debit" // unpaid bills / dues are pending debits (expenses outstanding)
        }

        // 3. Detect Months
        val monthsMap = mapOf(
            "january" to Calendar.JANUARY, "jan" to Calendar.JANUARY,
            "february" to Calendar.FEBRUARY, "feb" to Calendar.FEBRUARY,
            "march" to Calendar.MARCH, "mar" to Calendar.MARCH,
            "april" to Calendar.APRIL, "apr" to Calendar.APRIL,
            "may" to Calendar.MAY,
            "june" to Calendar.JUNE, "jun" to Calendar.JUNE,
            "july" to Calendar.JULY, "jul" to Calendar.JULY,
            "august" to Calendar.AUGUST, "aug" to Calendar.AUGUST,
            "september" to Calendar.SEPTEMBER, "sep" to Calendar.SEPTEMBER,
            "october" to Calendar.OCTOBER, "oct" to Calendar.OCTOBER,
            "november" to Calendar.NOVEMBER, "nov" to Calendar.NOVEMBER,
            "december" to Calendar.DECEMBER, "dec" to Calendar.DECEMBER
        )

        for ((mName, mValue) in monthsMap) {
            // Match bounded month word
            if (Regex("\\b$mName\\b").containsMatchIn(q)) {
                month = mValue
                break
            }
        }

        // 4. Extract Search Tokens (words other than keywords/noise)
        val noiseWords = setOf(
            "show", "all", "entries", "transactions", "for", "from", "in", "above", "below",
            "greater", "than", "less", "under", "more", "due", "unpaid", "bill", "bills",
            "expenses", "income", "debit", "credit", "of", "and", "the", "a", "an", "on", "₹", "rs"
        )
        val words = q.split(Regex("\\s+"))
        val tokens = words.filter { word ->
            word.isNotBlank() && !noiseWords.contains(word) && !word.all { it.isDigit() } && word.length > 1
        }

        return ParsedSearch(
            originalQuery = query,
            amountThresholdMin = minAmt,
            amountThresholdMax = maxAmt,
            typeFilter = type,
            monthFilter = month,
            searchTokens = tokens,
            unpaidOnly = unpaid
        )
    }

    fun filterTransactions(transactions: List<TransactionEntity>, query: String): List<TransactionEntity> {
        val parsed = parseQuery(query)
        if (parsed.originalQuery.isEmpty()) return transactions

        return transactions.filter { tx ->
            // Minimal token matches (if tokens exist, at least one must match notes/party)
            val matchesToken = if (parsed.searchTokens.isEmpty()) {
                true
            } else {
                parsed.searchTokens.any { token ->
                    tx.notes.contains(token, ignoreCase = true) ||
                    (tx.party != null && tx.party.contains(token, ignoreCase = true))
                }
            }

            val matchesMin = parsed.amountThresholdMin == null || tx.amount >= parsed.amountThresholdMin
            val matchesMax = parsed.amountThresholdMax == null || tx.amount <= parsed.amountThresholdMax

            val matchesType = when {
                parsed.unpaidOnly -> tx.type == "debit" // unpaid bills
                parsed.typeFilter != null -> tx.type == parsed.typeFilter
                else -> true
            }

            val matchesMonth = if (parsed.monthFilter != null) {
                val cal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                cal.get(Calendar.MONTH) == parsed.monthFilter
            } else {
                true
            }

            matchesToken && matchesMin && matchesMax && matchesType && matchesMonth
        }
    }
}
