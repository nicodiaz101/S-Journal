package com.example.s_journal.core.designsystem.icon

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.s_journal.R
import com.example.s_journal.core.ink.model.SpenTool

object OneUiIcons {
    val Drawer = R.drawable.ic_oui_drawer
    val Settings = R.drawable.ic_oui_settings
    val JournalOutline = R.drawable.ic_oui_journal_outline
    val JournalFilled = R.drawable.ic_oui_journal_filled
    val Trash = R.drawable.ic_oui_trash
    val ChevronLeft = R.drawable.ic_oui_chevron_left
    val ChevronRight = R.drawable.ic_oui_chevron_right
    val MoreVert = R.drawable.ic_oui_more_vert
    val Add = R.drawable.ic_oui_add
    val Check = R.drawable.ic_oui_check
    val Lock = R.drawable.ic_oui_lock
    val LockOpen = R.drawable.ic_oui_lock_open
    val ReadingMode = R.drawable.ic_oui_reading_mode
    val EditMode = R.drawable.ic_oui_edit_mode
    val Fullscreen = R.drawable.ic_oui_fullscreen
    val FullscreenExit = R.drawable.ic_oui_fullscreen_exit
    val Pen = R.drawable.ic_oui_pen
    val PenAccent = R.drawable.ic_oui_pen_accent
    val Pencil = R.drawable.ic_oui_pencil
    val Highlighter = R.drawable.ic_oui_highlighter
    val HighlighterNib = R.drawable.ic_oui_highlighter_nib
    val Eraser = R.drawable.ic_oui_eraser
    val Undo = R.drawable.ic_oui_undo
    val Redo = R.drawable.ic_oui_redo
    val PageTemplate = R.drawable.ic_oui_page_template
    val Restore = R.drawable.ic_oui_restore
}

@Composable
fun OneUiIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 22.dp
) {
    Icon(
        painter = painterResource(id = iconRes),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun OneUiToolIcon(
    tool: SpenTool,
    contentDescription: String?,
    tint: Color,
    inkAccentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        when (tool) {
            SpenTool.PEN -> {
                Icon(
                    painter = painterResource(id = OneUiIcons.Pen),
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(size)
                )
                Icon(
                    painter = painterResource(id = OneUiIcons.PenAccent),
                    contentDescription = null,
                    tint = inkAccentColor,
                    modifier = Modifier.size(size)
                )
            }
            SpenTool.PENCIL -> {
                Icon(
                    painter = painterResource(id = OneUiIcons.Pencil),
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(size)
                )
            }
            SpenTool.HIGHLIGHTER -> {
                Icon(
                    painter = painterResource(id = OneUiIcons.HighlighterNib),
                    contentDescription = null,
                    tint = inkAccentColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(size)
                )
                Icon(
                    painter = painterResource(id = OneUiIcons.Highlighter),
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(size)
                )
            }
            SpenTool.ERASER -> {
                Icon(
                    painter = painterResource(id = OneUiIcons.Eraser),
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(size)
                )
            }
        }
    }
}
