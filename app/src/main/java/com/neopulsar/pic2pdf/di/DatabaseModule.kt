package com.neopulsar.pic2pdf.di

import android.content.Context
import androidx.room.Room
import com.neopulsar.pic2pdf.core.data.database.AppDatabase
import com.neopulsar.pic2pdf.core.data.database.dao.GeneratedPdfDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "pic2pdf_database"
        ).build()
    }

    @Provides
    @Singleton
    fun provideGeneratedPdfDao(appDatabase: AppDatabase): GeneratedPdfDao {
        return appDatabase.generatedPdfDao()
    }
}