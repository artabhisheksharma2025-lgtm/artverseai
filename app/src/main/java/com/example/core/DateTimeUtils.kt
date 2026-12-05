package com.example.core

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateTimeUtils {
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    private val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun formatDate(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Just now"
        return dateFormat.format(date)
    }

    fun formatDateMillis(millis: Long): String {
        if (millis <= 0L) return "TBD"
        return dateTimeFormat.format(Date(millis))
    }

    fun todayKey(): String = dayKeyFormat.format(Date())

    fun remainingDays(expiresAt: Timestamp?): Long {
        if (expiresAt == null) return 0L
        val diffMs = expiresAt.toDate().time - System.currentTimeMillis()
        if (diffMs <= 0L) return 0L
        return TimeUnit.MILLISECONDS.toDays(diffMs) + if (diffMs % TimeUnit.DAYS.toMillis(1) > 0) 1 else 0
    }

    fun isExpired(expiresAt: Timestamp?): Boolean {
        if (expiresAt == null) return false
        return expiresAt.toDate().time <= System.currentTimeMillis()
    }

    fun formatDurationSeconds(totalSeconds: Long): String {
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }

    fun formatInr(amount: Long): String {
        if (amount <= 0L) return "Free"
        val formatter = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        return "₹${formatter.format(amount)}"
    }

    fun hoursUntilReset(windowStartMs: Long): Long {
        if (windowStartMs <= 0L) return 0L
        val resetAt = windowStartMs + TimeUnit.HOURS.toMillis(24)
        val remaining = resetAt - System.currentTimeMillis()
        if (remaining <= 0L) return 0L
        return TimeUnit.MILLISECONDS.toHours(remaining).coerceAtLeast(1L)
    }
}
