package com.example.s_journal.domain.usecase

import com.example.s_journal.domain.model.Journal
import com.example.s_journal.domain.model.UserPreferences
import com.example.s_journal.domain.repository.JournalRepository
import java.time.Clock
import javax.inject.Inject

class EnsureDefaultJournalUseCase @Inject constructor(
    private val journalRepository: JournalRepository,
    private val clock: Clock
) {
    suspend operator fun invoke(defaultName: String): Journal {
        val existing = journalRepository.getAllJournals()
        if (existing.isNotEmpty()) {
            return existing.firstOrNull { it.isDefault } ?: existing.first()
        }
        val created = Journal(
            id = UserPreferences.DEFAULT_JOURNAL_ID,
            name = defaultName,
            colorArgb = DEFAULT_JOURNAL_BLUE_ARGB,
            sortOrder = 0,
            isDefault = true,
            createdAtEpochMillis = clock.millis()
        )
        journalRepository.upsertJournal(created)
        return created
    }

    companion object {
        const val DEFAULT_JOURNAL_BLUE_ARGB = 0xFF377AFF.toInt()
    }
}
