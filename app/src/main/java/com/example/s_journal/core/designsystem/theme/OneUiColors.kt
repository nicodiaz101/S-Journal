package com.example.s_journal.core.designsystem.theme

import androidx.compose.ui.graphics.Color

object OneUiPalette {
    // Dark Theme — Measured pixel-by-pixel on Galaxy Tab S10 FE (SM-X520) One UI 9
    val WindowBackgroundDark = Color(0xFF010101)
    val CanvasPaperDark = Color(0xFF030303)
    val CanvasSurroundDark = Color(0xFF2F2F31)
    val SidebarGlassDark = Color(0xDB3A3A3C) // #3A3A3C @ ~86% for Haze glass
    val SidebarDockedBgDark = Color(0xFF363638)
    val SidebarItemActiveDark = Color(0xFF4E4E50)
    val RailIconActivePillDark = Color(0xFFFCFCFE)
    val RailIconActiveTintDark = Color(0xFF010101)
    val SidebarManagePillDark = Color(0xFF616163)
    val DottedDividerDark = Color(0xFF636366)
    val FloatingToolbarGlassDark = Color(0xD6212123) // #212123 @ ~84%
    val FloatingTopCapsuleGlassDark = Color(0xD11E1E20) // #1E1E20 @ ~82%
    val FloatingGlassBorderDark = Color(0xFF2E2E32)
    val ToolbarActiveToolCircleDark = Color(0xFF515151)
    val ToolbarSeparatorDark = Color(0xFF424248)
    val HighlighterDefaultAccentDark = Color(0xFFF5B700)
    val PopoverWindowBgDark = Color(0xFF010101)
    val PopoverWindowBorderDark = Color(0xFF3D3D3D)
    val SettingsCardGroupBgDark = Color(0xFF171719)
    val SettingsItemDividerDark = Color(0xFF262629)
    val AccentPrimaryDark = Color(0xFF377AFF)
    val AccentSummaryTextDark = Color(0xFF5F8FF5)
    val CalendarSundayRedDark = Color(0xFFE65A5A)
    val CalendarTodayBadgeBgDark = Color(0xFFFFFFFF)
    val CalendarTodayBadgeTextDark = Color(0xFF010101)
    val CalendarSelectedBorderDark = Color(0xFF9A9AC6)
    val TextPrimaryDark = Color(0xFFFAFAFA)
    val TextSecondaryDark = Color(0xFF9E9EA4)
    val TextDisabledDark = Color(0xFF58585E)
    val RuledLineDark = Color(0xFF19191D)
    val SwitchOffTrackDark = Color(0xFF48484D)
    val SwitchOffThumbDark = Color(0xFFC8C8CE)
    val SwitchOnThumbDark = Color(0xFFFFFFFF)
    val ScrimDark = Color(0x66000000)
    val DangerDark = Color(0xFFF54242)
    val SwatchBorderDark = Color(0x44FFFFFF)

    // Light Theme — Equivalent One UI 9 Tonal System
    val WindowBackgroundLight = Color(0xFFF4F4F6)
    val CanvasPaperLight = Color(0xFFFCFCFD)
    val CanvasSurroundLight = Color(0xFFE6E6EA)
    val SidebarGlassLight = Color(0xE0EAEAEF) // #EAEAEF @ ~88%
    val SidebarDockedBgLight = Color(0xFFEAEAEF)
    val SidebarItemActiveLight = Color(0xFFDADAE2)
    val RailIconActivePillLight = Color(0xFF1C1C1E)
    val RailIconActiveTintLight = Color(0xFFFFFFFF)
    val SidebarManagePillLight = Color(0xFFDCDCE4)
    val DottedDividerLight = Color(0xFFC2C2CA)
    val FloatingToolbarGlassLight = Color(0xDBF0F0F5)
    val FloatingTopCapsuleGlassLight = Color(0xD9EFEFF4)
    val FloatingGlassBorderLight = Color(0xFFDCDCE3)
    val ToolbarActiveToolCircleLight = Color(0xFFD8D8E0)
    val ToolbarSeparatorLight = Color(0xFFCFCFD6)
    val HighlighterDefaultAccentLight = Color(0xFFE5A400)
    val PopoverWindowBgLight = Color(0xFFF4F4F6)
    val PopoverWindowBorderLight = Color(0xFFD4D4DC)
    val SettingsCardGroupBgLight = Color(0xFFFFFFFF)
    val SettingsItemDividerLight = Color(0xFFEBEBF0)
    val AccentPrimaryLight = Color(0xFF2A75F3)
    val AccentSummaryTextLight = Color(0xFF1E65DF)
    val CalendarSundayRedLight = Color(0xFFD93F3F)
    val CalendarTodayBadgeBgLight = Color(0xFF18181B)
    val CalendarTodayBadgeTextLight = Color(0xFFFFFFFF)
    val CalendarSelectedBorderLight = Color(0xFF2A75F3)
    val TextPrimaryLight = Color(0xFF17171A)
    val TextSecondaryLight = Color(0xFF686870)
    val TextDisabledLight = Color(0xFFAEAEB6)
    val RuledLineLight = Color(0xFFE4E6ED)
    val SwitchOffTrackLight = Color(0xFFC5C5CE)
    val SwitchOffThumbLight = Color(0xFFFFFFFF)
    val SwitchOnThumbLight = Color(0xFFFFFFFF)
    val ScrimLight = Color(0x44000000)
    val DangerLight = Color(0xFFD93025)
    val SwatchBorderLight = Color(0x331A1A1E)

    // Curated Samsung Notes 12-Color Ink Swatch Palette
    val InkPalette: List<Color> = listOf(
        Color(0xFF18181B), // Adaptive Ink Dark (Black)
        Color(0xFFF2F2F7), // Adaptive Ink Light (White)
        Color(0xFF2A85FF), // Samsung Blue
        Color(0xFF00A8E8), // Sky Cyan
        Color(0xFF2E9E5B), // Emerald Green
        Color(0xFF00B894), // Mint Teal
        Color(0xFFF5B700), // Warm Amber
        Color(0xFFFF7A00), // Tangerine Orange
        Color(0xFFE53935), // Coral Red
        Color(0xFFE91E63), // Rose Pink
        Color(0xFF7C4DFF), // Indigo Violet
        Color(0xFF8D6E63)  // Warm Espresso
    )

    // Samsung Notes Folder / Journal Icon Palette
    val JournalFolderPalette: List<Color> = listOf(
        Color(0xFF377AFF), // Samsung Blue (Default)
        Color(0xFF2E9E5B), // Emerald
        Color(0xFFF59E0B), // Warm Amber
        Color(0xFFEF5350), // Coral Red
        Color(0xFF8B5CF6), // Violet
        Color(0xFFEC4899), // Pink
        Color(0xFF06B6D4), // Cyan
        Color(0xFF9CA3AF)  // Neutral Slate
    )
}
