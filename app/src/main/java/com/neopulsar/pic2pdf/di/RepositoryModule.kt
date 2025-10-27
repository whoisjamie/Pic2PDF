package com.neopulsar.pic2pdf.di

import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.data.InMemoryCreationRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent

@Module
@InstallIn(ActivityRetainedComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindCreationRepository(
        impl: InMemoryCreationRepository
    ): CreationRepository
}