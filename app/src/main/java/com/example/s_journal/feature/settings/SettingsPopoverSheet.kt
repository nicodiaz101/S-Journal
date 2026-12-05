package com.example.s_journal.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.s_journal.R
import com.example.s_journal.core.designsystem.component.OneUiBottomDialog
import com.example.s_journal.core.designsystem.component.OneUiCollapsingHeaderContainer
import com.example.s_journal.core.designsystem.component.OneUiSectionSubheader
import com.example.s_journal.core.designsystem.component.OneUiSettingsActionRow
import com.example.s_journal.core.designsystem.component.OneUiSettingsDivider
import com.example.s_journal.core.designsystem.component.OneUiSettingsGroupCard
import com.example.s_journal.core.designsystem.component.OneUiSettingsSwitchRow
import com.example.s_journal.core.designsystem.icon.OneUiIcon
import com.example.s_journal.core.designsystem.icon.OneUiIcons
import com.example.s_journal.core.designsystem.theme.OneUiShapes
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.domain.model.AppThemeMode
import com.example.s_journal.domain.model.FirstDayOfWeekPref
import com.example.s_journal.domain.model.UserPreferences
import com.example.s_journal.system.spen.SpenSystemIntents

private enum class SettingsPickerDialog {
    TEMPLATE,
    THEME,
    FIRST_DAY
}

/**
 * Exact 1:1 Samsung One UI 9 Settings Floating Window (`175617_Samsung Notes.jpg`):
 * - Tablet (`isTablet == true`): 392dp floating window anchored top-left over the sidebar,
 *   #010101 window background, 1dp #3D3D3D border, 28dp squircle corners, #171719 group cards,
 *   #5F8FF5 active summaries, #377AFF OneUiSwitch.
 * - Phone (`isTablet == false`): Fullscreen One UI settings page with Pull-Down CollapsingHeader.
 */
