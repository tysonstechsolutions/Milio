package com.tyson.milio.di

import com.tyson.milio.services.DynamicScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ServiceModule {

    @Provides
    @Singleton
    fun provideDynamicScheduler(): DynamicScheduler {
        return DynamicScheduler()
    }
}
