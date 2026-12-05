package com.example.s_journal.feature.workspace.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.s_journal.R
import com.example.s_journal.core.designsystem.component.OneUiGlassSurface
import com.example.s_journal.core.designsystem.icon.OneUiIcon
import com.example.s_journal.core.designsystem.icon.OneUiIcons
import com.example.s_journal.core.designsystem.icon.OneUiToolIcon
import com.example.s_journal.core.designsystem.theme.AnimationTokens
import com.example.s_journal.core.designsystem.theme.OneUiPalette
import com.example.s_journal.core.designsystem.theme.OneUiShapes
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import com.example.s_journal.core.ink.engine.StrokeRenderer
import com.example.s_journal.core.ink.model.SpenTool
import dev.chrisbanes.haze.HazeState

/**
 * Samsung One UI 9 Floating Glass S Pen Toolbar Pill:
 * Combines the frosted pill capsule from `173931_Gallery.jpg` (#212123 + Haze blur)
 * with Samsung Notes `173844` tool ordering: Tools | 3 Quick Ink Dots + Width Bar | Undo/Redo | Template | Trash.
 */
@Composable
fun FloatingSpenPill(
    selectedTool: SpenTool,
    currentColor: Int,
    currentStrokeWidth: Float,
    isDarkCanvas: Boolean,
    adaptDarkInk: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    hasEntryToTrash: Boolean,
    onToolSelected: (SpenTool) -> Unit,
    onQuickColorSelected: (Int) -> Unit,
    onOpenPenStudio: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCycleTemplate: () -> Unit,
    onTrashPageClick: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val colors = OneUiTheme.colors
    val haptic = LocalHapticFeedback.current
    val resolvedInkColor = Color(
        StrokeRenderer.resolveDisplayColor(currentColor, isDarkCanvas, adaptDarkInk)
    )

    // 3 quick color dots inspired by `173844` (Adaptive neutral + Samsung Blue + Coral Red)
    val quickDots = listOf(
        OneUiPalette.InkPalette[0].toArgb(), // Adaptive neutral
        OneUiPalette.InkPalette[2].toArgb(), // Samsung Blue
        OneUiPalette.InkPalette[8].toArgb()  // Coral Red
    )

    OneUiGlassSurface(
        shape = OneUiShapes.FloatingGlassPill,
        backgroundColor = colors.floatingToolbarGlass,
        contentAlignment = Alignment.Center,
        hazeState = hazeState,
        borderWidth = 0.75.dp,
        modifier = modifier.height(58.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SpenPillToolButton(
                tool = SpenTool.PEN,
                isSelected = selectedTool == SpenTool.PEN,
                inkAccentColor = resolvedInkColor,
                contentDescription = stringResource(R.string.toolbar_tool_pen),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (selectedTool == SpenTool.PEN) onOpenPenStudio() else onToolSelected(SpenTool.PEN)
                }
            )
            SpenPillToolButton(
                tool = SpenTool.PENCIL,
                isSelected = selectedTool == SpenTool.PENCIL,
                inkAccentColor = resolvedInkColor,
                contentDescription = stringResource(R.string.toolbar_tool_pencil),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (selectedTool == SpenTool.PENCIL) onOpenPenStudio() else onToolSelected(SpenTool.PENCIL)
                }
            )
            SpenPillToolButton(
                tool = SpenTool.HIGHLIGHTER,
                isSelected = selectedTool == SpenTool.HIGHLIGHTER,
                inkAccentColor = if (selectedTool == SpenTool.HIGHLIGHTER) {
                    resolvedInkColor
                } else {
                    colors.highlighterDefaultAccent
                },
                contentDescription = stringResource(R.string.toolbar_tool_highlighter),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (selectedTool == SpenTool.HIGHLIGHTER) onOpenPenStudio() else onToolSelected(SpenTool.HIGHLIGHTER)
                }
            )
            SpenPillToolButton(
                tool = SpenTool.ERASER,
                isSelected = selectedTool == SpenTool.ERASER,
                inkAccentColor = resolvedInkColor,
                contentDescription = stringResource(R.string.toolbar_tool_eraser),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToolSelected(SpenTool.ERASER)
                }
            )

            PillVerticalSeparator()

            // 3 Quick Ink Color Dots (matching 173844)
            quickDots.forEach { dotArgb ->
                val displayDot = Color(StrokeRenderer.resolveDisplayColor(dotArgb, isDarkCanvas, adaptDarkInk))
                val isDotActive = StrokeRenderer.resolveDisplayColor(dotArgb, isDarkCanvas, adaptDarkInk) ==
                    StrokeRenderer.resolveDisplayColor(currentColor, isDarkCanvas, adaptDarkInk)
                val dotDesc = stringResource(R.string.toolbar_color_palette)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.RadioButton,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickColorSelected(dotArgb)
                            }
                        )
                        .semantics { contentDescription = dotDesc },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isDotActive) 22.dp else 18.dp)
                            .clip(CircleShape)
                            .background(displayDot)
                            .border(
                                width = if (isDotActive) 2.dp else 0.75.dp,
                                color = if (isDotActive) colors.accentPrimary else colors.swatchBorder,
                                shape = CircleShape
                            )
                    )
                }
            }

            // Thickness Line Indicator Button (`━` from 173844 -> opens Pen Studio Popover)
            val penStudioDesc = stringResource(R.string.color_picker_title)
            val thicknessBarHeight = (2f + (currentStrokeWidth.coerceIn(2f, 28f) / 28f) * 5f).dp
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenPenStudio()
                        }
                    )
                    .semantics { contentDescription = penStudioDesc },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(thicknessBarHeight)
                        .clip(CircleShape)
                        .background(colors.textPrimary)
                )
            }

            PillVerticalSeparator()

            // Undo & Redo
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUndo()
                },
                enabled = canUndo,
                modifier = Modifier.size(48.dp)
            ) {
                OneUiIcon(
                    iconRes = OneUiIcons.Undo,
                    contentDescription = stringResource(R.string.toolbar_undo),
                    tint = if (canUndo) colors.textPrimary else colors.textDisabled,
                    size = 22.dp
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRedo()
                },
                enabled = canRedo,
                modifier = Modifier.size(48.dp)
            ) {
                OneUiIcon(
                    iconRes = OneUiIcons.Redo,
                    contentDescription = stringResource(R.string.toolbar_redo),
                    tint = if (canRedo) colors.textPrimary else colors.textDisabled,
                    size = 22.dp
                )
            }

            PillVerticalSeparator()

            // Cycle Page Template (Ruled -> Grid -> Dotted -> Blank)
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCycleTemplate()
                },
                modifier = Modifier.size(48.dp)
            ) {
                OneUiIcon(
                    iconRes = OneUiIcons.PageTemplate,
                    contentDescription = stringResource(R.string.toolbar_cycle_template),
                    tint = colors.textPrimary,
                    size = 22.dp
                )
            }

            // Move current page to Trash
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTrashPageClick()
                },
                enabled = hasEntryToTrash,
                modifier = Modifier.size(48.dp)
            ) {
                OneUiIcon(
                    iconRes = OneUiIcons.Trash,
                    contentDescription = stringResource(R.string.canvas_move_to_trash),
                    tint = if (hasEntryToTrash) colors.textPrimary else colors.textDisabled,
                    size = 22.dp
                )
            }
        }
    }
}

@Composable
private fun SpenPillToolButton(
    tool: SpenTool,
    isSelected: Boolean,
    inkAccentColor: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = OneUiTheme.colors
    val circleColor by animateColorAsState(
        targetValue = if (isSelected) colors.toolbarActiveToolCircle else Color.Transparent,
        animationSpec = AnimationTokens.snappySpring(),
        label = "ToolCircleBg"
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 1.0f,
        animationSpec = AnimationTokens.SnappySpring,
        label = "ToolCircleScale"
    )

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center
        ) {
            OneUiToolIcon(
                tool = tool,
                contentDescription = contentDescription,
                tint = colors.textPrimary,
                inkAccentColor = inkAccentColor,
                size = 23.dp,
                modifier = Modifier.scale(scale)
            )
        }
    }
}

@Composable
private fun PillVerticalSeparator() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(22.dp)
            .background(OneUiTheme.colors.toolbarSeparator)
    )
}
