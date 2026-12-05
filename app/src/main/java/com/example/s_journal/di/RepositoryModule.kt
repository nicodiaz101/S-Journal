package com.example.s_journal.di

import com.example.s_journal.data.local.datastore.PreferencesRepositoryImpl
import com.example.s_journal.data.local.inkstorage.StrokeFileRepositoryImpl
import com.example.s_journal.data.repository.EntryRepositoryImpl
import com.example.s_journal.data.repository.JournalRepositoryImpl
import com.example.s_journal.domain.repository.EntryRepository
import com.example.s_journal.domain.repository.JournalRepository
import com.example.s_journal.domain.repository.PreferencesRepository
import com.example.s_journal.domain.repository.StrokeFileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindJournalRepository(impl: JournalRepositoryImpl): JournalRepository

    @Binds
    @Singleton
    abstract fun bindEntryRepository(impl: EntryRepositoryImpl): EntryRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindStrokeFileRepository(impl: StrokeFileRepositoryImpl): StrokeFileRepository
}
