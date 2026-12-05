package com.example.s_journal.domain.model

import com.example.s_journal.core.ink.model.PageTemplate

data class UserPreferences(
    val defaultTemplate: PageTemplate = PageTemplate.RULED,
    val spenOnlyMode: Boolean = true,
    val adaptDarkInk: Boolean = true,
    val autoSave: Boolean = true,
    val appTheme: AppThemeMode = AppThemeMode.SYSTEM,
    val firstDayOfWeek: FirstDayOfWeekPref = FirstDayOfWeekPref.SYSTEM,
    val isSidebarExpanded: Boolean = true,
    val activeJournalId: String = DEFAULT_JOURNAL_ID
) {
    companion object {
        const val DEFAULT_JOURNAL_ID = "default"
    }
}
