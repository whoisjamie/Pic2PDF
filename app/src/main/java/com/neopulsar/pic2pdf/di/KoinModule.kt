package com.neopulsar.pic2pdf.di

import androidx.room.ExperimentalRoomApi
import androidx.room.Room
import com.neopulsar.pic2pdf.MainViewModel
import com.neopulsar.pic2pdf.core.billing.BillingClientWrapper
import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.data.InMemoryCreationRepository
import com.neopulsar.pic2pdf.core.data.database.AppDatabase
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import com.neopulsar.pic2pdf.core.data.repository.RoomPdfRepository
import com.neopulsar.pic2pdf.core.data.repository.UserPreferencesRepository
import com.neopulsar.pic2pdf.core.image.BitmapImageProcessor
import com.neopulsar.pic2pdf.core.image.ImageProcessor
import com.neopulsar.pic2pdf.core.pdf.AndroidPdfCreator
import com.neopulsar.pic2pdf.core.pdf.PdfCreator
import com.neopulsar.pic2pdf.core.worker.PdfGenerationWorker
import com.neopulsar.pic2pdf.features.home.HomeViewModel
import com.neopulsar.pic2pdf.features.image_editor.ImageEditorViewModel
import com.neopulsar.pic2pdf.features.image_import.ImageImportViewModel
import com.neopulsar.pic2pdf.features.image_preview.ImagePreviewViewModel
import com.neopulsar.pic2pdf.features.pro.GoProViewModel
import com.neopulsar.pic2pdf.features.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.worker
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

@OptIn(ExperimentalRoomApi::class)
val appModule = module {
    single {
        Room.databaseBuilder(androidContext(), AppDatabase::class.java, "pic2pdf_database")
            .fallbackToDestructiveMigration(false)
            .setAutoCloseTimeout(30_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            .build()
    }
    single { get<AppDatabase>().generatedPdfDao() }
    single<PdfRepository> { RoomPdfRepository(get()) }
    single { UserPreferencesRepository(androidContext()) }
    single<CreationRepository> { InMemoryCreationRepository() }

    single<PdfCreator> { AndroidPdfCreator() }
    single<ImageProcessor> { BitmapImageProcessor() }

    viewModel { ImageImportViewModel(get()) }
    viewModel { MainViewModel(get()) }
    viewModel { HomeViewModel(get(), get(), get()) }
    viewModel { SettingsViewModel(get()) }
    viewModel { ImagePreviewViewModel(get()) }
    viewModel { params -> ImageEditorViewModel(params.get(), androidContext(), get(), get()) }
    viewModel { GoProViewModel(get()) }

    single { BillingClientWrapper(androidContext()) }
    worker { params -> PdfGenerationWorker(get(), get(), get(), get(), get()) }
}
