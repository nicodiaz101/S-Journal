package com.example.s_journal.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.s_journal.data.local.dao.JournalDao
import com.example.s_journal.data.local.dao.JournalEntryDao
import com.example.s_journal.data.local.entity.JournalEntity
import com.example.s_journal.data.local.entity.JournalEntryEntity

@Database(
    entities = [JournalEntity::class, JournalEntryEntity::class],
    version = 2,
    exportSchema = true
)
abstract class SJournalDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao
    abstract fun journalEntryDao(): JournalEntryDao

    companion object {
        const val DATABASE_NAME = "s_journal_v2.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE journal_entries ADD COLUMN is_locked INTEGER NOT NULL DEFAULT 0"
                )
            }
        }
    }
}
