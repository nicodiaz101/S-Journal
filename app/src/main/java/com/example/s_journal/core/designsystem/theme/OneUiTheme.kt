package com.example.s_journal.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class OneUiColorTokens(
    val isDark: Boolean,
    val windowBackground: Color,
    val canvasPaper: Color,
    val canvasSurround: Color,
    val sidebarGlass: Color,
    val sidebarDockedBg: Color,
    val sidebarItemActive: Color,
    val railIconActivePill: Color,
    val railIconActiveTint: Color,
    val sidebarManagePill: Color,
    val dottedDivider: Color,
    val floatingToolbarGlass: Color,
    val floatingTopCapsuleGlass: Color,
    val floatingGlassBorder: Color,
    val toolbarActiveToolCircle: Color,
    val toolbarSeparator: Color,
    val highlighterDefaultAccent: Color,
    val popoverWindowBg: Color,
    val popoverWindowBorder: Color,
    val settingsCardGroupBg: Color,
    val settingsItemDivider: Color,
    val accentPrimary: Color,
    val accentSummaryText: Color,
    val calendarSundayRed: Color,
    val calendarTodayBadgeBg: Color,
    val calendarTodayBadgeText: Color,
    val calendarSelectedBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val ruledLine: Color,
    val switchOffTrack: Color,
    val switchOffThumb: Color,
    val switchOnThumb: Color,
    val scrim: Color,
    val danger: Color,
    val swatchBorder: Color
)

private val DarkOneUiColorTokens = OneUiColorTokens(
    isDark = true,
    windowBackground = OneUiPalette.WindowBackgroundDark,
    canvasPaper = OneUiPalette.CanvasPaperDark,
    canvasSurround = OneUiPalette.CanvasSurroundDark,
    sidebarGlass = OneUiPalette.SidebarGlassDark,
    sidebarDockedBg = OneUiPalette.SidebarDockedBgDark,
    sidebarItemActive = OneUiPalette.SidebarItemActiveDark,
    railIconActivePill = OneUiPalette.RailIconActivePillDark,
    railIconActiveTint = OneUiPalette.RailIconActiveTintDark,
    sidebarManagePill = OneUiPalette.SidebarManagePillDark,
    dottedDivider = OneUiPalette.DottedDividerDark,
    floatingToolbarGlass = OneUiPalette.FloatingToolbarGlassDark,
    floatingTopCapsuleGlass = OneUiPalette.FloatingTopCapsuleGlassDark,
    floatingGlassBorder = OneUiPalette.FloatingGlassBorderDark,
    toolbarActiveToolCircle = OneUiPalette.ToolbarActiveToolCircleDark,
    toolbarSeparator = OneUiPalette.ToolbarSeparatorDark,
    highlighterDefaultAccent = OneUiPalette.HighlighterDefaultAccentDark,
    popoverWindowBg = OneUiPalette.PopoverWindowBgDark,
    popoverWindowBorder = OneUiPalette.PopoverWindowBorderDark,
    settingsCardGroupBg = OneUiPalette.SettingsCardGroupBgDark,
    settingsItemDivider = OneUiPalette.SettingsItemDividerDark,
    accentPrimary = OneUiPalette.AccentPrimaryDark,
    accentSummaryText = OneUiPalette.AccentSummaryTextDark,
    calendarSundayRed = OneUiPalette.CalendarSundayRedDark,
    calendarTodayBadgeBg = OneUiPalette.CalendarTodayBadgeBgDark,
    calendarTodayBadgeText = OneUiPalette.CalendarTodayBadgeTextDark,
    calendarSelectedBorder = OneUiPalette.CalendarSelectedBorderDark,
    textPrimary = OneUiPalette.TextPrimaryDark,
    textSecondary = OneUiPalette.TextSecondaryDark,
    textDisabled = OneUiPalette.TextDisabledDark,
    ruledLine = OneUiPalette.RuledLineDark,
    switchOffTrack = OneUiPalette.SwitchOffTrackDark,
    switchOffThumb = OneUiPalette.SwitchOffThumbDark,
    switchOnThumb = OneUiPalette.SwitchOnThumbDark,
    scrim = OneUiPalette.ScrimDark,
    danger = OneUiPalette.DangerDark,
    swatchBorder = OneUiPalette.SwatchBorderDark
)

