package com.neopulsar.pic2pdf.di

import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import com.neopulsar.pic2pdf.core.data.repository.RoomPdfRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SingletonRepositoryModule {

    // This binding is for a @Singleton repository, so it belongs here.
    @Binds
    abstract fun bindPdfRepository(
        impl: RoomPdfRepository
    ): PdfRepository
}