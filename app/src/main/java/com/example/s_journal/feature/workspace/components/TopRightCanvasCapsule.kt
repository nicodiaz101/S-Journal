package com.example.s_journal.feature.workspace.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.s_journal.R
import com.example.s_journal.core.designsystem.component.OneUiGlassSurface
import com.example.s_journal.core.designsystem.icon.OneUiIcon
import com.example.s_journal.core.designsystem.icon.OneUiIcons
import com.example.s_journal.core.designsystem.theme.OneUiShapes
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import dev.chrisbanes.haze.HazeState

/**
 * Floating top-right glass capsule matching Gallery (`173931_Gallery.jpg`) + Samsung Notes
 * (`173844`) top-right actions: Biometric Entry Lock, Reading Mode toggle, and Fullscreen toggle.
 */
@Composable
fun TopRightCanvasCapsule(
    isLocked: Boolean,
    isReadOnly: Boolean,
    isFullscreen: Boolean,
    onToggleLock: () -> Unit,
    onToggleReadOnly: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val colors = OneUiTheme.colors
    val haptic = LocalHapticFeedback.current

    OneUiGlassSurface(
        shape = OneUiShapes.FloatingGlassPill,
        backgroundColor = colors.floatingTopCapsuleGlass,
        contentAlignment = Alignment.Center,
        hazeState = hazeState,
        borderWidth = 0.75.dp,
        modifier = modifier.height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleLock()
                },
                modifier = Modifier.size(48.dp)
            ) {
                OneUiIcon(
                    iconRes = if (isLocked) OneUiIcons.Lock else OneUiIcons.LockOpen,
                    contentDescription = stringResource(
                        if (isLocked) R.string.cd_unlock_entry else R.string.cd_lock_entry
                    ),
                    tint = if (isLocked) colors.accentSummaryText else colors.textPrimary,
                    size = 21.dp
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleReadOnly()
                },
                modifier = Modifier.size(48.dp)
            ) {
                OneUiIcon(
                    iconRes = if (isReadOnly) OneUiIcons.EditMode else OneUiIcons.ReadingMode,
                    contentDescription = stringResource(
                        if (isReadOnly) R.string.canvas_exit_reading_mode else R.string.canvas_enter_reading_mode
                    ),
                    tint = if (isReadOnly) colors.accentSummaryText else colors.textPrimary,
                    size = 21.dp
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleFullscreen()
                },
                modifier = Modifier.size(48.dp)
            ) {
                OneUiIcon(
                    iconRes = if (isFullscreen) OneUiIcons.FullscreenExit else OneUiIcons.Fullscreen,
                    contentDescription = stringResource(
                        if (isFullscreen) R.string.fullscreen_exit else R.string.fullscreen_enter
                    ),
                    tint = colors.textPrimary,
                    size = 21.dp
                )
            }
        }
    }
}
