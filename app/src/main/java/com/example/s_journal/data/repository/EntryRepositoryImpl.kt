package com.example.s_journal.data.repository

import com.example.s_journal.data.local.dao.JournalEntryDao
import com.example.s_journal.data.local.entity.JournalEntryEntity
import com.example.s_journal.domain.model.JournalEntrySummary
import com.example.s_journal.domain.repository.EntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EntryRepositoryImpl @Inject constructor(
    private val journalEntryDao: JournalEntryDao
) : EntryRepository {

    override fun observeEntry(journalId: String, date: LocalDate): Flow<JournalEntrySummary?> =
        journalEntryDao.observeActiveEntry(journalId, date.toEpochDay()).map { it?.toDomain() }

    override fun observeActiveDatesForJournal(journalId: String): Flow<Set<LocalDate>> =
        journalEntryDao.observeActiveEpochDaysForJournal(journalId).map { epochDays ->
            epochDays.mapTo(HashSet(epochDays.size)) { LocalDate.ofEpochDay(it) }
        }

    override fun observeTrashedEntries(): Flow<List<JournalEntrySummary>> =
        journalEntryDao.observeTrashedEntries().map { entities -> entities.map { it.toDomain() } }

    override fun observeTrashCount(): Flow<Int> = journalEntryDao.observeTrashCount()

    override suspend fun getActiveEntrySync(journalId: String, date: LocalDate): JournalEntrySummary? =
        journalEntryDao.getActiveEntrySync(journalId, date.toEpochDay())?.toDomain()

    override suspend fun upsertEntry(entry: JournalEntrySummary) {
        journalEntryDao.upsertEntry(JournalEntryEntity.fromDomain(entry))
    }

    override suspend fun moveToTrash(entryId: String, deletedAtEpochMillis: Long) {
        journalEntryDao.moveToTrash(entryId, deletedAtEpochMillis)
    }

    override suspend fun restoreFromTrash(entryId: String, restoredAtEpochMillis: Long) {
        journalEntryDao.restoreFromTrash(entryId, restoredAtEpochMillis)
    }

    override suspend fun permanentlyDelete(entryId: String) {
        journalEntryDao.deleteEntryById(entryId)
    }

    override suspend fun getExpiredTrashEntries(cutoffEpochMillis: Long): List<JournalEntrySummary> =
        journalEntryDao.getExpiredTrashEntries(cutoffEpochMillis).map { it.toDomain() }

    override suspend fun getAllTrashedEntriesSync(): List<JournalEntrySummary> =
        journalEntryDao.getAllTrashedEntriesSync().map { it.toDomain() }

    override suspend fun clearAllTrash() {
        journalEntryDao.clearAllTrash()
    }

    override suspend fun setLocked(entryId: String, isLocked: Boolean, updatedAtEpochMillis: Long) {
        journalEntryDao.setLocked(entryId, isLocked, updatedAtEpochMillis)
    }
}
