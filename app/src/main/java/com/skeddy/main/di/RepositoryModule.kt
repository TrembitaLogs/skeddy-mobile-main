package com.skeddy.main.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

// Provides repository bindings as singletons.
// Providers will be added as repositories are implemented.
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule
