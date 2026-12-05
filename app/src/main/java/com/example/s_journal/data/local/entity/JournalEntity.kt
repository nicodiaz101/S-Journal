package com.example.s_journal.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.s_journal.domain.model.Journal

@Entity(tableName = "journals")
data class JournalEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "color_argb")
    val colorArgb: Int,

    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,

    @ColumnInfo(name = "is_default")
    val isDefault: Boolean,

    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long
) {
    fun toDomain(activeEntryCount: Int = 0): Journal = Journal(
        id = id,
        name = name,
        colorArgb = colorArgb,
        sortOrder = sortOrder,
        isDefault = isDefault,
        createdAtEpochMillis = createdAtEpochMillis,
        activeEntryCount = activeEntryCount
    )

    companion object {
        fun fromDomain(journal: Journal): JournalEntity = JournalEntity(
            id = journal.id,
            name = journal.name,
            colorArgb = journal.colorArgb,
            sortOrder = journal.sortOrder,
            isDefault = journal.isDefault,
            createdAtEpochMillis = journal.createdAtEpochMillis
        )
    }
}
