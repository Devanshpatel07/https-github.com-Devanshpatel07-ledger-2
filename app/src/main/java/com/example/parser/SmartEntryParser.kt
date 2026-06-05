package com.example.parser

import com.example.types.ParsedEntry
import com.example.types.TransactionCategory
import com.example.types.TransactionType
import java.util.Locale

object SmartEntryParser {

    private val amountRegex = Regex(
        """(?:₹|rs\.?\s*)?((?:\d{1,3}(?:\s*,\s*\d{3})+|\d+)(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val debitKeywords = setOf("spent", "paid", "bought", "cost", "debited", "bill", "charged", "purchased", "spend")
    private val creditKeywords = setOf("received", "got", "earned", "credited", "salary", "income", "returned", "paid back", "earn")

    private val stopWords = setOf("me", "the", "a", "an", "some", "my", "his", "her", "their")
    private val indicators = setOf("with", "from", "to", "by")

    fun parseEntry(text: String): ParsedEntry {
        val trimmed = text.trim()
        
        // 1. Extract Amount
        val amount = extractAmount(trimmed)

        // 2. Extract Type
        val type = detectType(trimmed)

        // 3. Extract Category
        val category = detectCategory(trimmed)

        // 4. Extract Party
        val party = extractParty(trimmed)

        // 5. Notes (Original raw text)
        val notes = trimmed

        return ParsedEntry(
            amount = amount,
            type = type,
            category = category,
            party = party,
            notes = notes
        )
    }

    private fun extractAmount(text: String): Double? {
        val matchResult = amountRegex.find(text) ?: return null
        val amountStr = matchResult.groupValues[1]
        return try {
            amountStr.replace(",", "").replace(" ", "").toDouble()
        } catch (e: NumberFormatException) {
            null
        }
    }

    private fun isWordBounded(text: String, keyword: String): Boolean {
        val lowerText = text.lowercase(Locale.ROOT)
        val lowerKeyword = keyword.lowercase(Locale.ROOT)
        
        var startIdx = lowerText.indexOf(lowerKeyword)
        while (startIdx != -1) {
            val endIdx = startIdx + lowerKeyword.length
            val leftBoundary = startIdx == 0 || !lowerText[startIdx - 1].isLetterOrDigit()
            val rightBoundary = endIdx == lowerText.length || !lowerText[endIdx].isLetterOrDigit()
            
            if (leftBoundary && rightBoundary) {
                return true
            }
            startIdx = lowerText.indexOf(lowerKeyword, startIdx + 1)
        }
        return false
    }

    private fun detectType(text: String): TransactionType {
        val hasDebit = debitKeywords.any { isWordBounded(text, it) }
        val hasCredit = creditKeywords.any { isWordBounded(text, it) }
        
        return if (hasCredit) {
            TransactionType.CREDIT
        } else {
            TransactionType.DEBIT
        }
    }

    private fun detectCategory(text: String): TransactionCategory {
        // Key map checks
        val diningKeywords = setOf("dinner", "lunch", "breakfast", "food", "restaurant", "cafe", "chai", "coffee", "snack")
        val transportKeywords = setOf("auto", "uber", "ola", "cab", "bus", "train", "metro", "petrol", "fuel", "ride")
        val shoppingKeywords = setOf("grocery", "groceries", "amazon", "flipkart", "mall", "clothes", "kirana")
        val healthKeywords = setOf("medicine", "doctor", "hospital", "pharmacy", "medical")
        val entertainmentKeywords = setOf("movie", "netflix", "game", "ticket", "event", "party", "concert")
        val utilitiesKeywords = setOf("bill", "electricity", "water", "wifi", "recharge", "mobile", "gas", "rent")
        val salaryKeywords = setOf("salary", "freelance", "earned", "income", "got paid")
        val transferKeywords = setOf("lent", "borrowed", "returned", "gave", "transfer")

        fun matchesAny(keywords: Set<String>): Boolean {
            return keywords.any { isWordBounded(text, it) }
        }

        return when {
            matchesAny(diningKeywords) -> TransactionCategory.DINING
            matchesAny(transportKeywords) -> TransactionCategory.TRANSPORT
            matchesAny(shoppingKeywords) -> TransactionCategory.SHOPPING
            matchesAny(healthKeywords) -> TransactionCategory.HEALTH
            matchesAny(entertainmentKeywords) -> TransactionCategory.ENTERTAINMENT
            matchesAny(utilitiesKeywords) -> TransactionCategory.UTILITIES
            matchesAny(salaryKeywords) -> TransactionCategory.SALARY
            matchesAny(transferKeywords) -> TransactionCategory.TRANSFER
            else -> TransactionCategory.OTHER
        }
    }

    private fun extractParty(text: String): String? {
        val words = text.split(Regex("""\s+"""))
        for (i in words.indices) {
            val wordLower = words[i].lowercase(Locale.ROOT).removeSuffix(",").removeSuffix(".").removeSuffix("?").removeSuffix("!")
            if (indicators.contains(wordLower)) {
                // Look forward
                var nextIndex = i + 1
                while (nextIndex < words.size) {
                    val candidate = words[nextIndex]
                    val candidateClean = candidate.removeSuffix(",").removeSuffix(".").removeSuffix("?").removeSuffix("!")
                    val candidateLower = candidateClean.lowercase(Locale.ROOT)
                    
                    if (stopWords.contains(candidateLower)) {
                        nextIndex++
                        continue
                    }
                    if (candidateClean.isNotEmpty()) {
                        return candidateClean
                    }
                    break
                }
            }
        }
        return null
    }

    fun getParseConfidence(text: String, parsed: ParsedEntry): String {
        val hasAmount = parsed.amount != null
        val hasExplicitType = debitKeywords.any { isWordBounded(text, it) } ||
                creditKeywords.any { isWordBounded(text, it) }
        val hasExplicitCategory = parsed.category != TransactionCategory.OTHER

        return when {
            hasAmount && hasExplicitType && hasExplicitCategory -> "high"
            hasAmount -> "medium"
            else -> "low"
        }
    }
}
