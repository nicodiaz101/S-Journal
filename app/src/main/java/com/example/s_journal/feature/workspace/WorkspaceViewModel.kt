package com.example.s_journal.feature.workspace

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.s_journal.core.ink.engine.StrokeRenderer
import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.core.ink.model.SpenTool
import com.example.s_journal.core.ink.model.Stroke
import com.example.s_journal.di.IoDispatcher
import com.example.s_journal.domain.model.Journal
import com.example.s_journal.domain.model.JournalEntrySummary
import com.example.s_journal.domain.model.UserPreferences
import com.example.s_journal.domain.repository.EntryRepository
import com.example.s_journal.domain.repository.JournalRepository
import com.example.s_journal.domain.repository.PreferencesRepository
import com.example.s_journal.domain.repository.StrokeFileRepository
import com.example.s_journal.domain.usecase.EnsureDefaultJournalUseCase
import com.example.s_journal.domain.usecase.PurgeExpiredTrashUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

@Immutable
data class WorkspaceUiState(
    val today: LocalDate = LocalDate.now(),
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val journals: List<Journal> = emptyList(),
    val activeJournalId: String = UserPreferences.DEFAULT_JOURNAL_ID,
    val isTrashSelected: Boolean = false,
    val trashCount: Int = 0,
    val datesWithEntries: Set<LocalDate> = emptySet(),
    val currentEntryId: String? = null,
    val strokes: List<Stroke> = emptyList(),
    val hasStrokes: Boolean = false,
    val externalLoadVersion: Long = 0L,
    val currentTool: SpenTool = SpenTool.PEN,
    val currentColor: Int = StrokeRenderer.ADAPTIVE_INK_DARK_ARGB,
    val currentStrokeWidth: Float = 6f,
    val pageTemplate: PageTemplate = PageTemplate.RULED,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isReadOnly: Boolean = false,
    val isFullscreen: Boolean = false,
    val isCurrentEntryLocked: Boolean = false,
    val isCurrentEntryUnlocked: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val errorMessage: String? = null
) {
    val isContentHiddenByLock: Boolean
        get() = isCurrentEntryLocked && !isCurrentEntryUnlocked
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkspaceViewModel @Inject constructor(
    private val journalRepository: JournalRepository,
    private val entryRepository: EntryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val strokeFileRepository: StrokeFileRepository,
    private val ensureDefaultJournalUseCase: EnsureDefaultJournalUseCase,
    private val purgeExpiredTrashUseCase: PurgeExpiredTrashUseCase,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val clock: Clock = Clock.systemDefaultZone()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WorkspaceUiState(
            today = LocalDate.now(clock),
            currentMonth = YearMonth.now(clock),
            selectedDate = LocalDate.now(clock)
        )
    )
    val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()

    private val ioMutex = Mutex()
    private var saveDebounceJob: Job? = null
    private var loadJob: Job? = null

    private data class PendingSave(
        val journalId: String,
        val date: LocalDate,
        val template: PageTemplate,
        val strokes: List<Stroke>
    )

    private var pendingSave: PendingSave? = null
    private var hasInitializedSeed = false

    init {
        viewModelScope.launch(ioDispatcher) {
            runCatching { purgeExpiredTrashUseCase() }
                .onFailure { Log.e("SJournal", "Trash purge failed", it) }
        }
        observeStreams()
    }

    fun initializeDefaultJournal(defaultJournalName: String) {
        if (hasInitializedSeed) return
        hasInitializedSeed = true
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                val seeded = ensureDefaultJournalUseCase(defaultJournalName)
                val currentActive = _uiState.value.activeJournalId
                val all = journalRepository.getAllJournals()
                if (all.none { it.id == currentActive }) {
                    preferencesRepository.setActiveJournalId(seeded.id)
                }
            }.onFailure {
                Log.e("SJournal", "Failed to seed default journal", it)
            }
        }
    }

    private fun observeStreams() {
        viewModelScope.launch {
            preferencesRepository.observePreferences().collectLatest { prefs ->
                val prevPrefs = _uiState.value.preferences
                val activeJournalChanged = prevPrefs.activeJournalId != prefs.activeJournalId
                if (activeJournalChanged) {
                    flushPendingSaveInternal()
                }
                _uiState.update { state ->
                    state.copy(
                        preferences = prefs,
                        activeJournalId = prefs.activeJournalId,
                        pageTemplate = if (state.currentEntryId == null) prefs.defaultTemplate else state.pageTemplate
                    )
                }
                if (activeJournalChanged) {
                    loadEntryFor(prefs.activeJournalId, _uiState.value.selectedDate)
                }
            }
        }

        viewModelScope.launch {
            combine(
                journalRepository.observeJournalsWithCounts(),
                entryRepository.observeTrashCount()
            ) { journals, trashCount -> journals to trashCount }
                .collectLatest { (journals, trashCount) ->
                    val currentActive = _uiState.value.activeJournalId
                    val resolvedActive = if (journals.isNotEmpty() && journals.none { it.id == currentActive }) {
                        journals.first().id
                    } else {
                        currentActive
                    }
                    _uiState.update {
                        it.copy(
                            journals = journals,
                            activeJournalId = resolvedActive,
                            trashCount = trashCount
                        )
                    }
                    if (resolvedActive != currentActive) {
                        preferencesRepository.setActiveJournalId(resolvedActive)
                    }
                }
        }

        viewModelScope.launch {
            _uiState
                .map { it.activeJournalId }
                .distinctUntilChanged()
                .flatMapLatest { journalId ->
                    entryRepository.observeActiveDatesForJournal(journalId)
                }
                .collectLatest { activeDates ->
                    _uiState.update { it.copy(datesWithEntries = activeDates) }
                }
        }

        // Initial entry load for today
        loadEntryFor(_uiState.value.activeJournalId, _uiState.value.selectedDate)
    }

    fun selectDate(date: LocalDate) {
        val current = _uiState.value
        val wasTrash = current.isTrashSelected
        if (current.selectedDate == date && !wasTrash) return

        flushPendingSaveInternal()
        _uiState.update {
            it.copy(
                selectedDate = date,
                currentMonth = YearMonth.from(date),
                isTrashSelected = false
            )
        }
        loadEntryFor(_uiState.value.activeJournalId, date)
    }

    fun previousMonth() {
        _uiState.update { it.copy(currentMonth = it.currentMonth.minusMonths(1)) }
    }

    fun nextMonth() {
        _uiState.update { it.copy(currentMonth = it.currentMonth.plusMonths(1)) }
    }

    fun selectJournal(journalId: String) {
        flushPendingSaveInternal()
        _uiState.update {
            it.copy(
                activeJournalId = journalId,
                isTrashSelected = false
            )
        }
        viewModelScope.launch(ioDispatcher) {
            preferencesRepository.setActiveJournalId(journalId)
        }
        loadEntryFor(journalId, _uiState.value.selectedDate)
    }

    fun selectTrash() {
        flushPendingSaveInternal()
        _uiState.update { it.copy(isTrashSelected = true) }
    }

    fun toggleSidebarExpanded() {
        val next = !_uiState.value.preferences.isSidebarExpanded
        viewModelScope.launch(ioDispatcher) {
            preferencesRepository.setSidebarExpanded(next)
        }
    }

    fun toggleReadOnly() {
        _uiState.update { it.copy(isReadOnly = !it.isReadOnly) }
    }

    fun toggleFullscreen() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun setFullscreen(fullscreen: Boolean) {
        _uiState.update { it.copy(isFullscreen = fullscreen) }
    }

    fun selectTool(tool: SpenTool) {
        _uiState.update { it.copy(currentTool = tool) }
    }

    fun selectColor(colorArgb: Int) {
        _uiState.update { it.copy(currentColor = colorArgb) }
    }

    fun selectStrokeWidth(width: Float) {
        _uiState.update { it.copy(currentStrokeWidth = width.coerceIn(1.5f, 32f)) }
    }

    fun cycleTemplate() {
        val order = PageTemplate.entries
        val current = _uiState.value.pageTemplate
        val next = order[(order.indexOf(current) + 1) % order.size]
        _uiState.update { it.copy(pageTemplate = next) }
        val state = _uiState.value
        if (state.hasStrokes && state.preferences.autoSave) {
            scheduleSave(state.activeJournalId, state.selectedDate, next, state.strokes)
        }
    }

    fun onStrokesChanged(newStrokes: List<Stroke>, canUndo: Boolean, canRedo: Boolean) {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                strokes = newStrokes,
                hasStrokes = newStrokes.isNotEmpty(),
                canUndo = canUndo,
                canRedo = canRedo
            )
        }

        if (state.preferences.autoSave) {
            scheduleSave(state.activeJournalId, state.selectedDate, state.pageTemplate, newStrokes)
        } else {
            pendingSave = PendingSave(state.activeJournalId, state.selectedDate, state.pageTemplate, newStrokes)
        }
    }

    fun flushPendingSave() {
        flushPendingSaveInternal()
    }

    private fun scheduleSave(
        journalId: String,
        date: LocalDate,
        template: PageTemplate,
        strokes: List<Stroke>
    ) {
        val savePayload = PendingSave(journalId, date, template, strokes)
        pendingSave = savePayload
        saveDebounceJob?.cancel()
        saveDebounceJob = viewModelScope.launch {
            delay(450)
            persistEntry(savePayload)
            if (pendingSave == savePayload) {
                pendingSave = null
            }
        }
    }

    private fun flushPendingSaveInternal() {
        val toFlush = pendingSave ?: return
        saveDebounceJob?.cancel()
        pendingSave = null
        viewModelScope.launch(ioDispatcher) {
            persistEntry(toFlush)
        }
    }

    fun moveCurrentPageToTrash() {
        val state = _uiState.value
        saveDebounceJob?.cancel()
        pendingSave = null
        val journalId = state.activeJournalId
        val date = state.selectedDate

        _uiState.update {
            it.copy(
                currentEntryId = null,
                strokes = emptyList(),
                hasStrokes = false,
                externalLoadVersion = it.externalLoadVersion + 1L,
                canUndo = false,
                canRedo = false,
                isCurrentEntryLocked = false,
                isCurrentEntryUnlocked = false,
                pageTemplate = it.preferences.defaultTemplate
            )
        }

        viewModelScope.launch(ioDispatcher) {
            ioMutex.withLock {
                runCatching {
                    val existing = entryRepository.getActiveEntrySync(journalId, date)
                    if (existing != null) {
                        entryRepository.moveToTrash(existing.id, clock.millis())
                    }
                }.onFailure { e ->
                    Log.e("SJournal", "Failed to move page to trash", e)
                    _uiState.update { it.copy(errorMessage = e.localizedMessage) }
                }
            }
        }
    }

    /**
     * Reloads current active page if user restores an entry from Trash.
     */
    fun refreshActiveEntry() {
        val state = _uiState.value
        loadEntryFor(state.activeJournalId, state.selectedDate)
    }

    fun unlockCurrentEntry() {
        val state = _uiState.value
        val journalId = state.activeJournalId
        val date = state.selectedDate
        loadJob?.cancel()
        loadJob = viewModelScope.launch(ioDispatcher) {
            val loaded = ioMutex.withLock {
                runCatching {
                    val entry = entryRepository.getActiveEntrySync(journalId, date)
                    val strokes = if (entry != null && entry.strokeDataPath.isNotBlank()) {
                        strokeFileRepository.loadStrokes(entry.strokeDataPath)
                    } else {
                        emptyList()
                    }
                    entry to strokes
                }.getOrElse { e ->
                    Log.e("SJournal", "Failed to unlock entry for $journalId / $date", e)
                    _uiState.update { it.copy(errorMessage = e.localizedMessage) }
                    null to emptyList()
                }
            }

            val current = _uiState.value
            if (current.activeJournalId == journalId && current.selectedDate == date) {
                val (entry, strokes) = loaded
                _uiState.update {
                    it.copy(
                        currentEntryId = entry?.id,
                        strokes = strokes,
                        hasStrokes = strokes.isNotEmpty(),
                        externalLoadVersion = it.externalLoadVersion + 1L,
                        pageTemplate = entry?.template ?: it.preferences.defaultTemplate,
                        isCurrentEntryLocked = entry?.isLocked == true,
                        isCurrentEntryUnlocked = entry?.isLocked == true,
                        canUndo = false,
                        canRedo = false,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun lockCurrentEntryNow() {
        val state = _uiState.value
        if (!state.isCurrentEntryLocked) return
        flushPendingSaveInternal()
        _uiState.update {
            it.copy(
                strokes = emptyList(),
                externalLoadVersion = it.externalLoadVersion + 1L,
                isCurrentEntryUnlocked = false,
                canUndo = false,
                canRedo = false
            )
        }
    }

    fun setCurrentEntryLocked(locked: Boolean) {
        val state = _uiState.value
        val journalId = state.activeJournalId
        val date = state.selectedDate
        val strokesToPersist = state.strokes
        val template = state.pageTemplate

        saveDebounceJob?.cancel()
        pendingSave = null

        if (locked) {
            _uiState.update {
                it.copy(
                    isCurrentEntryLocked = true,
                    isCurrentEntryUnlocked = false,
                    strokes = emptyList(),
                    externalLoadVersion = it.externalLoadVersion + 1L,
                    canUndo = false,
                    canRedo = false
                )
            }
            viewModelScope.launch(ioDispatcher) {
                ioMutex.withLock {
                    runCatching {
                        val existing = entryRepository.getActiveEntrySync(journalId, date)
                        val entryId = existing?.id ?: UUID.randomUUID().toString()
                        val relativePath = if (strokesToPersist.isNotEmpty()) {
                            strokeFileRepository.saveStrokes(journalId, entryId, strokesToPersist)
                        } else {
                            existing?.strokeDataPath.orEmpty()
                        }
                        val now = clock.millis()
                        val updated = JournalEntrySummary(
                            id = entryId,
                            journalId = journalId,
                            date = date,
                            template = existing?.template ?: template,
                            strokeDataPath = relativePath,
                            strokeCount = strokesToPersist.size,
                            isFavorite = existing?.isFavorite ?: false,
                            isDeleted = false,
                            deletedAtEpochMillis = null,
                            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
                            updatedAtEpochMillis = now,
                            isLocked = true
                        )
                        entryRepository.upsertEntry(updated)
                        if (_uiState.value.activeJournalId == journalId &&
                            _uiState.value.selectedDate == date
                        ) {
                            _uiState.update { it.copy(currentEntryId = entryId, errorMessage = null) }
                        }
                    }.onFailure { e ->
                        Log.e("SJournal", "Failed to lock entry for $journalId/$date", e)
                        _uiState.update { it.copy(errorMessage = e.localizedMessage) }
                    }
                }
            }
        } else {
            val knownEntryId = state.currentEntryId
            _uiState.update {
                it.copy(
                    isCurrentEntryLocked = false,
                    isCurrentEntryUnlocked = false
                )
            }
            viewModelScope.launch(ioDispatcher) {
                ioMutex.withLock {
                    runCatching {
                        val existing = entryRepository.getActiveEntrySync(journalId, date)
                        val targetId = knownEntryId ?: existing?.id
                        if (existing != null && existing.strokeCount == 0 && existing.strokeDataPath.isBlank()) {
                            entryRepository.permanentlyDelete(existing.id)
                            if (_uiState.value.activeJournalId == journalId &&
                                _uiState.value.selectedDate == date
                            ) {
                                _uiState.update { it.copy(currentEntryId = null) }
                            }
                        } else if (targetId != null) {
                            entryRepository.setLocked(
                                entryId = targetId,
                                isLocked = false,
                                updatedAtEpochMillis = clock.millis()
                            )
                        }
                    }.onFailure { e ->
                        Log.e("SJournal", "Failed to remove lock for $journalId/$date", e)
                        _uiState.update { it.copy(errorMessage = e.localizedMessage) }
                    }
                }
            }
        }
    }

    fun relockProtectedEntries() {
        val state = _uiState.value
        if (state.isCurrentEntryLocked && state.isCurrentEntryUnlocked) {
            lockCurrentEntryNow()
        }
    }

    private fun loadEntryFor(journalId: String, date: LocalDate) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch(ioDispatcher) {
            val loaded = ioMutex.withLock {
                runCatching {
                    val entry = entryRepository.getActiveEntrySync(journalId, date)
                    val locked = entry?.isLocked == true
                    val strokes = if (!locked && entry != null && entry.strokeDataPath.isNotBlank()) {
                        strokeFileRepository.loadStrokes(entry.strokeDataPath)
                    } else {
                        emptyList()
                    }
                    entry to strokes
                }.getOrElse { e ->
                    Log.e("SJournal", "Failed to load entry for $journalId / $date", e)
                    _uiState.update { it.copy(errorMessage = e.localizedMessage) }
                    null to emptyList()
                }
            }

            val current = _uiState.value
            if (current.activeJournalId == journalId && current.selectedDate == date) {
                val (entry, strokes) = loaded
                val locked = entry?.isLocked == true
                _uiState.update {
                    it.copy(
                        currentEntryId = entry?.id,
                        strokes = if (locked) emptyList() else strokes,
                        hasStrokes = if (locked) (entry?.strokeCount ?: 0) > 0 else strokes.isNotEmpty(),
                        externalLoadVersion = it.externalLoadVersion + 1L,
                        pageTemplate = entry?.template ?: it.preferences.defaultTemplate,
                        isCurrentEntryLocked = locked,
                        isCurrentEntryUnlocked = false,
                        canUndo = false,
                        canRedo = false,
                        errorMessage = null
                    )
                }
            }
        }
    }

    private suspend fun persistEntry(payload: PendingSave) {
        withContext(ioDispatcher) {
            ioMutex.withLock {
                runCatching {
                    val existing = entryRepository.getActiveEntrySync(payload.journalId, payload.date)
                    if (payload.strokes.isEmpty()) {
                        if (existing != null) {
                            if (existing.strokeDataPath.isNotBlank()) {
                                strokeFileRepository.deleteStrokes(existing.strokeDataPath)
                            }
                            if (existing.isLocked) {
                                entryRepository.upsertEntry(
                                    existing.copy(
                                        template = payload.template,
                                        strokeDataPath = "",
                                        strokeCount = 0,
                                        updatedAtEpochMillis = clock.millis()
                                    )
                                )
                            } else {
                                entryRepository.permanentlyDelete(existing.id)
                            }
                        }
                        if (_uiState.value.activeJournalId == payload.journalId &&
                            _uiState.value.selectedDate == payload.date &&
                            existing?.isLocked != true
                        ) {
                            _uiState.update { it.copy(currentEntryId = null) }
                        }
                    } else {
                        val entryId = existing?.id ?: UUID.randomUUID().toString()
                        val relativePath = strokeFileRepository.saveStrokes(
                            journalId = payload.journalId,
                            entryId = entryId,
                            strokes = payload.strokes
                        )
                        val now = clock.millis()
                        val updated = JournalEntrySummary(
                            id = entryId,
                            journalId = payload.journalId,
                            date = payload.date,
                            template = payload.template,
                            strokeDataPath = relativePath,
                            strokeCount = payload.strokes.size,
                            isFavorite = existing?.isFavorite ?: false,
                            isDeleted = false,
                            deletedAtEpochMillis = null,
                            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
                            updatedAtEpochMillis = now,
                            isLocked = existing?.isLocked ?: false
                        )
                        entryRepository.upsertEntry(updated)
                        if (_uiState.value.activeJournalId == payload.journalId &&
                            _uiState.value.selectedDate == payload.date
                        ) {
                            _uiState.update { it.copy(currentEntryId = entryId, errorMessage = null) }
                        }
                    }
                }.onFailure { e ->
                    Log.e("SJournal", "Failed to save entry for ${payload.journalId}/${payload.date}", e)
                    _uiState.update { it.copy(errorMessage = e.localizedMessage) }
                }
            }
        }
    }
}
