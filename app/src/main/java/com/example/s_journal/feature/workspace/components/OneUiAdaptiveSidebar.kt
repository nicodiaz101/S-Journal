package com.example.s_journal.feature.workspace.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.s_journal.R
import com.example.s_journal.core.designsystem.component.OneUiCollapsingHeaderContainer
import com.example.s_journal.core.designsystem.component.OneUiDottedDivider
import com.example.s_journal.core.designsystem.component.OneUiGlassSurface
import com.example.s_journal.core.designsystem.icon.OneUiIcon
import com.example.s_journal.core.designsystem.icon.OneUiIcons
import com.example.s_journal.core.designsystem.theme.OneUiShapes
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import com.example.s_journal.domain.model.FirstDayOfWeekPref
import com.example.s_journal.domain.model.Journal
import dev.chrisbanes.haze.HazeState
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Floating Samsung One UI 9 Sidebar Capsule (`296.dp` expanded / `68.dp` Slim Rail) with `10.dp`
 * outer margin on all sides and `26.dp` squircle corners (exact replica of `173857`, `173902`, `173914`).
 */
@Composable
fun OneUiExpandedSidebarCapsule(
    today: LocalDate,
    currentMonth: YearMonth,
    selectedDate: LocalDate,
    selectedDateHasEntry: Boolean,
    datesWithEntries: Set<LocalDate>,
    firstDayOfWeekPref: FirstDayOfWeekPref,
    journals: List<Journal>,
    activeJournalId: String,
    isTrashSelected: Boolean,
    trashCount: Int,
    onToggleDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectTrash: () -> Unit,
    onSelectJournal: (String) -> Unit,
    onManageJournalsClick: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography
    val haptic = LocalHapticFeedback.current
    val locale = Locale.getDefault()
    val dateSubtitleFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEE, MMM d", locale)
    }

    val headerTitle = when {
        selectedDate == today && !selectedDateHasEntry -> stringResource(R.string.sidebar_no_posts_today)
        selectedDate == today -> stringResource(R.string.calendar_today)
        else -> selectedDate.format(dateSubtitleFormatter).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
    }
    val headerSubtitle = if (selectedDate == today) {
        selectedDate.format(dateSubtitleFormatter).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
    } else if (!selectedDateHasEntry) {
        stringResource(R.string.sidebar_no_posts_date)
    } else {
        null
    }

    OneUiGlassSurface(
        shape = OneUiShapes.SidebarCapsule,
        backgroundColor = if (hazeState != null) colors.sidebarGlass else colors.sidebarDockedBg,
        hazeState = hazeState,
        borderWidth = 0.75.dp,
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(10.dp)
            .width(296.dp)
            .fillMaxHeight()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            OneUiCollapsingHeaderContainer(
                title = headerTitle,
                subtitle = headerSubtitle,
                initialExpanded = true,
                collapsedHeight = 60.dp,
                expandedHeight = 144.dp,
                expandedTitleStyle = typography.sidebarViewingTitle,
                topBarTopPadding = 6.dp,
                topBarHorizontalPadding = 10.dp,
                leadingAction = {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleDrawer()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        OneUiIcon(
                            iconRes = OneUiIcons.Drawer,
                            contentDescription = stringResource(R.string.cd_toggle_sidebar),
                            tint = colors.textPrimary,
                            size = 21.dp
                        )
                    }
                },
                trailingActions = {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenSettings()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        OneUiIcon(
                            iconRes = OneUiIcons.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = colors.textPrimary,
                            size = 22.dp
                        )
                    }
                },
                modifier = Modifier.weight(1f)
            ) { contentModifier ->
                Column(
                    modifier = contentModifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp)
                ) {
                    EmbeddedMonthCalendar(
                        today = today,
                        currentMonth = currentMonth,
                        selectedDate = selectedDate,
                        datesWithEntries = datesWithEntries,
                        firstDayOfWeekPref = firstDayOfWeekPref,
                        onDateSelected = onDateSelected,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth
                    )

                    OneUiDottedDivider(horizontalPadding = 20.dp, verticalPadding = 10.dp)

                    // Trash Row (matching Samsung Notes 173857)
                    SidebarNavRow(
                        iconRes = OneUiIcons.Trash,
                        iconTint = colors.textSecondary,
                        label = stringResource(R.string.sidebar_trash),
                        count = trashCount,
                        isSelected = isTrashSelected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTrash()
                        }
                    )

                    OneUiDottedDivider(horizontalPadding = 20.dp, verticalPadding = 10.dp)

                    // Journals List (`Default journal`, `Job`, etc.)
                    journals.forEach { journal ->
                        val isSelected = !isTrashSelected && journal.id == activeJournalId
                        SidebarNavRow(
                            iconRes = if (isSelected) OneUiIcons.JournalFilled else OneUiIcons.JournalOutline,
                            iconTint = Color(journal.colorArgb),
                            label = journal.name,
                            count = journal.activeEntryCount,
                            isSelected = isSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectJournal(journal.id)
                            }
                        )
                    }
                }
            }

            // Grounded Bottom Pill CTA (`Manage journals`, exact match to `Manage folders` in 173914)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 44.dp, vertical = 0.dp)
                    .padding(top = 12.dp, bottom = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 42.dp)
                        .clip(CircleShape)
                        .background(colors.sidebarManagePill)
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onManageJournalsClick()
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.sidebar_manage_journals),
                        style = typography.pillButtonLabel,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun OneUiSlimRailCapsule(
    today: LocalDate,
    selectedDate: LocalDate,
    datesWithEntries: Set<LocalDate>,
    journals: List<Journal>,
    activeJournalId: String,
    isTrashSelected: Boolean,
    onToggleDrawer: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onSelectTrash: () -> Unit,
    onSelectJournal: (String) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val colors = OneUiTheme.colors
    val haptic = LocalHapticFeedback.current

    OneUiGlassSurface(
        shape = OneUiShapes.SidebarCapsule,
        backgroundColor = if (hazeState != null) colors.sidebarGlass else colors.sidebarDockedBg,
        hazeState = hazeState,
        borderWidth = 0.75.dp,
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(10.dp)
            .width(68.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleDrawer()
                },
                modifier = Modifier.size(48.dp)
            ) {
                OneUiIcon(
                    iconRes = OneUiIcons.Drawer,
                    contentDescription = stringResource(R.string.cd_toggle_sidebar),
                    tint = colors.textPrimary,
                    size = 21.dp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                QuickDayStrip(
                    today = today,
                    selectedDate = selectedDate,
                    datesWithEntries = datesWithEntries,
                    onDateSelected = onDateSelected
                )

                OneUiDottedDivider(horizontalPadding = 12.dp, verticalPadding = 10.dp)

                // Trash icon in rail
                SlimRailIconTile(
                    iconRes = OneUiIcons.Trash,
                    iconTint = if (isTrashSelected) colors.railIconActiveTint else colors.textSecondary,
                    isSelected = isTrashSelected,
                    contentDescription = stringResource(R.string.sidebar_trash),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTrash()
                    }
                )

                OneUiDottedDivider(horizontalPadding = 12.dp, verticalPadding = 10.dp)

                // Journal icons in rail
                journals.forEach { journal ->
                    val isSelected = !isTrashSelected && journal.id == activeJournalId
                    SlimRailIconTile(
                        iconRes = if (isSelected) OneUiIcons.JournalFilled else OneUiIcons.JournalOutline,
                        iconTint = if (isSelected) colors.railIconActiveTint else Color(journal.colorArgb),
                        isSelected = isSelected,
                        contentDescription = journal.name,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectJournal(journal.id)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun SidebarNavRow(
    iconRes: Int,
    iconTint: Color,
    label: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .defaultMinSize(minHeight = 48.dp)
            .clip(OneUiShapes.SidebarItemActive)
            .background(if (isSelected) colors.sidebarItemActive else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OneUiIcon(
            iconRes = iconRes,
            contentDescription = null,
            tint = iconTint,
            size = 22.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = if (isSelected) typography.listItemTitleSelected else typography.listItemTitle,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (count > 0) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = count.toString(),
                style = typography.countBadge,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun SlimRailIconTile(
    iconRes: Int,
    iconTint: Color,
    isSelected: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = OneUiTheme.colors

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(OneUiShapes.RailActivePill)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 38.dp)
                .clip(OneUiShapes.RailActivePill)
                .background(if (isSelected) colors.railIconActivePill else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            OneUiIcon(
                iconRes = iconRes,
                contentDescription = contentDescription,
                tint = iconTint,
                size = 21.dp
            )
        }
    }
}
