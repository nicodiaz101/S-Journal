package com.example.s_journal.di

import android.content.Context
import androidx.room.Room
import com.example.s_journal.data.local.dao.JournalDao
import com.example.s_journal.data.local.dao.JournalEntryDao
import com.example.s_journal.data.local.database.SJournalDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSJournalDatabase(
        @ApplicationContext context: Context
    ): SJournalDatabase {
        return Room.databaseBuilder(
            context,
            SJournalDatabase::class.java,
            SJournalDatabase.DATABASE_NAME
        )
            .addMigrations(SJournalDatabase.MIGRATION_1_2)
            .build()
    }

    @Provides
    @Singleton
    fun provideJournalDao(database: SJournalDatabase): JournalDao = database.journalDao()

    @Provides
    @Singleton
    fun provideJournalEntryDao(database: SJournalDatabase): JournalEntryDao = database.journalEntryDao()
}
