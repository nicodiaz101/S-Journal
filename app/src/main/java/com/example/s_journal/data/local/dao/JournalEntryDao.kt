package com.example.s_journal.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.s_journal.data.local.entity.JournalEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalEntryDao {

    @Query(
        """
        SELECT * FROM journal_entries
        WHERE journal_id = :journalId AND date_epoch_day = :dateEpochDay AND is_deleted = 0
        LIMIT 1
        """
    )
    fun observeActiveEntry(journalId: String, dateEpochDay: Long): Flow<JournalEntryEntity?>

    @Query(
        """
        SELECT * FROM journal_entries
        WHERE journal_id = :journalId AND date_epoch_day = :dateEpochDay AND is_deleted = 0
        LIMIT 1
        """
    )
    suspend fun getActiveEntrySync(journalId: String, dateEpochDay: Long): JournalEntryEntity?

    @Query(
        """
        SELECT date_epoch_day FROM journal_entries
        WHERE journal_id = :journalId AND is_deleted = 0
        """
    )
    fun observeActiveEpochDaysForJournal(journalId: String): Flow<List<Long>>

    @Query(
        """
        SELECT * FROM journal_entries
        WHERE is_deleted = 1
        ORDER BY deleted_at_epoch_millis DESC
        """
    )
    fun observeTrashedEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT COUNT(*) FROM journal_entries WHERE is_deleted = 1")
    fun observeTrashCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: JournalEntryEntity)

    @Query(
        """
        UPDATE journal_entries
        SET is_deleted = 1, deleted_at_epoch_millis = :deletedAtEpochMillis
        WHERE id = :entryId
        """
    )
    suspend fun moveToTrash(entryId: String, deletedAtEpochMillis: Long)

    @Query(
        """
        UPDATE journal_entries
        SET is_deleted = 0, deleted_at_epoch_millis = NULL, updated_at_epoch_millis = :restoredAtEpochMillis
        WHERE id = :entryId
        """
    )
    suspend fun restoreFromTrash(entryId: String, restoredAtEpochMillis: Long)

    @Query("DELETE FROM journal_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: String)

    @Query(
        """
        SELECT * FROM journal_entries
        WHERE is_deleted = 1 AND deleted_at_epoch_millis IS NOT NULL AND deleted_at_epoch_millis < :cutoffEpochMillis
        """
    )
    suspend fun getExpiredTrashEntries(cutoffEpochMillis: Long): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE is_deleted = 1")
    suspend fun getAllTrashedEntriesSync(): List<JournalEntryEntity>

    @Query("DELETE FROM journal_entries WHERE is_deleted = 1")
    suspend fun clearAllTrash()

    @Query(
        """
        UPDATE journal_entries
        SET is_locked = :isLocked, updated_at_epoch_millis = :updatedAtEpochMillis
        WHERE id = :entryId
        """
    )
    suspend fun setLocked(entryId: String, isLocked: Boolean, updatedAtEpochMillis: Long)
}
