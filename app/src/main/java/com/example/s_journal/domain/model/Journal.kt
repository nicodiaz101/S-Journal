package com.example.s_journal.domain.model

data class Journal(
    val id: String,
    val name: String,
    val colorArgb: Int,
    val sortOrder: Int,
    val isDefault: Boolean,
    val createdAtEpochMillis: Long,
    val activeEntryCount: Int = 0
)
