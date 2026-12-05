package com.example.s_journal.domain.usecase

import com.example.s_journal.domain.repository.EntryRepository
import com.example.s_journal.domain.repository.StrokeFileRepository
import java.time.Clock
import javax.inject.Inject

class PurgeExpiredTrashUseCase @Inject constructor(
    private val entryRepository: EntryRepository,
    private val strokeFileRepository: StrokeFileRepository,
    private val clock: Clock
) {
    suspend operator fun invoke(retentionDays: Long = DEFAULT_RETENTION_DAYS): Int {
        val cutoffMillis = clock.millis() - (retentionDays * MILLIS_PER_DAY)
        val expired = entryRepository.getExpiredTrashEntries(cutoffMillis)
        for (entry in expired) {
            if (entry.strokeDataPath.isNotBlank()) {
                strokeFileRepository.deleteStrokes(entry.strokeDataPath)
            }
            entryRepository.permanentlyDelete(entry.id)
        }
        return expired.size
    }

    companion object {
        const val DEFAULT_RETENTION_DAYS = 30L
        private const val MILLIS_PER_DAY = 86_400_000L
    }
}
