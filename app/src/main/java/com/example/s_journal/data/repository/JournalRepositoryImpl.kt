package com.example.s_journal.data.repository

import com.example.s_journal.data.local.dao.JournalDao
import com.example.s_journal.data.local.entity.JournalEntity
import com.example.s_journal.domain.model.Journal
import com.example.s_journal.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JournalRepositoryImpl @Inject constructor(
    private val journalDao: JournalDao
) : JournalRepository {

    override fun observeJournalsWithCounts(): Flow<List<Journal>> =
        journalDao.observeJournalsWithCounts().map { rows ->
            rows.map { row ->
                Journal(
                    id = row.id,
                    name = row.name,
                    colorArgb = row.colorArgb,
                    sortOrder = row.sortOrder,
                    isDefault = row.isDefault,
                    createdAtEpochMillis = row.createdAtEpochMillis,
                    activeEntryCount = row.activeEntryCount
                )
            }
        }

    override suspend fun getAllJournals(): List<Journal> =
        journalDao.getAllJournals().map { it.toDomain() }

    override suspend fun getJournalById(id: String): Journal? =
        journalDao.getJournalById(id)?.toDomain()

    override suspend fun upsertJournal(journal: Journal) {
        journalDao.upsertJournal(JournalEntity.fromDomain(journal))
    }

    override suspend fun updateJournalNameAndColor(id: String, name: String, colorArgb: Int) {
        journalDao.updateNameAndColor(id, name, colorArgb)
    }

    override suspend fun deleteJournalById(id: String) {
        journalDao.deleteJournalById(id)
    }
}
