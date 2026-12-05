package com.example.s_journal.feature.workspace.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.s_journal.R
import com.example.s_journal.core.designsystem.component.OneUiGlassSurface
import com.example.s_journal.core.designsystem.component.OneUiSlider
import com.example.s_journal.core.designsystem.icon.OneUiIcon
import com.example.s_journal.core.designsystem.icon.OneUiIcons
import com.example.s_journal.core.designsystem.theme.OneUiPalette
import com.example.s_journal.core.designsystem.theme.OneUiShapes
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import com.example.s_journal.core.ink.engine.StrokeRenderer
import com.example.s_journal.core.ink.model.SpenTool
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Floating Samsung Notes Pen Studio Popover anchored above the bottom S Pen Glass Pill.
 * Features live S-curve stroke preview, OneUiSlider (2..28 pt), 4 quick thickness chips,
 * and 12 curated ink swatches with 48dp accessible touch zones.
 */
@Composable
fun PenStudioPopover(
    selectedColor: Int,
    selectedWidth: Float,
    selectedTool: SpenTool,
    isDarkCanvas: Boolean,
    adaptDarkInk: Boolean,
    onColorSelected: (Int) -> Unit,
    onWidthSelected: (Float) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val haptic = LocalHapticFeedback.current
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography
    val displayInkColor = Color(
        StrokeRenderer.resolveDisplayColor(selectedColor, isDarkCanvas, adaptDarkInk)
    )

    val thicknessPresets = remember {
        listOf(
            3f to R.string.thickness_fine,
            6f to R.string.thickness_medium,
            12f to R.string.thickness_thick,
            22f to R.string.thickness_marker
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismissRequest
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        OneUiGlassSurface(
            shape = OneUiShapes.SettingsPopoverWindow,
            backgroundColor = colors.floatingToolbarGlass,
            hazeState = hazeState,
            borderColor = colors.popoverWindowBorder,
            borderWidth = 1.dp,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 84.dp)
                .widthIn(max = 372.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.color_picker_title),
                        style = typography.calendarMonthTitle,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.color_picker_width_value, selectedWidth.roundToInt()),
                        style = typography.sectionSubheader,
                        color = colors.accentSummaryText
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Live S-curve Stroke Preview on mini paper surface
                Surface(
                    shape = OneUiShapes.PreviewCard,
                    color = colors.canvasPaper,
                    border = BorderStroke(1.dp, colors.settingsItemDivider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val path = Path().apply {
                            moveTo(w * 0.10f, h * 0.62f)
                            cubicTo(
                                w * 0.30f, h * 0.16f,
                                w * 0.45f, h * 0.86f,
                                w * 0.65f, h * 0.44f
                            )
                            quadraticTo(w * 0.80f, h * 0.18f, w * 0.90f, h * 0.56f)
                        }
                        val previewWidth = when (selectedTool) {
                            SpenTool.HIGHLIGHTER -> (selectedWidth * 1.45f).coerceIn(4f, 34f)
                            else -> selectedWidth.coerceIn(2f, 28f)
                        }
                        val previewAlpha = when (selectedTool) {
                            SpenTool.HIGHLIGHTER -> 0.42f
                            SpenTool.PENCIL -> 0.80f
                            else -> 1f
                        }
                        drawPath(
                            path = path,
                            color = displayInkColor.copy(alpha = previewAlpha),
                            style = Stroke(width = previewWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.color_picker_stroke_width),
                    style = typography.sectionSubheader,
                    color = colors.textSecondary,
                    modifier = Modifier.align(Alignment.Start)
                )

                OneUiSlider(
                    value = selectedWidth.coerceIn(2f, 28f),
                    onValueChange = onWidthSelected,
                    valueRange = 2f..28f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    thicknessPresets.forEach { (width, labelRes) ->
                        val isSelected = abs(selectedWidth - width) < 0.75f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(OneUiShapes.RailActivePill)
                                .background(
                                    if (isSelected) colors.sidebarItemActive else colors.settingsCardGroupBg
                                )
                                .border(
                                    width = if (isSelected) 1.dp else 0.75.dp,
                                    color = if (isSelected) colors.accentPrimary else colors.settingsItemDivider,
                                    shape = OneUiShapes.RailActivePill
                                )
                                .clickable(
                                    role = Role.RadioButton,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onWidthSelected(width)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = typography.calendarDayNumber,
                                color = if (isSelected) colors.textPrimary else colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.color_picker_ink_color),
                    style = typography.sectionSubheader,
                    color = colors.textSecondary,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(6.dp))

                OneUiPalette.InkPalette.chunked(6).forEach { rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        rowColors.forEach { swatchColor ->
                            val isSelected = swatchColor.toArgb() == selectedColor
                            val checkTint = if (swatchColor.luminance() > 0.55f) {
                                colors.calendarTodayBadgeText
                            } else {
                                Color.White
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        role = Role.RadioButton,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onColorSelected(swatchColor.toArgb())
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) colors.accentPrimary else colors.swatchBorder,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        OneUiIcon(
                                            iconRes = OneUiIcons.Check,
                                            contentDescription = null,
                                            tint = checkTint,
                                            size = 16.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
