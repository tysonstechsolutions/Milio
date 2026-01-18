package com.tyson.milio.di

import com.tyson.milio.data.MilioDatabase
import com.tyson.milio.data.repository.MilioRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideMilioRepository(database: MilioDatabase): MilioRepository {
        return MilioRepository(database)
    }
}