@Composable
fun SettingsPopoverSheet(
    isTablet: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography
    var activePicker by remember { mutableStateOf<SettingsPickerDialog?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (isTablet) Modifier.background(colors.scrim) else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismissRequest
            )
    ) {
        if (isTablet) {
            Surface(
                shape = OneUiShapes.SettingsPopoverWindow,
                color = colors.popoverWindowBg,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, colors.popoverWindowBorder),
                modifier = Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = 10.dp, top = 10.dp, bottom = 14.dp)
                    .width(400.dp)
                    .heightIn(max = 680.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = typography.collapsedBarTitle,
                            color = colors.textPrimary
                        )
                    }

                    SettingsBodyList(
                        prefs = prefs,
                        onOpenTemplatePicker = { activePicker = SettingsPickerDialog.TEMPLATE },
                        onOpenThemePicker = { activePicker = SettingsPickerDialog.THEME },
                        onOpenFirstDayPicker = { activePicker = SettingsPickerDialog.FIRST_DAY },
                        onSpenOnlyChange = viewModel::setSpenOnlyMode,
                        onAdaptDarkInkChange = viewModel::setAdaptDarkInk,
                        onAutoSaveChange = viewModel::setAutoSave,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        } else {
            Surface(
                color = colors.windowBackground,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                OneUiCollapsingHeaderContainer(
                    title = stringResource(R.string.settings_title),
                    initialExpanded = true,
                    collapsedHeight = 56.dp,
                    expandedHeight = 160.dp,
                    leadingAction = {
                        IconButton(
                            onClick = onDismissRequest,
                            modifier = Modifier.size(48.dp)
                        ) {
                            OneUiIcon(
                                iconRes = OneUiIcons.ChevronLeft,
                                contentDescription = stringResource(R.string.action_back),
                                tint = colors.textPrimary,
                                size = 22.dp
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) { scrollModifier ->
                    SettingsBodyList(
                        prefs = prefs,
                        onOpenTemplatePicker = { activePicker = SettingsPickerDialog.TEMPLATE },
                        onOpenThemePicker = { activePicker = SettingsPickerDialog.THEME },
                        onOpenFirstDayPicker = { activePicker = SettingsPickerDialog.FIRST_DAY },
                        onSpenOnlyChange = viewModel::setSpenOnlyMode,
                        onAdaptDarkInkChange = viewModel::setAdaptDarkInk,
                        onAutoSaveChange = viewModel::setAutoSave,
                        modifier = scrollModifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }
    }

    // One UI Bottom Option Picker Dialogs
    when (activePicker) {
        SettingsPickerDialog.TEMPLATE -> {
            OptionPickerBottomDialog(
                title = stringResource(R.string.settings_default_page_style),
                options = PageTemplate.entries.map { it to templateLabel(it) },
                selected = prefs.defaultTemplate,
                onSelect = {
                    viewModel.setDefaultTemplate(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }
        SettingsPickerDialog.THEME -> {
            OptionPickerBottomDialog(
                title = stringResource(R.string.settings_app_theme),
                options = AppThemeMode.entries.map { it to themeLabel(it) },
                selected = prefs.appTheme,
                onSelect = {
                    viewModel.setAppTheme(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }
        SettingsPickerDialog.FIRST_DAY -> {
            OptionPickerBottomDialog(
                title = stringResource(R.string.settings_first_day),
                options = FirstDayOfWeekPref.entries.map { it to firstDayLabel(it) },
                selected = prefs.firstDayOfWeek,
                onSelect = {
                    viewModel.setFirstDayOfWeek(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }
        null -> Unit
    }
}

@Composable
private fun SettingsBodyList(
    prefs: UserPreferences,
    onOpenTemplatePicker: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onOpenFirstDayPicker: () -> Unit,
    onSpenOnlyChange: (Boolean) -> Unit,
    onAdaptDarkInkChange: (Boolean) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = OneUiTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        // Section 1: Writing & S Pen
        OneUiSectionSubheader(title = stringResource(R.string.settings_section_writing))
        OneUiSettingsGroupCard {
            OneUiSettingsActionRow(
                title = stringResource(R.string.settings_default_page_style),
                summary = templateLabel(prefs.defaultTemplate),
                onClick = onOpenTemplatePicker
            )
            OneUiSettingsDivider()
            OneUiSettingsSwitchRow(
                title = stringResource(R.string.settings_spen_only_title),
                summary = stringResource(R.string.settings_spen_only_summary),
                checked = prefs.spenOnlyMode,
                onCheckedChange = onSpenOnlyChange
            )
            OneUiSettingsDivider()
            OneUiSettingsSwitchRow(
                title = stringResource(R.string.settings_adapt_ink_title),
                summary = stringResource(R.string.settings_adapt_ink_summary),
                checked = prefs.adaptDarkInk,
                onCheckedChange = onAdaptDarkInkChange
            )
            OneUiSettingsDivider()
            OneUiSettingsSwitchRow(
                title = stringResource(R.string.settings_auto_save_title),
                checked = prefs.autoSave,
                onCheckedChange = onAutoSaveChange
            )
            OneUiSettingsDivider()
            OneUiSettingsActionRow(
                title = stringResource(R.string.settings_spen_system_title),
                summary = stringResource(R.string.settings_spen_system_summary),
                summaryColor = colors.textSecondary,
                onClick = { SpenSystemIntents.openSamsungSpenSettings(context) }
            )
        }

        // Section 2: General
        OneUiSectionSubheader(title = stringResource(R.string.settings_section_general))
        OneUiSettingsGroupCard {
            OneUiSettingsActionRow(
                title = stringResource(R.string.settings_app_theme),
                summary = themeLabel(prefs.appTheme),
                onClick = onOpenThemePicker
            )
            OneUiSettingsDivider()
            OneUiSettingsActionRow(
                title = stringResource(R.string.settings_first_day),
                summary = firstDayLabel(prefs.firstDayOfWeek),
                onClick = onOpenFirstDayPicker
            )
        }

        // Section 3: Data & Privacy
        OneUiSectionSubheader(title = stringResource(R.string.settings_section_privacy))
        OneUiSettingsGroupCard {
            OneUiSettingsActionRow(
                title = stringResource(R.string.settings_trash_retention_title),
                summary = stringResource(R.string.settings_trash_retention_summary),
                summaryColor = colors.textSecondary,
                onClick = {}
            )
            OneUiSettingsDivider()
            OneUiSettingsActionRow(
                title = stringResource(R.string.settings_about_title),
                summary = stringResource(R.string.settings_about_summary),
                summaryColor = colors.textSecondary,
                onClick = {}
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun <T> OptionPickerBottomDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography
    val haptic = LocalHapticFeedback.current

    OneUiBottomDialog(onDismissRequest = onDismiss) {
        Text(
            text = title,
            style = typography.collapsedBarTitle,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))

        options.forEachIndexed { idx, (value, label) ->
            val isSelected = value == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(
                        role = Role.RadioButton,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(value)
                        }
                    )
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = if (isSelected) typography.listItemTitleSelected else typography.listItemTitle,
                    color = if (isSelected) colors.accentSummaryText else colors.textPrimary
                )
                if (isSelected) {
                    OneUiIcon(
                        iconRes = OneUiIcons.Check,
                        contentDescription = null,
                        tint = colors.accentSummaryText,
                        size = 20.dp
                    )
                }
            }
            if (idx < options.lastIndex) {
                OneUiSettingsDivider()
            }
        }
    }
}

@Composable
private fun templateLabel(template: PageTemplate): String = when (template) {
    PageTemplate.RULED -> stringResource(R.string.template_ruled)
    PageTemplate.GRID -> stringResource(R.string.template_grid)
    PageTemplate.DOTTED -> stringResource(R.string.template_dotted)
    PageTemplate.BLANK -> stringResource(R.string.template_blank)
}

@Composable
private fun themeLabel(mode: AppThemeMode): String = when (mode) {
    AppThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    AppThemeMode.LIGHT -> stringResource(R.string.theme_light)
    AppThemeMode.DARK -> stringResource(R.string.theme_dark)
}

@Composable
private fun firstDayLabel(pref: FirstDayOfWeekPref): String = when (pref) {
    FirstDayOfWeekPref.SYSTEM -> stringResource(R.string.week_start_system)
    FirstDayOfWeekPref.MONDAY -> stringResource(R.string.week_start_monday)
    FirstDayOfWeekPref.SUNDAY -> stringResource(R.string.week_start_sunday)
}
