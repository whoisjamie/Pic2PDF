package com.neopulsar.pic2pdf

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import com.google.android.gms.ads.MobileAds
import com.neopulsar.pic2pdf.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class Pic2PdfApp : Application(), Configuration.Provider {

    override fun onCreate() {
        super.onCreate()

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
            .build()
}
