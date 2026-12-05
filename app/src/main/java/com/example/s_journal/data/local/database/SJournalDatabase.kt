package com.example.s_journal.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.s_journal.data.local.dao.JournalDao
import com.example.s_journal.data.local.dao.JournalEntryDao
import com.example.s_journal.data.local.entity.JournalEntity
import com.example.s_journal.data.local.entity.JournalEntryEntity

@Database(
    entities = [JournalEntity::class, JournalEntryEntity::class],
    version = 1,
    exportSchema = true
)
abstract class SJournalDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao
    abstract fun journalEntryDao(): JournalEntryDao

    companion object {
        const val DATABASE_NAME = "s_journal_v2.db"
    }
}
