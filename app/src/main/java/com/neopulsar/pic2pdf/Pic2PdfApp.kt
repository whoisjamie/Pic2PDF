package com.neopulsar.pic2pdf

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.request.CachePolicy
import coil.util.DebugLogger
import com.neopulsar.pic2pdf.core.worker.CreditResetWorker
import kotlinx.coroutines.Dispatchers
import org.koin.androidx.workmanager.factory.KoinWorkerFactory

class Pic2PdfApp : Application(), Configuration.Provider, ImageLoaderFactory {

    companion object {
        const val PDF_NOTIFICATION_CHANNEL_ID = "pdf_generation_channel"
        const val PDF_COMPLETE_CHANNEL_ID = "pdf_complete_channel"
        const val CREDITS_CHANNEL_ID = "daily_credits_channel"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        CreditResetWorker.schedule(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val progressChannel = NotificationChannel(
                PDF_NOTIFICATION_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val completeChannel = NotificationChannel(
                PDF_COMPLETE_CHANNEL_ID,
                getString(R.string.notification_complete_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notification_complete_channel_desc)
                setShowBadge(true)
            }
            val creditsChannel = NotificationChannel(
                CREDITS_CHANNEL_ID,
                getString(R.string.notification_channel_credits_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notification_channel_credits_desc)
                setShowBadge(true)
            }
            getSystemService(NotificationManager::class.java)
                .createNotificationChannels(listOf(progressChannel, completeChannel, creditsChannel))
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
