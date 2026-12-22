package com.bilipulse.app.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    fun formatCount(count: Long): String = when {
        count >= 100_000_000L -> String.format(Locale.US, "%.1f億", count / 100_000_000.0)
        count >= 10_000L -> String.format(Locale.US, "%.1f萬", count / 10_000.0)
        count < 0L -> "0"
        else -> count.toString()
    }

    fun formatCount(count: Int): String = formatCount(count.toLong())

    fun formatDuration(seconds: Int): String {
        if (seconds <= 0) return "00:00"
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun formatDurationMs(ms: Long): String = formatDuration((ms / 1000L).toInt())

    fun formatRelativeTime(epochSeconds: Long, nowSeconds: Long = System.currentTimeMillis() / 1000L): String {
        if (epochSeconds <= 0L) return ""
        val diff = (nowSeconds - epochSeconds).coerceAtLeast(0L)
        return when {
            diff < 60L -> "剛剛"
            diff < 3600L -> "${diff / 60L} 分鐘前"
            diff < 86400L -> "${diff / 3600L} 小時前"
            diff < 86400L * 7L -> "${diff / 86400L} 天前"
            else -> {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                sdf.format(Date(epochSeconds * 1000L))
            }
        }
    }

    fun fixUrl(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return when {
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("http://") -> raw.replaceFirst("http://", "https://")
            else -> raw
        }
    }

    fun stripHtmlTags(raw: String): String {
        return raw.replace(Regex("<[^>]*>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
    }

    fun parseDurationText(raw: String): Int {
        val parts = raw.trim().split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> raw.toIntOrNull() ?: 0
        }
    }
}
