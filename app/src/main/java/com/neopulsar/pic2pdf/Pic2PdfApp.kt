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

class Pic2PdfApp : Application(), Configuration.Provider, ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()

        // ✅ Initialize Google Ads
        MobileAds.initialize(this) {}

        // ✅ Start Koin
        startKoin {
            androidLogger(Level.INFO)
            androidContext(this@Pic2PdfApp)
            workManagerFactory()
            modules(appModule)
        }
    }

    // ✅ WorkManager logging
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    // ✅ Global Coil image loader
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .crossfade(true)
            .dispatcher(Dispatchers.IO) // Decode off main thread
            .bitmapConfig(Bitmap.Config.RGB_565) // Lighter memory
            .allowHardware(false) // Prevent GPU OOMs
            .respectCacheHeaders(false)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .logger(DebugLogger()) // Uncomment for debug tracing
            .build()
    }
}
