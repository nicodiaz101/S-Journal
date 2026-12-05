package com.example.s_journal.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun OneUiGlassSurface(
    shape: Shape,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    hazeState: HazeState? = null,
    borderColor: Color = OneUiTheme.colors.floatingGlassBorder,
    borderWidth: Dp = 0.75.dp,
    blurRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val clippedModifier = modifier.clip(shape)
    val glassModifier = if (hazeState != null) {
        clippedModifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = backgroundColor.copy(alpha = 1f),
                tint = HazeTint(color = backgroundColor),
                blurRadius = blurRadius,
                noiseFactor = 0.02f
            )
        )
    } else {
        clippedModifier.background(backgroundColor)
    }

    Box(
        modifier = glassModifier.then(
            if (borderWidth > 0.dp) {
                Modifier.border(BorderStroke(borderWidth, borderColor), shape)
            } else {
                Modifier
            }
        ),
        contentAlignment = contentAlignment,
        content = content
    )
}
