package com.example.s_journal.core.ink.model

import androidx.compose.runtime.Immutable

@Immutable
data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1.0f,
    val timestamp: Long = System.currentTimeMillis(),
    val tilt: Float = 0f
)
