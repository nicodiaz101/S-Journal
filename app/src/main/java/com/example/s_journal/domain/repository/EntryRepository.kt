package com.example.s_journal.domain.repository

import com.example.s_journal.domain.model.JournalEntrySummary
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface EntryRepository {
    fun observeEntry(journalId: String, date: LocalDate): Flow<JournalEntrySummary?>
    fun observeActiveDatesForJournal(journalId: String): Flow<Set<LocalDate>>
    fun observeTrashedEntries(): Flow<List<JournalEntrySummary>>
    fun observeTrashCount(): Flow<Int>
    suspend fun getActiveEntrySync(journalId: String, date: LocalDate): JournalEntrySummary?
    suspend fun upsertEntry(entry: JournalEntrySummary)
    suspend fun moveToTrash(entryId: String, deletedAtEpochMillis: Long)
    suspend fun restoreFromTrash(entryId: String, restoredAtEpochMillis: Long)
    suspend fun permanentlyDelete(entryId: String)
    suspend fun getExpiredTrashEntries(cutoffEpochMillis: Long): List<JournalEntrySummary>
    suspend fun getAllTrashedEntriesSync(): List<JournalEntrySummary>
    suspend fun clearAllTrash()
    suspend fun setLocked(entryId: String, isLocked: Boolean, updatedAtEpochMillis: Long)
}
