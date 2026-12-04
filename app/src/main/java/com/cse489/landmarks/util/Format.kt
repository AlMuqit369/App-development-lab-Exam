package com.cse489.landmarks.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDistance(meters: Double?): String = when {
    meters == null -> "—"
    meters < 1000 -> String.format(Locale.US, "%.0f m", meters)
    else -> String.format(Locale.US, "%.2f km", meters / 1000)
}

fun formatScore(score: Double): String = String.format(Locale.US, "%.1f", score)

fun formatCoord(value: Double): String = String.format(Locale.US, "%.5f", value)

fun formatTime(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(millis))
