package com.cloudwave.android.util

/** mm:ss, matching the web client's `fmt`. */
fun formatDuration(seconds: Int?): String {
    val s = (seconds ?: 0).coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}

fun formatDurationMs(millis: Long): String = formatDuration((millis / 1000).toInt())
