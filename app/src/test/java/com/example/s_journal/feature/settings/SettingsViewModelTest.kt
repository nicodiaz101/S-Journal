package com.example.s_journal.feature.settings

import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.domain.model.AppThemeMode
import com.example.s_journal.domain.model.FirstDayOfWeekPref
import com.example.s_journal.domain.model.UserPreferences
import com.example.s_journal.domain.repository.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var prefsRepo: InMemoryPrefsRepo
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        prefsRepo = InMemoryPrefsRepo()
        viewModel = SettingsViewModel(prefsRepo, testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun updatingSettings_reflectsReactivelyInStateFlow() = runTest {
        backgroundScope.launch(testDispatcher) { viewModel.preferences.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.setDefaultTemplate(PageTemplate.DOTTED)
        viewModel.setSpenOnlyMode(false)
        viewModel.setAppTheme(AppThemeMode.DARK)
        viewModel.setFirstDayOfWeek(FirstDayOfWeekPref.MONDAY)
        testDispatcher.scheduler.advanceUntilIdle()

        val prefs = viewModel.preferences.value
        assertEquals(PageTemplate.DOTTED, prefs.defaultTemplate)
        assertFalse(prefs.spenOnlyMode)
        assertEquals(AppThemeMode.DARK, prefs.appTheme)
        assertEquals(FirstDayOfWeekPref.MONDAY, prefs.firstDayOfWeek)
    }

    private class InMemoryPrefsRepo : PreferencesRepository {
        private val flow = MutableStateFlow(UserPreferences())
        override fun observePreferences(): Flow<UserPreferences> = flow
        override suspend fun setDefaultTemplate(template: PageTemplate) { flow.value = flow.value.copy(defaultTemplate = template) }
        override suspend fun setSpenOnlyMode(enabled: Boolean) { flow.value = flow.value.copy(spenOnlyMode = enabled) }
        override suspend fun setAdaptDarkInk(enabled: Boolean) { flow.value = flow.value.copy(adaptDarkInk = enabled) }
        override suspend fun setAutoSave(enabled: Boolean) { flow.value = flow.value.copy(autoSave = enabled) }
        override suspend fun setAppTheme(theme: AppThemeMode) { flow.value = flow.value.copy(appTheme = theme) }
        override suspend fun setFirstDayOfWeek(firstDay: FirstDayOfWeekPref) { flow.value = flow.value.copy(firstDayOfWeek = firstDay) }
        override suspend fun setSidebarExpanded(expanded: Boolean) { flow.value = flow.value.copy(isSidebarExpanded = expanded) }
        override suspend fun setActiveJournalId(journalId: String) { flow.value = flow.value.copy(activeJournalId = journalId) }
    }
}
