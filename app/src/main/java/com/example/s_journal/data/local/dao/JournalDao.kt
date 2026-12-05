package com.example.s_journal.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.s_journal.data.local.entity.JournalEntity
import kotlinx.coroutines.flow.Flow

data class JournalWithCountRow(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "color_argb") val colorArgb: Int,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "is_default") val isDefault: Boolean,
    @ColumnInfo(name = "created_at_epoch_millis") val createdAtEpochMillis: Long,
    @ColumnInfo(name = "active_entry_count") val activeEntryCount: Int
)

@Dao
interface JournalDao {

    @Query(
        """
        SELECT j.id, j.name, j.color_argb, j.sort_order, j.is_default, j.created_at_epoch_millis,
               COUNT(e.id) AS active_entry_count
        FROM journals j
        LEFT JOIN journal_entries e ON j.id = e.journal_id AND e.is_deleted = 0
        GROUP BY j.id
        ORDER BY j.sort_order ASC, j.created_at_epoch_millis ASC
        """
    )
    fun observeJournalsWithCounts(): Flow<List<JournalWithCountRow>>

    @Query("SELECT * FROM journals ORDER BY sort_order ASC, created_at_epoch_millis ASC")
    suspend fun getAllJournals(): List<JournalEntity>

    @Query("SELECT * FROM journals WHERE id = :id LIMIT 1")
    suspend fun getJournalById(id: String): JournalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournal(journal: JournalEntity)

    @Query("UPDATE journals SET name = :name, color_argb = :colorArgb WHERE id = :id")
    suspend fun updateNameAndColor(id: String, name: String, colorArgb: Int)

    @Query("DELETE FROM journals WHERE id = :id")
    suspend fun deleteJournalById(id: String)
}
