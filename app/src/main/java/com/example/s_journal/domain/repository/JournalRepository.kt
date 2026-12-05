package com.example.s_journal.domain.repository

import com.example.s_journal.domain.model.Journal
import kotlinx.coroutines.flow.Flow

interface JournalRepository {
    fun observeJournalsWithCounts(): Flow<List<Journal>>
    suspend fun getAllJournals(): List<Journal>
    suspend fun getJournalById(id: String): Journal?
    suspend fun upsertJournal(journal: Journal)
    suspend fun updateJournalNameAndColor(id: String, name: String, colorArgb: Int)
    suspend fun deleteJournalById(id: String)
}
