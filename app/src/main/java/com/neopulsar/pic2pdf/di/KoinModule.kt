package com.neopulsar.pic2pdf.di

import androidx.room.ExperimentalRoomApi
import androidx.room.Room
import com.neopulsar.pic2pdf.BuildConfig
import com.neopulsar.pic2pdf.MainViewModel
import com.neopulsar.pic2pdf.core.ads.RewardedAdManager
import com.neopulsar.pic2pdf.core.billing.BillingClientWrapper
import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.data.InMemoryCreationRepository
import com.neopulsar.pic2pdf.core.data.database.AppDatabase
import com.neopulsar.pic2pdf.core.data.repository.CreditRepository
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import com.neopulsar.pic2pdf.core.data.repository.RoomPdfRepository
import com.neopulsar.pic2pdf.core.data.repository.UserPreferencesRepository
import com.neopulsar.pic2pdf.core.image.BitmapImageProcessor
import com.neopulsar.pic2pdf.core.image.ImageProcessor
import com.neopulsar.pic2pdf.core.image.PdfRendererThumbnailGenerator
import com.neopulsar.pic2pdf.core.image.ThumbnailGenerator
import com.neopulsar.pic2pdf.core.pdf.AndroidPdfCreator
import com.neopulsar.pic2pdf.core.pdf.PdfCreator
import com.neopulsar.pic2pdf.core.worker.PdfGenerationWorker
import com.neopulsar.pic2pdf.features.credits.CreditsViewModel
import com.neopulsar.pic2pdf.features.home.HomeViewModel
import com.neopulsar.pic2pdf.features.image_editor.ImageEditorViewModel
import com.neopulsar.pic2pdf.features.image_import.ImageImportViewModel
import com.neopulsar.pic2pdf.features.image_preview.ImagePreviewViewModel
import com.neopulsar.pic2pdf.features.my_pdfs.MyPdfsViewModel
import com.neopulsar.pic2pdf.features.pdf_config.PdfConfigViewModel
import com.neopulsar.pic2pdf.features.pdf_progress.PdfProgressViewModel
import com.neopulsar.pic2pdf.features.pdf_result.PdfResultViewModel
import com.neopulsar.pic2pdf.features.pro.GoProViewModel
import com.neopulsar.pic2pdf.features.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.worker
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalRoomApi::class)
val appModule = module {
    single {
        val builder = Room.databaseBuilder(androidContext(), AppDatabase::class.java, "pic2pdf_database")
            .setAutoCloseTimeout(30_000, TimeUnit.MILLISECONDS)

        if (BuildConfig.DEBUG) {
            builder.fallbackToDestructiveMigration(true)
        }

        builder.build()
    }
    single { get<AppDatabase>().generatedPdfDao() }
    single<PdfRepository> { RoomPdfRepository(get(), androidContext()) }
    single { UserPreferencesRepository(androidContext()) }
    single<CreationRepository> { InMemoryCreationRepository() }
    single { CreditRepository(androidContext()) }

    single<PdfCreator> { AndroidPdfCreator() }
    single<ImageProcessor> { BitmapImageProcessor() }
    single<ThumbnailGenerator> { PdfRendererThumbnailGenerator() }

    viewModel { ImageImportViewModel(get()) }
    viewModel { MainViewModel(get()) }
    viewModel { HomeViewModel(get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get()) }
    viewModel { ImagePreviewViewModel(get(), androidContext()) }
    viewModel { GoProViewModel(get()) }
    viewModel { params -> ImageEditorViewModel(params.get(), get(), get()) }
    viewModel { params -> PdfProgressViewModel(params.get(), get()) }
    viewModel { params -> PdfResultViewModel(params.get(), get(), get()) }
    viewModel { MyPdfsViewModel(get()) }
    viewModel { CreditsViewModel(get(), get()) }
    viewModel { PdfConfigViewModel(get(), get(), get()) }


    single { RewardedAdManager(androidContext()) }
    single { BillingClientWrapper(androidContext()) }
    worker { _ -> PdfGenerationWorker(get(), get(), get(), get(), get(), get(), get(),get()) }
}
