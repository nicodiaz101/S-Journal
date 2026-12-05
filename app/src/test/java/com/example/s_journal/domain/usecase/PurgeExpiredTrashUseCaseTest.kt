package com.example.s_journal.domain.usecase

import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.core.ink.model.Stroke
import com.example.s_journal.domain.model.JournalEntrySummary
import com.example.s_journal.domain.repository.EntryRepository
import com.example.s_journal.domain.repository.StrokeFileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class PurgeExpiredTrashUseCaseTest {

    private val now = Instant.parse("2026-12-05T12:00:00Z")
    private val clock = Clock.fixed(now, ZoneId.of("UTC"))

    @Test
    fun invoke_deletesEntriesOlderThan30DaysAndPreservesRecentTrash() = runTest {
        val expiredMillis = now.minusSeconds(31L * 86_400L).toEpochMilli()
        val recentMillis = now.minusSeconds(5L * 86_400L).toEpochMilli()

        val expired = entry("old-1", isDeleted = true, deletedAt = expiredMillis, path = "strokes/default/old-1.sjink")
        val recent = entry("new-1", isDeleted = true, deletedAt = recentMillis, path = "strokes/default/new-1.sjink")

        val entryRepo = FakeEntryRepo(mutableListOf(expired, recent))
        val strokeRepo = FakeStrokeRepo(mutableSetOf("strokes/default/old-1.sjink", "strokes/default/new-1.sjink"))

        val purgedCount = PurgeExpiredTrashUseCase(entryRepo, strokeRepo, clock).invoke(30L)

        assertEquals(1, purgedCount)
        assertFalse(entryRepo.entries.any { it.id == "old-1" })
        assertTrue(entryRepo.entries.any { it.id == "new-1" })
        assertFalse(strokeRepo.files.contains("strokes/default/old-1.sjink"))
        assertTrue(strokeRepo.files.contains("strokes/default/new-1.sjink"))
    }

    private fun entry(id: String, isDeleted: Boolean, deletedAt: Long?, path: String) = JournalEntrySummary(
        id = id,
        journalId = "default",
        date = LocalDate.of(2026, 11, 1),
        template = PageTemplate.RULED,
        strokeDataPath = path,
        strokeCount = 3,
        isFavorite = false,
        isDeleted = isDeleted,
        deletedAtEpochMillis = deletedAt,
        createdAtEpochMillis = 100L,
        updatedAtEpochMillis = 100L
    )

    private class FakeEntryRepo(val entries: MutableList<JournalEntrySummary>) : EntryRepository {
        override fun observeEntry(journalId: String, date: LocalDate): Flow<JournalEntrySummary?> = MutableStateFlow(null)
        override fun observeActiveDatesForJournal(journalId: String): Flow<Set<LocalDate>> = MutableStateFlow(emptySet())
        override fun observeTrashedEntries(): Flow<List<JournalEntrySummary>> = MutableStateFlow(entries.filter { it.isDeleted })
        override fun observeTrashCount(): Flow<Int> = MutableStateFlow(entries.count { it.isDeleted })
        override suspend fun getActiveEntrySync(journalId: String, date: LocalDate): JournalEntrySummary? = null
        override suspend fun upsertEntry(entry: JournalEntrySummary) = Unit
        override suspend fun moveToTrash(entryId: String, deletedAtEpochMillis: Long) = Unit
        override suspend fun restoreFromTrash(entryId: String, restoredAtEpochMillis: Long) = Unit
        override suspend fun permanentlyDelete(entryId: String) {
            entries.removeAll { it.id == entryId }
        }
        override suspend fun getExpiredTrashEntries(cutoffEpochMillis: Long): List<JournalEntrySummary> =
            entries.filter { it.isDeleted && (it.deletedAtEpochMillis ?: Long.MAX_VALUE) < cutoffEpochMillis }
        override suspend fun getAllTrashedEntriesSync(): List<JournalEntrySummary> = entries.filter { it.isDeleted }
        override suspend fun clearAllTrash() = Unit
        override suspend fun setLocked(entryId: String, isLocked: Boolean, updatedAtEpochMillis: Long) = Unit
    }

    private class FakeStrokeRepo(val files: MutableSet<String>) : StrokeFileRepository {
        override suspend fun loadStrokes(relativePath: String): List<Stroke> = emptyList()
        override suspend fun saveStrokes(journalId: String, entryId: String, strokes: List<Stroke>): String = ""
        override suspend fun deleteStrokes(relativePath: String) {
            files.remove(relativePath)
        }
    }
}
