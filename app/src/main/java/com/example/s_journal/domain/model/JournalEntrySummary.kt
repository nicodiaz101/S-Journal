package com.example.s_journal.domain.model

import com.example.s_journal.core.ink.model.PageTemplate
import java.time.LocalDate

data class JournalEntrySummary(
    val id: String,
    val journalId: String,
    val date: LocalDate,
    val template: PageTemplate,
    val strokeDataPath: String,
    val strokeCount: Int,
    val isFavorite: Boolean,
    val isDeleted: Boolean,
    val deletedAtEpochMillis: Long?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val isLocked: Boolean = false
)
