package com.neopulsar.pic2pdf.di

import com.neopulsar.pic2pdf.core.pdf.AndroidPdfCreator
import com.neopulsar.pic2pdf.core.pdf.PdfCreator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PdfModule {

    @Binds
    @Singleton
    abstract fun bindPdfCreator(
        impl: AndroidPdfCreator
    ): PdfCreator
}