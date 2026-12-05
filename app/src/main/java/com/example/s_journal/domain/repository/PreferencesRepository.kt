package com.example.s_journal.domain.repository

import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.domain.model.AppThemeMode
import com.example.s_journal.domain.model.FirstDayOfWeekPref
import com.example.s_journal.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    fun observePreferences(): Flow<UserPreferences>
    suspend fun setDefaultTemplate(template: PageTemplate)
    suspend fun setSpenOnlyMode(enabled: Boolean)
    suspend fun setAdaptDarkInk(enabled: Boolean)
    suspend fun setAutoSave(enabled: Boolean)
    suspend fun setAppTheme(theme: AppThemeMode)
    suspend fun setFirstDayOfWeek(firstDay: FirstDayOfWeekPref)
    suspend fun setSidebarExpanded(expanded: Boolean)
    suspend fun setActiveJournalId(journalId: String)
}
