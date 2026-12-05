package com.example.s_journal.feature.workspace.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.s_journal.R
import com.example.s_journal.core.designsystem.icon.OneUiIcon
import com.example.s_journal.core.designsystem.icon.OneUiIcons
import com.example.s_journal.core.designsystem.theme.AnimationTokens
import com.example.s_journal.core.designsystem.theme.OneUiShapes
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import com.example.s_journal.domain.model.FirstDayOfWeekPref
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Minimalist embedded month calendar directly inside the Samsung One UI 9 Sidebar
 * (no nested white/dark inner card; clean grid matching 174042_Calendar + S Journal sketch).
 */
@Composable
fun EmbeddedMonthCalendar(
    today: LocalDate,
    currentMonth: YearMonth,
    selectedDate: LocalDate,
    datesWithEntries: Set<LocalDate>,
    firstDayOfWeekPref: FirstDayOfWeekPref,
    onDateSelected: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault()
) {
    val haptic = LocalHapticFeedback.current
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography

    val firstDayOfWeek = remember(firstDayOfWeekPref, locale) {
        when (firstDayOfWeekPref) {
            FirstDayOfWeekPref.MONDAY -> DayOfWeek.MONDAY
            FirstDayOfWeekPref.SUNDAY -> DayOfWeek.SUNDAY
            FirstDayOfWeekPref.SYSTEM -> WeekFields.of(locale).firstDayOfWeek
        }
    }

    val daysOfWeek = remember(firstDayOfWeek) {
        (0L..6L).map { firstDayOfWeek.plus(it) }
    }

    val monthTitleFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    }

    var totalDragX by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .pointerInput(currentMonth) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (totalDragX < -52f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNextMonth()
                        } else if (totalDragX > 52f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPreviousMonth()
                        }
                        totalDragX = 0f
                    },
                    onDragCancel = { totalDragX = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        totalDragX += dragAmount
                    }
                )
            }
    ) {
        // Month + Year header with compact chevrons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 0.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = currentMonth.atDay(1).format(monthTitleFormatter).replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(locale) else it.toString()
                },
                style = typography.calendarMonthTitle,
                color = colors.textPrimary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPreviousMonth()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    OneUiIcon(
                        iconRes = OneUiIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.calendar_previous_month),
                        tint = colors.textSecondary,
                        size = 16.dp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNextMonth()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    OneUiIcon(
                        iconRes = OneUiIcons.ChevronRight,
                        contentDescription = stringResource(R.string.calendar_next_month),
                        tint = colors.textSecondary,
                        size = 16.dp
                    )
                }
            }
        }

        // Weekday letters (Sundays highlighted in Samsung Calendar red #E65A5A)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            daysOfWeek.forEach { dayOfWeek ->
                val dayChar = dayOfWeek.getDisplayName(TextStyle.NARROW, locale).uppercase(locale)
                Text(
                    text = dayChar,
                    style = typography.calendarWeekdayLabel,
                    color = if (dayOfWeek == DayOfWeek.SUNDAY) {
                        colors.calendarSundayRed
                    } else {
                        colors.textSecondary
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AnimatedContent(
            targetState = currentMonth,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally(AnimationTokens.panelSpring()) { it / 2 } +
                        fadeIn(AnimationTokens.visibilitySpring())).togetherWith(
                        slideOutHorizontally(AnimationTokens.panelSpring()) { -it / 2 } +
                            fadeOut(AnimationTokens.visibilitySpring())
                    )
                } else {
                    (slideInHorizontally(AnimationTokens.panelSpring()) { -it / 2 } +
                        fadeIn(AnimationTokens.visibilitySpring())).togetherWith(
                        slideOutHorizontally(AnimationTokens.panelSpring()) { it / 2 } +
                            fadeOut(AnimationTokens.visibilitySpring())
                    )
                }
            },
            label = "EmbeddedMonthTransition"
        ) { targetMonth ->
            val days = remember(targetMonth, firstDayOfWeek) {
                calculateCalendarDays(targetMonth, firstDayOfWeek)
            }
            val weeks = remember(days) { days.chunked(7) }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        week.forEach { date ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                OneUiDayCell(
                                    date = date,
                                    isToday = date == today,
                                    isSelected = date == selectedDate,
                                    isCurrentMonth = date.year == targetMonth.year && date.monthValue == targetMonth.monthValue,
                                    hasEntry = datesWithEntries.contains(date),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDateSelected(date)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OneUiDayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    isCurrentMonth: Boolean,
    hasEntry: Boolean,
    onClick: () -> Unit
) {
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography
    val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY

    val numberColor = when {
        isToday -> colors.calendarTodayBadgeText
        !isCurrentMonth -> colors.textDisabled
        isSunday -> colors.calendarSundayRed
        else -> colors.textPrimary
    }

    val cellModifier = Modifier
        .size(width = 34.dp, height = 32.dp)
        .clip(OneUiShapes.CalendarDayPill)
        .then(
            when {
                isToday -> Modifier.background(colors.calendarTodayBadgeBg)
                isSelected -> Modifier
                    .background(colors.sidebarItemActive)
                    .border(1.25.dp, colors.calendarSelectedBorder, OneUiShapes.CalendarDayPill)
                else -> Modifier
            }
        )

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(OneUiShapes.CalendarDayPill)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = cellModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = if (isToday) typography.calendarDayNumberToday else typography.calendarDayNumber,
                color = numberColor
            )
            if (hasEntry) {
                Spacer(modifier = Modifier.height(1.5.dp))
                Box(
                    modifier = Modifier
                        .size(3.5.dp)
                        .clip(CircleShape)
                        .background(
                            if (isToday) colors.accentPrimary else colors.textPrimary
                        )
                )
            }
        }
    }
}

private fun calculateCalendarDays(yearMonth: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate> {
    val firstOfMonth = yearMonth.atDay(1)
    val lastOfMonth = yearMonth.atEndOfMonth()
    val leadingCount = (firstOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val days = ArrayList<LocalDate>(42)

    val prevMonth = yearMonth.minusMonths(1)
    val prevLastDay = prevMonth.atEndOfMonth().dayOfMonth
    for (i in (prevLastDay - leadingCount + 1)..prevLastDay) {
        days.add(prevMonth.atDay(i))
    }

    for (d in 1..lastOfMonth.dayOfMonth) {
        days.add(yearMonth.atDay(d))
    }

    val trailingCount = (7 - (days.size % 7)) % 7
    val nextMonth = yearMonth.plusMonths(1)
    for (d in 1..trailingCount) {
        days.add(nextMonth.atDay(d))
    }
    return days
}
