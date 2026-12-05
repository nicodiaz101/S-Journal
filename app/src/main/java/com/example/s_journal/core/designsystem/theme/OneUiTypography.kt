package com.example.s_journal.core.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Verified on Galaxy Tab S10 FE (SM-X520) /system/etc/fonts.xml:
 * `<family name="sec">` maps directly to OneUISans-VF.ttf (and respects Samsung FlipFont).
 * Automatically falls back to the platform sans-serif on non-Samsung emulators.
 */
val OneUiFontFamily: FontFamily = FontFamily(
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.Normal),
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.Medium),
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.SemiBold),
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.Bold)
)

val OneUiNumericFontFamily: FontFamily = FontFamily(
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.Normal),
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.Medium),
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.SemiBold),
    Font(DeviceFontFamilyName("sec"), weight = FontWeight.Bold)
)

data class OneUiTypographyTokens(
    val expandedViewingTitle: TextStyle = TextStyle(
        fontFamily = OneUiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp
    ),
    val sidebarViewingTitle: TextStyle = TextStyle(
        fontFamily = OneUiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    val collapsedBarTitle: TextStyle = TextStyle(
        fontFamily = OneUiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp
    ),
    val sectionSubheader: TextStyle = TextStyle(
        fontFamily = OneUiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    val listItemTitle: TextStyle = TextStyle(
        fontFamily = OneUiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    val listItemTitleSelected: TextStyle = TextStyle(
        fontFamily = OneUiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    val listItemSummary: TextStyle = TextStyle(
        fontFamily = OneUiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    val calendarMonthTitle: TextStyle = TextStyle(
        fontFamily = OneUiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp
    ),
    val calendarWeekdayLabel: TextStyle = TextStyle(
        fontFamily = OneUiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
    val calendarDayNumber: TextStyle = TextStyle(
        fontFamily = OneUiNumericFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    val calendarDayNumberToday: TextStyle = TextStyle(
        fontFamily = OneUiNumericFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    val countBadge: TextStyle = TextStyle(
        fontFamily = OneUiNumericFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    val pillButtonLabel: TextStyle = TextStyle(
        fontFamily = OneUiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    )
)
