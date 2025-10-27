package com.neopulsar.pic2pdf.di

import com.neopulsar.pic2pdf.core.image.BitmapImageProcessor
import com.neopulsar.pic2pdf.core.image.ImageProcessor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ImageModule {

    @Binds
    abstract fun bindImageProcessor(
        impl: BitmapImageProcessor
    ): ImageProcessor
}