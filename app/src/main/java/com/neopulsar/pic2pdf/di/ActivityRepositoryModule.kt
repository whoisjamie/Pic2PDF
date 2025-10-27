package com.neopulsar.pic2pdf.di

import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.data.InMemoryCreationRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.hilt.android.scopes.ActivityRetainedScoped

@Module
@InstallIn(ActivityRetainedComponent::class) // Correct scope for Activity-level components
abstract class ActivityRepositoryModule {

    // This binding is for an @ActivityRetainedScoped repository, so it belongs here.
    @Binds
    @ActivityRetainedScoped // Explicitly scope the binding itself
    abstract fun bindCreationRepository(
        impl: InMemoryCreationRepository
    ): CreationRepository
}