private val LightOneUiColorTokens = OneUiColorTokens(
    isDark = false,
    windowBackground = OneUiPalette.WindowBackgroundLight,
    canvasPaper = OneUiPalette.CanvasPaperLight,
    canvasSurround = OneUiPalette.CanvasSurroundLight,
    sidebarGlass = OneUiPalette.SidebarGlassLight,
    sidebarDockedBg = OneUiPalette.SidebarDockedBgLight,
    sidebarItemActive = OneUiPalette.SidebarItemActiveLight,
    railIconActivePill = OneUiPalette.RailIconActivePillLight,
    railIconActiveTint = OneUiPalette.RailIconActiveTintLight,
    sidebarManagePill = OneUiPalette.SidebarManagePillLight,
    dottedDivider = OneUiPalette.DottedDividerLight,
    floatingToolbarGlass = OneUiPalette.FloatingToolbarGlassLight,
    floatingTopCapsuleGlass = OneUiPalette.FloatingTopCapsuleGlassLight,
    floatingGlassBorder = OneUiPalette.FloatingGlassBorderLight,
    toolbarActiveToolCircle = OneUiPalette.ToolbarActiveToolCircleLight,
    toolbarSeparator = OneUiPalette.ToolbarSeparatorLight,
    highlighterDefaultAccent = OneUiPalette.HighlighterDefaultAccentLight,
    popoverWindowBg = OneUiPalette.PopoverWindowBgLight,
    popoverWindowBorder = OneUiPalette.PopoverWindowBorderLight,
    settingsCardGroupBg = OneUiPalette.SettingsCardGroupBgLight,
    settingsItemDivider = OneUiPalette.SettingsItemDividerLight,
    accentPrimary = OneUiPalette.AccentPrimaryLight,
    accentSummaryText = OneUiPalette.AccentSummaryTextLight,
    calendarSundayRed = OneUiPalette.CalendarSundayRedLight,
    calendarTodayBadgeBg = OneUiPalette.CalendarTodayBadgeBgLight,
    calendarTodayBadgeText = OneUiPalette.CalendarTodayBadgeTextLight,
    calendarSelectedBorder = OneUiPalette.CalendarSelectedBorderLight,
    textPrimary = OneUiPalette.TextPrimaryLight,
    textSecondary = OneUiPalette.TextSecondaryLight,
    textDisabled = OneUiPalette.TextDisabledLight,
    ruledLine = OneUiPalette.RuledLineLight,
    switchOffTrack = OneUiPalette.SwitchOffTrackLight,
    switchOffThumb = OneUiPalette.SwitchOffThumbLight,
    switchOnThumb = OneUiPalette.SwitchOnThumbLight,
    scrim = OneUiPalette.ScrimLight,
    danger = OneUiPalette.DangerLight,
    swatchBorder = OneUiPalette.SwatchBorderLight
)

val LocalOneUiColors = staticCompositionLocalOf { DarkOneUiColorTokens }
val LocalOneUiTypography = staticCompositionLocalOf { OneUiTypographyTokens() }

object OneUiTheme {
    val colors: OneUiColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalOneUiColors.current

    val typography: OneUiTypographyTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalOneUiTypography.current
}

@Composable
fun OneUiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val tokens = if (darkTheme) DarkOneUiColorTokens else LightOneUiColorTokens
    val typographyTokens = OneUiTypographyTokens()

    // SurfaceTint set to Color.Transparent so Material3 never pollutes neutral One UI grays
    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = tokens.accentPrimary,
            onPrimary = Color.White,
            background = tokens.windowBackground,
            onBackground = tokens.textPrimary,
            surface = tokens.settingsCardGroupBg,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.sidebarGlass,
            onSurfaceVariant = tokens.textSecondary,
            surfaceTint = Color.Transparent,
            outline = tokens.popoverWindowBorder,
            outlineVariant = tokens.settingsItemDivider,
            error = tokens.danger
        )
    } else {
        lightColorScheme(
            primary = tokens.accentPrimary,
            onPrimary = Color.White,
            background = tokens.windowBackground,
            onBackground = tokens.textPrimary,
            surface = tokens.settingsCardGroupBg,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.sidebarGlass,
            onSurfaceVariant = tokens.textSecondary,
            surfaceTint = Color.Transparent,
            outline = tokens.popoverWindowBorder,
            outlineVariant = tokens.settingsItemDivider,
            error = tokens.danger
        )
    }

    val materialTypography = Typography(
        displaySmall = typographyTokens.expandedViewingTitle,
        headlineSmall = typographyTokens.collapsedBarTitle,
        titleMedium = typographyTokens.calendarMonthTitle,
        bodyLarge = typographyTokens.listItemTitle,
        bodyMedium = typographyTokens.listItemSummary,
        labelLarge = typographyTokens.pillButtonLabel,
        labelMedium = typographyTokens.sectionSubheader,
        labelSmall = typographyTokens.calendarWeekdayLabel
    )

    CompositionLocalProvider(
        LocalOneUiColors provides tokens,
        LocalOneUiTypography provides typographyTokens
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = materialTypography,
            content = content
        )
    }
}
