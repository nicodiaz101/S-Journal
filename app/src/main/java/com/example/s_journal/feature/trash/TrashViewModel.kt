package com.example.s_journal.feature.trash

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.s_journal.core.ink.model.Stroke
import com.example.s_journal.di.IoDispatcher
import com.example.s_journal.domain.model.JournalEntrySummary
import com.example.s_journal.domain.repository.EntryRepository
import com.example.s_journal.domain.repository.JournalRepository
import com.example.s_journal.domain.repository.StrokeFileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

@Immutable
data class TrashedEntryCardModel(
    val entry: JournalEntrySummary,
    val journalName: String,
    val journalColorArgb: Int,
    val strokes: List<Stroke>
)

@Immutable
data class TrashUiState(
    val items: List<TrashedEntryCardModel> = emptyList()
)

@HiltViewModel
class TrashViewModel @Inject constructor(
    private val entryRepository: EntryRepository,
    private val journalRepository: JournalRepository,
    private val strokeFileRepository: StrokeFileRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val clock: Clock = Clock.systemDefaultZone()
) : ViewModel() {

    val uiState: StateFlow<TrashUiState> = combine(
        entryRepository.observeTrashedEntries(),
        journalRepository.observeJournalsWithCounts()
    ) { entries, journals ->
        val journalMap = journals.associateBy { it.id }
        val cards = entries.map { entry ->
            val journal = journalMap[entry.journalId]
            val strokes = if (entry.strokeDataPath.isNotBlank()) {
                runCatching { strokeFileRepository.loadStrokes(entry.strokeDataPath) }
                    .getOrDefault(emptyList())
            } else {
                emptyList()
            }
            TrashedEntryCardModel(
                entry = entry,
                journalName = journal?.name ?: "",
                journalColorArgb = journal?.colorArgb ?: 0xFF377AFF.toInt(),
                strokes = strokes
            )
        }
        TrashUiState(items = cards)
    }
        .flowOn(ioDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TrashUiState()
        )

    fun restoreEntry(entry: JournalEntrySummary, onRestored: () -> Unit = {}) {
        viewModelScope.launch(ioDispatcher) {
            // If an active entry already exists on that date in that journal, move it to trash first
            val existingActive = entryRepository.getActiveEntrySync(entry.journalId, entry.date)
            if (existingActive != null && existingActive.id != entry.id) {
                entryRepository.moveToTrash(existingActive.id, clock.millis())
            }
            entryRepository.restoreFromTrash(entry.id, clock.millis())
            onRestored()
        }
    }

    fun deletePermanently(entry: JournalEntrySummary) {
        viewModelScope.launch(ioDispatcher) {
            if (entry.strokeDataPath.isNotBlank()) {
                strokeFileRepository.deleteStrokes(entry.strokeDataPath)
            }
            entryRepository.permanentlyDelete(entry.id)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch(ioDispatcher) {
            val allTrashed = entryRepository.getAllTrashedEntriesSync()
            for (entry in allTrashed) {
                if (entry.strokeDataPath.isNotBlank()) {
                    strokeFileRepository.deleteStrokes(entry.strokeDataPath)
                }
            }
            entryRepository.clearAllTrash()
        }
    }
}
