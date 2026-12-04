package com.cse489.landmarks.ui.common

import android.graphics.Color

/**
 * Maps scores to colours: lowest score -> red, middle -> yellow, highest -> green.
 *
 * The scoring formula differs per student key (for some keys scores are large
 * negative numbers with big outliers), so colours are based on each landmark's
 * RANK among the current landmarks rather than on fixed thresholds or a linear
 * min/max scale. That keeps the low -> high ordering visible for any key.
 */
class ScoreScale(scores: List<Double>) {
    private val distinct: List<Double> = scores.distinct().sorted()

    val min: Double = distinct.firstOrNull() ?: 0.0
    val max: Double = distinct.lastOrNull() ?: 0.0

    /** 0.0 for the lowest score, 1.0 for the highest. */
    fun fraction(score: Double): Double {
        if (distinct.size <= 1) return 0.5
        val idx = distinct.binarySearch(score).let { if (it >= 0) it else (-it - 1).coerceIn(0, distinct.lastIndex) }
        return idx.toDouble() / distinct.lastIndex
    }

    fun colorInt(score: Double): Int = colorForFraction(fraction(score))

    fun color(score: Double): androidx.compose.ui.graphics.Color =
        androidx.compose.ui.graphics.Color(colorInt(score))
}

/** 0 = red, 0.5 = yellow, 1 = green. */
fun colorForFraction(t: Double): Int {
    val hue = (120.0 * t.coerceIn(0.0, 1.0)).toFloat()
    return Color.HSVToColor(floatArrayOf(hue, 0.85f, 0.85f))
}

fun composeColorForFraction(t: Double): androidx.compose.ui.graphics.Color =
    androidx.compose.ui.graphics.Color(colorForFraction(t))
