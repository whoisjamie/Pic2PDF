package com.neopulsar.pic2pdf.core.worker

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.neopulsar.pic2pdf.MainActivity
import com.neopulsar.pic2pdf.Pic2PdfApp
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.data.repository.CreditRepository
import java.util.Calendar
import java.util.concurrent.TimeUnit

class CreditResetWorker(
        context: Context,
        workerParams: WorkerParameters,
        private val creditRepository: CreditRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        creditRepository.resetToDefault()

        val tapIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
                applicationContext, 0, tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, Pic2PdfApp.CREDITS_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_file_pdf)
                .setContentTitle(applicationContext.getString(R.string.notification_credits_reset_title))
                .setContentText(applicationContext.getString(R.string.notification_credits_reset_text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

        applicationContext.getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, notification)

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "credit_reset_worker"
        private const val NOTIFICATION_ID = 1002

        fun schedule(context: Context) {
            val now = Calendar.getInstance()
            val nextMidnight = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val initialDelay = nextMidnight.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<CreditResetWorker>(1, TimeUnit.DAYS)
                    .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                    .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
            )
        }
    }
}
