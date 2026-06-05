package com.example.utils

import android.text.format.DateUtils
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {

    private val currencyFormat = DecimalFormat("##,##,##0.00")
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val fullDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    fun formatCurrency(amount: Double, type: String? = null, showSign: Boolean = false): String {
        val formatted = "₹${currencyFormat.format(amount)}"
        if (!showSign || type == null) return formatted
        return if (type.lowercase(Locale.ROOT) == "credit") "+ $formatted" else "- $formatted"
    }

    fun formatDate(timestampMs: Long): String {
        val calendar = Calendar.getInstance()
        val today = calendar.get(Calendar.DAY_OF_YEAR)
        val todayYear = calendar.get(Calendar.YEAR)

        val targetCalendar = Calendar.getInstance().apply { timeInMillis = timestampMs }
        val targetDay = targetCalendar.get(Calendar.DAY_OF_YEAR)
        val targetYear = targetCalendar.get(Calendar.YEAR)

        return when {
            todayYear == targetYear && today == targetDay -> "Today"
            todayYear == targetYear && today - targetDay == 1 -> "Yesterday"
            else -> fullDateFormat.format(Date(timestampMs))
        }
    }

    fun formatTime(timestampMs: Long): String {
        return timeFormat.format(Date(timestampMs))
    }
}
