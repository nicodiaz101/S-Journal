package com.example.s_journal.feature.journals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.s_journal.R
import com.example.s_journal.core.designsystem.component.OneUiBottomDialog
import com.example.s_journal.core.designsystem.component.OneUiSettingsDivider
import com.example.s_journal.core.designsystem.icon.OneUiIcon
import com.example.s_journal.core.designsystem.icon.OneUiIcons
import com.example.s_journal.core.designsystem.theme.OneUiPalette
import com.example.s_journal.core.designsystem.theme.OneUiShapes
import com.example.s_journal.core.designsystem.theme.OneUiTheme
import com.example.s_journal.domain.model.Journal

@Composable
fun ManageJournalsDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ManageJournalsViewModel = hiltViewModel()
) {
    val journals by viewModel.journals.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography

    var editingJournal by remember { mutableStateOf<Journal?>(null) }
    var isCreating by remember { mutableStateOf(false) }

    OneUiBottomDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier
    ) {
        if (isCreating || editingJournal != null) {
            val initialName = editingJournal?.name.orEmpty()
            val initialColor = editingJournal?.colorArgb ?: OneUiPalette.JournalFolderPalette.first().toArgb()
            var draftName by remember(editingJournal, isCreating) { mutableStateOf(initialName) }
            var draftColor by remember(editingJournal, isCreating) { mutableIntStateOf(initialColor) }

            Text(
                text = stringResource(
                    if (isCreating) R.string.journals_new_title else R.string.journals_rename_title
                ),
                style = typography.collapsedBarTitle,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(OneUiShapes.RailActivePill)
                    .background(colors.windowBackground)
                    .border(1.dp, colors.settingsItemDivider, OneUiShapes.RailActivePill)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                if (draftName.isEmpty()) {
                    Text(
                        text = stringResource(R.string.journals_name_hint),
                        style = typography.listItemTitle,
                        color = colors.textDisabled
                    )
                }
                BasicTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    textStyle = typography.listItemTitle.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accentPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OneUiPalette.JournalFolderPalette.forEach { folderColor ->
                    val argb = folderColor.toArgb()
                    val selected = argb == draftColor
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.RadioButton,
                                onClick = { draftColor = argb }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(folderColor)
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = if (selected) colors.textPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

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
                        .clickable(
                            role = Role.Button,
                            onClick = {
                                isCreating = false
                                editingJournal = null
                            }
                        ),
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
                        .background(
                            if (draftName.isNotBlank()) colors.accentPrimary else colors.sidebarManagePill
                        )
                        .clickable(
                            enabled = draftName.isNotBlank(),
                            role = Role.Button,
                            onClick = {
                                if (isCreating) {
                                    viewModel.createJournal(draftName, draftColor)
                                } else {
                                    editingJournal?.let {
                                        viewModel.updateJournal(it.id, draftName, draftColor)
                                    }
                                }
                                isCreating = false
                                editingJournal = null
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = typography.pillButtonLabel,
                        color = Color.White
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.journals_manage_title),
                    style = typography.collapsedBarTitle,
                    color = colors.textPrimary
                )
                IconButton(
                    onClick = { isCreating = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    OneUiIcon(
                        iconRes = OneUiIcons.Add,
                        contentDescription = stringResource(R.string.journals_add_button),
                        tint = colors.accentSummaryText,
                        size = 22.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                journals.forEachIndexed { idx, journal ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OneUiIcon(
                            iconRes = OneUiIcons.JournalFilled,
                            contentDescription = null,
                            tint = Color(journal.colorArgb),
                            size = 20.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = journal.name,
                                style = typography.listItemTitleSelected,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = journal.activeEntryCount.toString(),
                                style = typography.listItemSummary,
                                color = colors.textSecondary
                            )
                        }

                        IconButton(
                            onClick = { editingJournal = journal },
                            modifier = Modifier.size(48.dp)
                        ) {
                            OneUiIcon(
                                iconRes = OneUiIcons.EditMode,
                                contentDescription = stringResource(R.string.journals_rename_title),
                                tint = colors.textSecondary,
                                size = 18.dp
                            )
                        }

                        if (journals.size > 1) {
                            IconButton(
                                onClick = { viewModel.deleteJournal(journal.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                OneUiIcon(
                                    iconRes = OneUiIcons.Trash,
                                    contentDescription = stringResource(R.string.journals_delete),
                                    tint = colors.danger,
                                    size = 18.dp
                                )
                            }
                        }
                    }
                    if (idx < journals.lastIndex) {
                        OneUiSettingsDivider()
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(colors.sidebarManagePill)
                    .clickable(
                        role = Role.Button,
                        onClick = { isCreating = true }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.journals_add_button),
                    style = typography.pillButtonLabel,
                    color = colors.textPrimary
                )
            }
        }
    }
}
