package com.example.s_journal.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.s_journal.core.designsystem.theme.OneUiTheme

/**
 * Characteristic Samsung One UI horizontal dotted divider (· · · · ·) used across
 * Samsung Notes sidebar, My Files drawer, and Calendar rail.
 */
@Composable
fun OneUiDottedDivider(
    modifier: Modifier = Modifier,
    color: Color = OneUiTheme.colors.dottedDivider,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 8.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)
            .height(2.dp)
    ) {
        val radiusPx = 0.85.dp.toPx()
        val stepPx = 5.dp.toPx()
        val y = size.height * 0.5f
        var x = radiusPx
        while (x < size.width - radiusPx) {
            drawCircle(
                color = color,
                radius = radiusPx,
                center = Offset(x, y)
            )
            x += stepPx
        }
    }
}
