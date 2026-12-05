package com.example.s_journal.feature.workspace

import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.core.ink.model.SpenTool
import com.example.s_journal.core.ink.model.Stroke
import com.example.s_journal.core.ink.model.StrokePoint
import com.example.s_journal.domain.model.AppThemeMode
import com.example.s_journal.domain.model.FirstDayOfWeekPref
import com.example.s_journal.domain.model.Journal
import com.example.s_journal.domain.model.JournalEntrySummary
import com.example.s_journal.domain.model.UserPreferences
import com.example.s_journal.domain.repository.EntryRepository
import com.example.s_journal.domain.repository.JournalRepository
import com.example.s_journal.domain.repository.PreferencesRepository
import com.example.s_journal.domain.repository.StrokeFileRepository
import com.example.s_journal.domain.usecase.EnsureDefaultJournalUseCase
import com.example.s_journal.domain.usecase.PurgeExpiredTrashUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class WorkspaceViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedInstant = Instant.parse("2026-12-05T18:00:00Z")
    private val testClock = Clock.fixed(fixedInstant, ZoneId.of("UTC"))
    private val today = LocalDate.of(2026, 12, 5)

    private lateinit var journalRepo: FakeJournalRepo
    private lateinit var entryRepo: FakeEntryRepo
    private lateinit var prefsRepo: FakePrefsRepo
    private lateinit var strokeRepo: FakeStrokeRepo
    private lateinit var viewModel: WorkspaceViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        journalRepo = FakeJournalRepo()
        entryRepo = FakeEntryRepo()
        prefsRepo = FakePrefsRepo()
        strokeRepo = FakeStrokeRepo()
        viewModel = WorkspaceViewModel(
            journalRepository = journalRepo,
            entryRepository = entryRepo,
            preferencesRepository = prefsRepo,
            strokeFileRepository = strokeRepo,
            ensureDefaultJournalUseCase = EnsureDefaultJournalUseCase(journalRepo, testClock),
            purgeExpiredTrashUseCase = PurgeExpiredTrashUseCase(entryRepo, strokeRepo, testClock),
            ioDispatcher = testDispatcher,
            clock = testClock
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun dummyStroke(id: String) = Stroke(
        id = id,
        points = listOf(StrokePoint(10f, 20f, 0.8f)),
        color = 0xFF377AFF.toInt(),
        baseWidth = 6f,
        tool = SpenTool.PEN
    )

    @Test
    fun selectDate_flushesPendingSaveAndLoadsTargetDateWithoutBumpingVersionOnInViewStroke() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        val initialVersion = viewModel.uiState.value.externalLoadVersion

        // Draw stroke on today
        viewModel.onStrokesChanged(listOf(dummyStroke("today-s")), canUndo = true, canRedo = false)
        assertEquals(initialVersion, viewModel.uiState.value.externalLoadVersion)
        assertTrue(viewModel.uiState.value.hasStrokes)

        // Switch immediately to yesterday before 450ms debounce fires
        val yesterday = today.minusDays(1)
        viewModel.selectDate(yesterday)
        testDispatcher.scheduler.advanceUntilIdle()

        // Today's entry must have been flushed and saved
        val savedToday = entryRepo.getActiveEntrySync("default", today)
        assertTrue(savedToday != null && savedToday.strokeCount == 1)

        // Yesterday is empty and bumped externalLoadVersion
        assertEquals(yesterday, viewModel.uiState.value.selectedDate)
        assertFalse(viewModel.uiState.value.hasStrokes)
        assertTrue(viewModel.uiState.value.externalLoadVersion > initialVersion)
    }

    @Test
    fun moveCurrentPageToTrash_softDeletesEntryAndIncrementsTrashCount() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onStrokesChanged(listOf(dummyStroke("s1")), canUndo = true, canRedo = false)
        testDispatcher.scheduler.advanceTimeBy(500)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.trashCount)

        viewModel.moveCurrentPageToTrash()
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasStrokes)
        assertEquals(1, viewModel.uiState.value.trashCount)
        assertTrue(entryRepo.getActiveEntrySync("default", today) == null)
    }

    @Test
    fun toggleReadOnlyAndFullscreen_updatesUiState() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isReadOnly)
        assertFalse(viewModel.uiState.value.isFullscreen)

        viewModel.toggleReadOnly()
        viewModel.toggleFullscreen()

        assertTrue(viewModel.uiState.value.isReadOnly)
        assertTrue(viewModel.uiState.value.isFullscreen)
    }

    @Test
    fun setCurrentEntryLocked_unlockAndRelock_protectsAndRestoresStrokes() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onStrokesChanged(listOf(dummyStroke("secret-stroke")), canUndo = true, canRedo = false)
        assertEquals(1, viewModel.uiState.value.strokes.size)

        // Locking hides strokes immediately and persists isLocked = true
        viewModel.setCurrentEntryLocked(true)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isCurrentEntryLocked)
        assertFalse(viewModel.uiState.value.isCurrentEntryUnlocked)
        assertTrue(viewModel.uiState.value.isContentHiddenByLock)
        assertTrue(viewModel.uiState.value.strokes.isEmpty())
        val savedLocked = entryRepo.getActiveEntrySync("default", today)
        assertTrue(savedLocked?.isLocked == true)
        assertEquals(1, savedLocked?.strokeCount)

        // Unlocking loads strokes from storage and clears hidden flag
        viewModel.unlockCurrentEntry()
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isCurrentEntryLocked)
        assertTrue(viewModel.uiState.value.isCurrentEntryUnlocked)
        assertFalse(viewModel.uiState.value.isContentHiddenByLock)
        assertEquals(1, viewModel.uiState.value.strokes.size)

        // Going to background re-locks the entry cleanly
        viewModel.relockProtectedEntries()
        assertTrue(viewModel.uiState.value.isCurrentEntryLocked)
        assertFalse(viewModel.uiState.value.isCurrentEntryUnlocked)
        assertTrue(viewModel.uiState.value.isContentHiddenByLock)
        assertTrue(viewModel.uiState.value.strokes.isEmpty())

        // Removing lock after unlocking persists isLocked = false
        viewModel.unlockCurrentEntry()
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.setCurrentEntryLocked(false)
        testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isCurrentEntryLocked)
        assertFalse(viewModel.uiState.value.isContentHiddenByLock)
        assertFalse(entryRepo.getActiveEntrySync("default", today)?.isLocked ?: true)
    }

    private class FakeJournalRepo : JournalRepository {
        private val listFlow = MutableStateFlow(
            listOf(Journal("default", "Default journal", 0xFF377AFF.toInt(), 0, true, 0L))
        )
        override fun observeJournalsWithCounts(): Flow<List<Journal>> = listFlow
        override suspend fun getAllJournals(): List<Journal> = listFlow.value
        override suspend fun getJournalById(id: String): Journal? = listFlow.value.firstOrNull { it.id == id }
        override suspend fun upsertJournal(journal: Journal) {
            listFlow.value = listFlow.value.filterNot { it.id == journal.id } + journal
        }
        override suspend fun updateJournalNameAndColor(id: String, name: String, colorArgb: Int) = Unit
        override suspend fun deleteJournalById(id: String) = Unit
    }

    private class FakeEntryRepo : EntryRepository {
        private val entriesFlow = MutableStateFlow<Map<String, JournalEntrySummary>>(emptyMap())
        override fun observeEntry(journalId: String, date: LocalDate): Flow<JournalEntrySummary?> =
            entriesFlow.map { m -> m.values.firstOrNull { it.journalId == journalId && it.date == date && !it.isDeleted } }
        override fun observeActiveDatesForJournal(journalId: String): Flow<Set<LocalDate>> =
            entriesFlow.map { m -> m.values.filter { it.journalId == journalId && !it.isDeleted }.map { it.date }.toSet() }
        override fun observeTrashedEntries(): Flow<List<JournalEntrySummary>> =
            entriesFlow.map { m -> m.values.filter { it.isDeleted } }
        override fun observeTrashCount(): Flow<Int> =
            entriesFlow.map { m -> m.values.count { it.isDeleted } }
        override suspend fun getActiveEntrySync(journalId: String, date: LocalDate): JournalEntrySummary? =
            entriesFlow.value.values.firstOrNull { it.journalId == journalId && it.date == date && !it.isDeleted }
        override suspend fun upsertEntry(entry: JournalEntrySummary) {
            entriesFlow.value = entriesFlow.value + (entry.id to entry)
        }
        override suspend fun moveToTrash(entryId: String, deletedAtEpochMillis: Long) {
            val e = entriesFlow.value[entryId] ?: return
            entriesFlow.value = entriesFlow.value + (entryId to e.copy(isDeleted = true, deletedAtEpochMillis = deletedAtEpochMillis))
        }
        override suspend fun restoreFromTrash(entryId: String, restoredAtEpochMillis: Long) = Unit
        override suspend fun permanentlyDelete(entryId: String) {
            entriesFlow.value = entriesFlow.value - entryId
        }
        override suspend fun getExpiredTrashEntries(cutoffEpochMillis: Long): List<JournalEntrySummary> = emptyList()
        override suspend fun getAllTrashedEntriesSync(): List<JournalEntrySummary> = emptyList()
        override suspend fun clearAllTrash() = Unit
        override suspend fun setLocked(entryId: String, isLocked: Boolean, updatedAtEpochMillis: Long) {
            val e = entriesFlow.value[entryId] ?: return
            entriesFlow.value = entriesFlow.value + (
                entryId to e.copy(isLocked = isLocked, updatedAtEpochMillis = updatedAtEpochMillis)
                )
        }
    }

    private class FakePrefsRepo : PreferencesRepository {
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

    private class FakeStrokeRepo : StrokeFileRepository {
        val data = mutableMapOf<String, List<Stroke>>()
        override suspend fun loadStrokes(relativePath: String): List<Stroke> = data[relativePath] ?: emptyList()
        override suspend fun saveStrokes(journalId: String, entryId: String, strokes: List<Stroke>): String {
            val path = "strokes/$journalId/$entryId.sjink"
            data[path] = strokes
            return path
        }
        override suspend fun deleteStrokes(relativePath: String) {
            data.remove(relativePath)
        }
    }
}
