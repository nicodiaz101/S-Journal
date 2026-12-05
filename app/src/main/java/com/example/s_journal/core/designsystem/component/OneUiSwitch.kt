package com.example.s_journal.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.s_journal.core.designsystem.theme.AnimationTokens
import com.example.s_journal.core.designsystem.theme.OneUiTheme

/**
 * Authentic Samsung One UI 9 Switch (from 175617_Samsung Notes.jpg):
 * Compact 36dp x 20dp capsule track with zero border, vibrant #377AFF active fill,
 * and crisp circular thumb, wrapped in a 48dp accessible tap zone.
 */
@Composable
fun OneUiSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val colors = OneUiTheme.colors

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.switchOffTrack.copy(alpha = 0.45f)
            checked -> colors.accentPrimary
            else -> colors.switchOffTrack
        },
        animationSpec = AnimationTokens.snappySpring(),
        label = "OneUiSwitchTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.switchOnThumb else colors.switchOffThumb,
        animationSpec = AnimationTokens.snappySpring(),
        label = "OneUiSwitchThumb"
    )
    val thumbOffsetX by animateDpAsState(
        targetValue = if (checked) 18.dp else 0.dp,
        animationSpec = AnimationTokens.snappySpring(),
        label = "OneUiSwitchOffset"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 22.dp)
                .clip(CircleShape)
                .background(trackColor)
                .padding(2.5.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffsetX)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
