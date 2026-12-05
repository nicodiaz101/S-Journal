package com.example.s_journal.feature.journals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.s_journal.di.IoDispatcher
import com.example.s_journal.domain.model.Journal
import com.example.s_journal.domain.repository.JournalRepository
import com.example.s_journal.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ManageJournalsViewModel @Inject constructor(
    private val journalRepository: JournalRepository,
    private val preferencesRepository: PreferencesRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val clock: Clock = Clock.systemDefaultZone()
) : ViewModel() {

    val journals: StateFlow<List<Journal>> = journalRepository
        .observeJournalsWithCounts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun createJournal(name: String, colorArgb: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(ioDispatcher) {
            val current = journalRepository.getAllJournals()
            val newId = UUID.randomUUID().toString()
            val journal = Journal(
                id = newId,
                name = trimmed,
                colorArgb = colorArgb,
                sortOrder = (current.maxOfOrNull { it.sortOrder } ?: 0) + 1,
                isDefault = false,
                createdAtEpochMillis = clock.millis()
            )
            journalRepository.upsertJournal(journal)
            preferencesRepository.setActiveJournalId(newId)
        }
    }

    fun updateJournal(journalId: String, name: String, colorArgb: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(ioDispatcher) {
            journalRepository.updateJournalNameAndColor(journalId, trimmed, colorArgb)
        }
    }

    fun deleteJournal(journalId: String) {
        viewModelScope.launch(ioDispatcher) {
            val current = journalRepository.getAllJournals()
            // Never delete the last remaining journal
            if (current.size <= 1) return@launch
            journalRepository.deleteJournalById(journalId)
            val fallback = current.firstOrNull { it.id != journalId }
            if (fallback != null) {
                preferencesRepository.setActiveJournalId(fallback.id)
            }
        }
    }
}
