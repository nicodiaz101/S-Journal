package com.example.s_journal.domain.repository

import com.example.s_journal.core.ink.model.Stroke

interface StrokeFileRepository {
    suspend fun loadStrokes(relativePath: String): List<Stroke>
    suspend fun saveStrokes(journalId: String, entryId: String, strokes: List<Stroke>): String
    suspend fun deleteStrokes(relativePath: String)
}
