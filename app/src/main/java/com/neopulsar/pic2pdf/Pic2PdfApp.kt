package com.neopulsar.pic2pdf

import android.app.Application
import com.neopulsar.pic2pdf.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin

class Pic2PdfApp : Application() {
    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidLogger() // Optional: for Koin logging
            androidContext(this@Pic2PdfApp)
            workManagerFactory() // IMPORTANT: Initializes WorkManager for Koin
            modules(appModule) // Load our dependency definitions
        }
    }
}