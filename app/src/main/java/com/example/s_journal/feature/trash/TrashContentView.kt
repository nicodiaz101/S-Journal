package com.example.s_journal.feature.trash

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.s_journal.R
import com.example.s_journal.core.designsystem.component.OneUiBottomDialog
import com.example.s_journal.core.designsystem.component.OneUiCollapsingHeaderContainer
import com.example.s_journal.core.designsystem.icon.OneUiIcon
import com.example.s_journal.core.designsystem.icon.OneUiIcons
import com.example.s_journal.core.designsystem.theme.OneUiShapes
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import com.example.s_journal.core.ink.engine.StrokeRenderer
import com.example.s_journal.core.ink.model.SpenTool
import com.example.s_journal.core.ink.model.Stroke
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Samsung Notes Trash Screen (`174204_Samsung Notes.jpg` style):
 * Features Pull-Down Viewing Area Header (`Trash` + entry count) and a responsive grid of
 * vector-rendered note cards with one-tap Restore / Permanent Delete and Empty Trash confirmation.
 */
@Composable
fun TrashContentView(
    onRestoredEntry: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TrashViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography
    val haptic = LocalHapticFeedback.current
    var showEmptyConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.windowBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        OneUiCollapsingHeaderContainer(
            title = stringResource(R.string.trash_title),
            subtitle = stringResource(R.string.trash_subtitle_count, uiState.items.size),
            initialExpanded = true,
            collapsedHeight = 60.dp,
            expandedHeight = 172.dp,
            trailingActions = {
                if (uiState.items.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showEmptyConfirm = true
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.trash_empty_action),
                            style = typography.pillButtonLabel,
                            color = colors.danger
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { contentModifier ->
            if (uiState.items.isEmpty()) {
                Box(
                    modifier = contentModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OneUiIcon(
                            iconRes = OneUiIcons.Trash,
                            contentDescription = null,
                            tint = colors.textDisabled,
                            size = 42.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.trash_empty_state),
                            style = typography.listItemTitle,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 188.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = contentModifier.fillMaxSize()
                ) {
                    items(
                        items = uiState.items,
                        key = { it.entry.id }
                    ) { item ->
                        TrashedNoteCard(
                            model = item,
                            onRestore = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.restoreEntry(item.entry, onRestoredEntry)
                            },
                            onDeleteForever = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.deletePermanently(item.entry)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEmptyConfirm) {
        OneUiBottomDialog(onDismissRequest = { showEmptyConfirm = false }) {
            Text(
                text = stringResource(R.string.trash_empty_confirm_title),
                style = typography.collapsedBarTitle,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.trash_empty_confirm_message),
                style = typography.listItemSummary,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(colors.sidebarGlass)
                        .clickable(role = Role.Button, onClick = { showEmptyConfirm = false }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = typography.pillButtonLabel,
                        color = colors.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(colors.danger)
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                showEmptyConfirm = false
                                viewModel.emptyTrash()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.trash_empty_action),
                        style = typography.pillButtonLabel,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TrashedNoteCard(
    model: TrashedEntryCardModel,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = OneUiShapes.PreviewCard,
            color = colors.settingsCardGroupBg,
            border = BorderStroke(1.dp, colors.settingsItemDivider),
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (model.entry.isLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OneUiIcon(
                            iconRes = OneUiIcons.Lock,
                            contentDescription = stringResource(R.string.locked_entry_title),
                            tint = colors.textSecondary,
                            size = 28.dp
                        )
                    }
                } else {
                    TrashVectorThumbnail(
                        strokes = model.strokes,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                }

                // Bottom action overlay inside card
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(colors.floatingTopCapsuleGlass)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onRestore,
                        modifier = Modifier.size(48.dp)
                    ) {
                        OneUiIcon(
                            iconRes = OneUiIcons.Restore,
                            contentDescription = stringResource(R.string.trash_restore),
                            tint = colors.accentSummaryText,
                            size = 20.dp
                        )
                    }
                    IconButton(
                        onClick = onDeleteForever,
                        modifier = Modifier.size(48.dp)
                    ) {
                        OneUiIcon(
                            iconRes = OneUiIcons.Trash,
                            contentDescription = stringResource(R.string.trash_delete_forever),
                            tint = colors.danger,
                            size = 19.dp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = model.entry.date.format(dateFormatter).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(locale) else it.toString()
            },
            style = typography.listItemTitleSelected,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (model.journalName.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(model.journalColorArgb))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = model.journalName,
                    style = typography.listItemSummary,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TrashVectorThumbnail(
    strokes: List<Stroke>,
    modifier: Modifier = Modifier
) {
    val colors = OneUiTheme.colors
    Canvas(modifier = modifier) {
        val lineStep = size.height / 5f
        var y = lineStep
        while (y < size.height) {
            drawLine(
                color = colors.ruledLine,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += lineStep
        }

        if (strokes.isEmpty()) return@Canvas

        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (s in strokes) {
            if (s.points.isEmpty()) continue
            if (s.minX < minX) minX = s.minX
            if (s.maxX > maxX) maxX = s.maxX
            if (s.minY < minY) minY = s.minY
            if (s.maxY > maxY) maxY = s.maxY
        }
        if (minX > maxX || minY > maxY) return@Canvas

        val cw = max(maxX - minX, 120f)
        val ch = max(maxY - minY, 80f)
        val scale = min(size.width / cw, size.height / ch)
        val ox = (size.width - cw * scale) * 0.5f - minX * scale
        val oy = (size.height - ch * scale) * 0.5f - minY * scale

        for (stroke in strokes) {
            if (stroke.points.isEmpty() || stroke.tool == SpenTool.ERASER) continue
            val inkColor = Color(StrokeRenderer.resolveDisplayColor(stroke.color, colors.isDark, true))
            val alpha = when (stroke.tool) {
                SpenTool.HIGHLIGHTER -> 0.36f
                SpenTool.PENCIL -> 0.78f
                else -> 1f
            }
            val wPx = max(stroke.baseWidth * scale * if (stroke.tool == SpenTool.HIGHLIGHTER) 2.2f else 1f, 1.3f)
            if (stroke.points.size == 1) {
                val p = stroke.points[0]
                drawCircle(
                    color = inkColor.copy(alpha = alpha),
                    radius = wPx * 0.5f,
                    center = Offset(p.x * scale + ox, p.y * scale + oy)
                )
            } else {
                val path = Path().apply {
                    val f = stroke.points[0]
                    moveTo(f.x * scale + ox, f.y * scale + oy)
                    val step = max(1, stroke.points.size / 40)
                    var i = step
                    while (i < stroke.points.size) {
                        val pt = stroke.points[i]
                        lineTo(pt.x * scale + ox, pt.y * scale + oy)
                        i += step
                    }
                    val last = stroke.points.last()
                    lineTo(last.x * scale + ox, last.y * scale + oy)
                }
                drawPath(
                    path = path,
                    color = inkColor.copy(alpha = alpha),
                    style = ComposeStroke(width = wPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
