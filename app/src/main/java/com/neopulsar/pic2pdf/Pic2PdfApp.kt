package com.neopulsar.pic2pdf

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.request.CachePolicy
import coil.util.DebugLogger
import com.google.android.gms.ads.MobileAds
import com.neopulsar.pic2pdf.di.appModule
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import org.koin.androidx.workmanager.factory.KoinWorkerFactory

class Pic2PdfApp : Application(), Configuration.Provider, ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        Log.d("Pic2PdfApp", "onCreate")

        MobileAds.initialize(this) {}

        startKoin {
            androidLogger(Level.INFO)
            androidContext(this@Pic2PdfApp)
            workManagerFactory()
            modules(appModule)
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .setWorkerFactory(KoinWorkerFactory())
            .build()

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .crossfade(true)
            .dispatcher(Dispatchers.IO)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .allowHardware(false)
            .respectCacheHeaders(false)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .logger(DebugLogger())
            .build()
}
