package com.example.s_journal.data.local.inkstorage

import android.content.Context
import android.util.Log
import com.example.s_journal.core.ink.engine.StrokeSerializer
import com.example.s_journal.core.ink.model.Stroke
import com.example.s_journal.domain.repository.StrokeFileRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StrokeFileRepositoryImpl private constructor(
    private val filesDirProvider: () -> File
) : StrokeFileRepository {

    @Inject
    constructor(
        @ApplicationContext context: Context
    ) : this({ context.filesDir })

    internal constructor(filesDir: File) : this({ filesDir })

    override suspend fun loadStrokes(relativePath: String): List<Stroke> {
        if (relativePath.isBlank()) return emptyList()
        val file = resolveSafeFile(relativePath) ?: return emptyList()
        if (!file.exists()) return emptyList()

        return try {
            StrokeSerializer.loadFromFile(file)
        } catch (e: Exception) {
            Log.e("SJournal", "Corrupt or unreadable .sjink file at $relativePath. Preserving as .corrupt", e)
            runCatching {
                val corruptFile = File(file.parentFile, "${file.name}.corrupt")
                file.renameTo(corruptFile)
            }
            emptyList()
        }
    }

    override suspend fun saveStrokes(journalId: String, entryId: String, strokes: List<Stroke>): String {
        val safeJournal = sanitizePathToken(journalId)
        val safeEntry = sanitizePathToken(entryId)
        val relativePath = "strokes/$safeJournal/$safeEntry.sjink"
        val file = resolveSafeFile(relativePath) ?: return ""

        if (strokes.isEmpty()) {
            if (file.exists()) file.delete()
            return ""
        }

        StrokeSerializer.saveToFile(file, strokes)
        return relativePath
    }

    override suspend fun deleteStrokes(relativePath: String) {
        if (relativePath.isBlank()) return
        val file = resolveSafeFile(relativePath) ?: return
        if (file.exists()) {
            file.delete()
        }
    }

    private fun resolveSafeFile(relativePath: String): File? {
        val root = filesDirProvider().canonicalFile
        val candidate = File(root, relativePath).canonicalFile
        return if (candidate.path.startsWith(root.path + File.separator)) candidate else null
    }

    private fun sanitizePathToken(token: String): String {
        return token.replace(Regex("[^A-Za-z0-9_-]"), "_")
    }
}
