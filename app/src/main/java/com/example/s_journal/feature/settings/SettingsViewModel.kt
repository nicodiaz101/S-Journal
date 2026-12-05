package com.example.s_journal.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.di.IoDispatcher
import com.example.s_journal.domain.model.AppThemeMode
import com.example.s_journal.domain.model.FirstDayOfWeekPref
import com.example.s_journal.domain.model.UserPreferences
import com.example.s_journal.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository
        .observePreferences()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    fun setDefaultTemplate(template: PageTemplate) {
        viewModelScope.launch(ioDispatcher) {
            preferencesRepository.setDefaultTemplate(template)
        }
    }

    fun setSpenOnlyMode(enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            preferencesRepository.setSpenOnlyMode(enabled)
        }
    }

    fun setAdaptDarkInk(enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            preferencesRepository.setAdaptDarkInk(enabled)
        }
    }

    fun setAutoSave(enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            preferencesRepository.setAutoSave(enabled)
        }
    }

    fun setAppTheme(theme: AppThemeMode) {
        viewModelScope.launch(ioDispatcher) {
            preferencesRepository.setAppTheme(theme)
        }
    }

    fun setFirstDayOfWeek(firstDay: FirstDayOfWeekPref) {
        viewModelScope.launch(ioDispatcher) {
            preferencesRepository.setFirstDayOfWeek(firstDay)
        }
    }
}
