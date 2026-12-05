package com.example.s_journal.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.domain.model.JournalEntrySummary
import java.time.LocalDate

@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntity::class,
            parentColumns = ["id"],
            childColumns = ["journal_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["journal_id", "date_epoch_day", "is_deleted"], unique = false),
        Index(value = ["is_deleted", "deleted_at_epoch_millis"])
    ]
)
data class JournalEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "journal_id")
    val journalId: String,

    @ColumnInfo(name = "date_epoch_day")
    val dateEpochDay: Long,

    @ColumnInfo(name = "template")
    val template: String,

    @ColumnInfo(name = "stroke_data_path")
    val strokeDataPath: String,

    @ColumnInfo(name = "stroke_count")
    val strokeCount: Int,

    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,

    @ColumnInfo(name = "deleted_at_epoch_millis")
    val deletedAtEpochMillis: Long? = null,

    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long,

    @ColumnInfo(name = "updated_at_epoch_millis")
    val updatedAtEpochMillis: Long,

    @ColumnInfo(name = "is_locked", defaultValue = "0")
    val isLocked: Boolean = false
) {
    fun toDomain(): JournalEntrySummary = JournalEntrySummary(
        id = id,
        journalId = journalId,
        date = LocalDate.ofEpochDay(dateEpochDay),
        template = runCatching { PageTemplate.valueOf(template) }.getOrDefault(PageTemplate.RULED),
        strokeDataPath = strokeDataPath,
        strokeCount = strokeCount,
        isFavorite = isFavorite,
        isDeleted = isDeleted,
        deletedAtEpochMillis = deletedAtEpochMillis,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
        isLocked = isLocked
    )

    companion object {
        fun fromDomain(entry: JournalEntrySummary): JournalEntryEntity = JournalEntryEntity(
            id = entry.id,
            journalId = entry.journalId,
            dateEpochDay = entry.date.toEpochDay(),
            template = entry.template.name,
            strokeDataPath = entry.strokeDataPath,
            strokeCount = entry.strokeCount,
            isFavorite = entry.isFavorite,
            isDeleted = entry.isDeleted,
            deletedAtEpochMillis = entry.deletedAtEpochMillis,
            createdAtEpochMillis = entry.createdAtEpochMillis,
            updatedAtEpochMillis = entry.updatedAtEpochMillis,
            isLocked = entry.isLocked
        )
    }
}
