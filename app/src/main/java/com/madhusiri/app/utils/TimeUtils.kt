package com.madhusiri.app.utils

import java.util.Locale

object TimeUtils {

    fun formatRelativeTime(timestamp: Long): String {
        val diff = System.currentTimeMillis() - timestamp
        val english = Locale.getDefault().language == "en"
        return when {
            diff < 60_000 -> if (english) "Just now" else "ಈಗ ತಾನೇ"
            diff < 3600_000 -> if (english) "${diff / 60_000} min ago" else "${diff / 60_000} ನಿ ಹಿಂದೆ"
            diff < 86400_000 -> if (english) "${diff / 3600_000} hr ago" else "${diff / 3600_000} ಗಂ ಹಿಂದೆ"
            else -> if (english) "${diff / 86400_000} d ago" else "${diff / 86400_000} ದಿ ಹಿಂದೆ"
        }
    }

    fun formatDuration(ms: Long): String {
        val hours = ms / 3600_000
        val minutes = (ms % 3600_000) / 60_000
        val english = Locale.getDefault().language == "en"
        return when {
            hours > 0 -> if (english) "${hours}h ${minutes}m" else "${hours}ಗಂ ${minutes}ನಿ"
            else -> if (english) "${minutes}m" else "${minutes}ನಿ"
        }
    }

    fun isActiveForagingHour(): Boolean {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return hour in 6..18
    }
}
