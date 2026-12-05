package com.example.s_journal.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.s_journal.core.designsystem.theme.OneUiTheme

/**
 * Clean Samsung One UI 9 thin-track Slider (4dp track, 20dp circular thumb, 48dp touch height)
 * without Material 3 Expressive bulky track bars or end-stop dots.
 */
@Composable
fun OneUiSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 2f..28f
) {
    val colors = OneUiTheme.colors
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val padPx = 12.dp.toPx()
                    val usable = (size.width - padPx * 2f).coerceAtLeast(1f)
                    val t = ((offset.x - padPx) / usable).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + t * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val padPx = 12.dp.toPx()
                    val usable = (size.width - padPx * 2f).coerceAtLeast(1f)
                    val t = ((change.position.x - padPx) / usable).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + t * span)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(48.dp)) {
            val padPx = 12.dp.toPx()
            val trackY = size.height * 0.5f
            val startX = padPx
            val endX = size.width - padPx
            val thumbX = startX + (endX - startX) * fraction
            val trackStroke = 4.dp.toPx()

            drawLine(
                color = colors.switchOffTrack.copy(alpha = 0.6f),
                start = Offset(startX, trackY),
                end = Offset(endX, trackY),
                strokeWidth = trackStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = colors.accentPrimary,
                start = Offset(startX, trackY),
                end = Offset(thumbX, trackY),
                strokeWidth = trackStroke,
                cap = StrokeCap.Round
            )
            // Outer halo + crisp thumb
            drawCircle(
                color = colors.accentPrimary.copy(alpha = 0.22f),
                radius = 12.dp.toPx(),
                center = Offset(thumbX, trackY)
            )
            drawCircle(
                color = colors.textPrimary,
                radius = 9.dp.toPx(),
                center = Offset(thumbX, trackY)
            )
            drawCircle(
                color = colors.accentPrimary,
                radius = 6.dp.toPx(),
                center = Offset(thumbX, trackY)
            )
        }
    }
}
