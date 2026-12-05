package com.example.s_journal.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.s_journal.core.designsystem.theme.OneUiShapes
import com.example.s_journal.core.designsystem.theme.OneUiTheme

@Composable
fun OneUiSectionSubheader(
    title: String,
    modifier: Modifier = Modifier
) {
    val colors = OneUiTheme.colors
    Text(
        text = title,
        style = OneUiTheme.typography.sectionSubheader,
        color = colors.textSecondary,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
fun OneUiSettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = OneUiTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(OneUiShapes.SettingsGroupCard)
            .background(colors.settingsCardGroupBg),
        content = content
    )
}

@Composable
fun OneUiSettingsDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(0.75.dp)
            .background(OneUiTheme.colors.settingsItemDivider)
    )
}

/**
 * Authentic Samsung One UI Settings row (matching 175617_Samsung Notes.jpg):
 * Title + blue value summary (`#5F8FF5`) on the left, optional vertical divider + OneUiSwitch on right.
 */
@Composable
fun OneUiSettingsActionRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    summaryColor: Color = OneUiTheme.colors.accentSummaryText
) {
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Text(
            text = title,
            style = typography.listItemTitle,
            color = colors.textPrimary
        )
        if (!summary.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = summary,
                style = typography.listItemSummary,
                color = summaryColor
            )
        }
    }
}

@Composable
fun OneUiSettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    summaryColor: Color = OneUiTheme.colors.textSecondary
) {
    val colors = OneUiTheme.colors
    val typography = OneUiTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .clickable(role = Role.Switch, onClick = { onCheckedChange(!checked) })
            .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = typography.listItemTitle,
                color = colors.textPrimary
            )
            if (!summary.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = typography.listItemSummary,
                    color = summaryColor
                )
            }
        }

        // Samsung One UI subtle vertical separator before toggle
        Box(
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .width(0.75.dp)
                .height(24.dp)
                .background(colors.settingsItemDivider)
        )

        OneUiSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
