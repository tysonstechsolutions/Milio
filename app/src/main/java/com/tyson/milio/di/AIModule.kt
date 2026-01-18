package com.tyson.milio.di

import com.tyson.milio.ai.ClaudeClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for AI-related dependencies.
 */
@Module
@InstallIn(SingletonComponent::class)
object AIModule {

    @Provides
    @Singleton
    fun provideClaudeClient(): ClaudeClient {
        return ClaudeClient()
    }
}
