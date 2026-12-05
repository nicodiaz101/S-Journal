package com.example.s_journal.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.domain.model.AppThemeMode
import com.example.s_journal.domain.model.FirstDayOfWeekPref
import com.example.s_journal.domain.model.UserPreferences
import com.example.s_journal.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : PreferencesRepository {

    private object Keys {
        val DEFAULT_TEMPLATE = stringPreferencesKey("default_template")
        val SPEN_ONLY_MODE = booleanPreferencesKey("spen_only_mode")
        val ADAPT_DARK_INK = booleanPreferencesKey("adapt_dark_ink")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val APP_THEME = stringPreferencesKey("app_theme")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val SIDEBAR_EXPANDED = booleanPreferencesKey("sidebar_expanded")
        val ACTIVE_JOURNAL_ID = stringPreferencesKey("active_journal_id")
    }

    override fun observePreferences(): Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                defaultTemplate = prefs[Keys.DEFAULT_TEMPLATE]
                    ?.let { runCatching { PageTemplate.valueOf(it) }.getOrNull() }
                    ?: PageTemplate.RULED,
                spenOnlyMode = prefs[Keys.SPEN_ONLY_MODE] ?: true,
                adaptDarkInk = prefs[Keys.ADAPT_DARK_INK] ?: true,
                autoSave = prefs[Keys.AUTO_SAVE] ?: true,
                appTheme = prefs[Keys.APP_THEME]
                    ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                    ?: AppThemeMode.SYSTEM,
                firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK]
                    ?.let { runCatching { FirstDayOfWeekPref.valueOf(it) }.getOrNull() }
                    ?: FirstDayOfWeekPref.SYSTEM,
                isSidebarExpanded = prefs[Keys.SIDEBAR_EXPANDED] ?: true,
                activeJournalId = prefs[Keys.ACTIVE_JOURNAL_ID] ?: UserPreferences.DEFAULT_JOURNAL_ID
            )
        }

    override suspend fun setDefaultTemplate(template: PageTemplate) {
        dataStore.edit { it[Keys.DEFAULT_TEMPLATE] = template.name }
    }

    override suspend fun setSpenOnlyMode(enabled: Boolean) {
        dataStore.edit { it[Keys.SPEN_ONLY_MODE] = enabled }
    }

    override suspend fun setAdaptDarkInk(enabled: Boolean) {
        dataStore.edit { it[Keys.ADAPT_DARK_INK] = enabled }
    }

    override suspend fun setAutoSave(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }

    override suspend fun setAppTheme(theme: AppThemeMode) {
        dataStore.edit { it[Keys.APP_THEME] = theme.name }
    }

    override suspend fun setFirstDayOfWeek(firstDay: FirstDayOfWeekPref) {
        dataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = firstDay.name }
    }

    override suspend fun setSidebarExpanded(expanded: Boolean) {
        dataStore.edit { it[Keys.SIDEBAR_EXPANDED] = expanded }
    }

    override suspend fun setActiveJournalId(journalId: String) {
        dataStore.edit { it[Keys.ACTIVE_JOURNAL_ID] = journalId }
    }
}
