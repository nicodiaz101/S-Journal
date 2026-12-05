package com.example.s_journal.domain.usecase

import com.example.s_journal.domain.model.Journal
import com.example.s_journal.domain.model.UserPreferences
import com.example.s_journal.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class EnsureDefaultJournalUseCaseTest {

    private val fixedClock = Clock.fixed(Instant.parse("2026-12-05T18:00:00Z"), ZoneId.of("UTC"))

    @Test
    fun invoke_whenEmpty_seedsDefaultJournalWithClockTimestamp() = runTest {
        val repo = InMemoryJournalRepo()
        val useCase = EnsureDefaultJournalUseCase(repo, fixedClock)

        val created = useCase("Default journal")

        assertEquals(UserPreferences.DEFAULT_JOURNAL_ID, created.id)
        assertEquals("Default journal", created.name)
        assertTrue(created.isDefault)
        assertEquals(fixedClock.millis(), created.createdAtEpochMillis)
        assertEquals(1, repo.journals.size)
    }

    @Test
    fun invoke_whenJournalsAlreadyExist_doesNotDuplicate() = runTest {
        val existing = Journal(
            id = "custom-1",
            name = "Job",
            colorArgb = 0xFF0000FF.toInt(),
            sortOrder = 0,
            isDefault = true,
            createdAtEpochMillis = 123L
        )
        val repo = InMemoryJournalRepo(mutableListOf(existing))
        val useCase = EnsureDefaultJournalUseCase(repo, fixedClock)

        val result = useCase("Default journal")

        assertEquals("custom-1", result.id)
        assertEquals(1, repo.journals.size)
    }

    private class InMemoryJournalRepo(
        val journals: MutableList<Journal> = mutableListOf()
    ) : JournalRepository {
        override fun observeJournalsWithCounts(): Flow<List<Journal>> = MutableStateFlow(journals)
        override suspend fun getAllJournals(): List<Journal> = journals.toList()
        override suspend fun getJournalById(id: String): Journal? = journals.firstOrNull { it.id == id }
        override suspend fun upsertJournal(journal: Journal) {
            journals.removeAll { it.id == journal.id }
            journals.add(journal)
        }
        override suspend fun updateJournalNameAndColor(id: String, name: String, colorArgb: Int) = Unit
        override suspend fun deleteJournalById(id: String) {
            journals.removeAll { it.id == id }
        }
    }
}
