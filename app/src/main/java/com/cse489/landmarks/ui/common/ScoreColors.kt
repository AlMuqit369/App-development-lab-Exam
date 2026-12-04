package com.cse489.landmarks.ui.common

import android.graphics.Color
import com.cse489.landmarks.data.local.LandmarkEntity

/** Min and max score of the current list, used to normalise marker colours. */
fun scoreRange(items: List<LandmarkEntity>): Pair<Double, Double> {
    if (items.isEmpty()) return 0.0 to 0.0
    return items.minOf { it.score } to items.maxOf { it.score }
}

/**
 * Low score -> red, middle -> yellow, high score -> green.
 * Scores are normalised against the current min/max because the scoring
 * formula differs per student key.
 */
fun scoreColorInt(score: Double, min: Double, max: Double): Int {
    val t = if (max - min < 1e-9) 0.5 else ((score - min) / (max - min)).coerceIn(0.0, 1.0)
    val hue = (120.0 * t).toFloat() // 0 = red, 60 = yellow, 120 = green
    return Color.HSVToColor(floatArrayOf(hue, 0.85f, 0.85f))
}

fun scoreColor(score: Double, min: Double, max: Double): androidx.compose.ui.graphics.Color =
    androidx.compose.ui.graphics.Color(scoreColorInt(score, min, max))
