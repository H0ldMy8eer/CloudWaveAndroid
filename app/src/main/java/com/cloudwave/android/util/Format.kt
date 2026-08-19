package com.cloudwave.android.util

/** mm:ss, matching the web client's `fmt`. */
fun formatDuration(seconds: Int?): String {
    val s = (seconds ?: 0).coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}

fun formatDurationMs(millis: Long): String = formatDuration((millis / 1000).toInt())

/** "1 ч 23 мин" / "48 мин" — collection headers, where mm:ss would be unreadable. */
fun formatTotalDuration(seconds: Int): String {
    val minutes = seconds / 60
    val hours = minutes / 60
    return if (hours > 0) "$hours ч ${minutes % 60} мин" else "$minutes мин"
}

fun formatBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) "%.1f ГБ".format(mb / 1024) else "%.0f МБ".format(mb)
}
