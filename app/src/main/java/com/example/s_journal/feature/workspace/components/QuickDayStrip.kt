package com.example.s_journal.feature.workspace.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.s_journal.core.designsystem.theme.OneUiShapes
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Vertical 5-day Quick-Day Strip (`3, 4, [5], 6, 7`) matching the bottom portrait sketch
 * in `S Journal_261205_173749.jpg`. Fits inside the 68dp Slim Rail for 1-tap day switching.
 */
@Composable
fun QuickDayStrip(
    today: LocalDate,
    selectedDate: LocalDate,
    datesWithEntries: Set<LocalDate>,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography

    val days = remember(selectedDate) {
        (-2L..2L).map { selectedDate.plusDays(it) }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        days.forEach { date ->
            val isSelected = date == selectedDate
            val isToday = date == today
            val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY
            val hasEntry = datesWithEntries.contains(date)

            val bgColor = if (isSelected) colors.railIconActivePill else colors.sidebarGlass.copy(alpha = 0f)
            val textColor = when {
                isSelected -> colors.railIconActiveTint
                isToday -> colors.accentSummaryText
                isSunday -> colors.calendarSundayRed
                else -> colors.textPrimary
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(OneUiShapes.RailActivePill)
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDateSelected(date)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .size(width = 40.dp, height = 38.dp)
                        .clip(OneUiShapes.QuickDayBadge)
                        .background(bgColor),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = if (isSelected || isToday) {
                            typography.calendarDayNumberToday
                        } else {
                            typography.calendarDayNumber
                        },
                        color = textColor
                    )
                    if (hasEntry) {
                        Spacer(modifier = Modifier.height(1.5.dp))
                        Box(
                            modifier = Modifier
                                .size(3.5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) colors.accentPrimary else colors.textPrimary
                                )
                        )
                    }
                }
            }
        }
    }
}
