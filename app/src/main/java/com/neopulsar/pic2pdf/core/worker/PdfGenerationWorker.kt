package com.neopulsar.pic2pdf.core.worker

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.neopulsar.pic2pdf.Pic2PdfApp
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.billing.BillingClientWrapper
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.data.repository.CreditRepository
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import com.neopulsar.pic2pdf.core.image.ThumbnailGenerator
import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.ScaleMode
import com.neopulsar.pic2pdf.core.pdf.PdfCreator
import kotlinx.coroutines.flow.first

class PdfGenerationWorker(
        context: Context,
        workerParams: WorkerParameters,
        private val pdfCreator: PdfCreator,
        private val pdfRepository: PdfRepository,
        private val billingClientWrapper: BillingClientWrapper,
        private val creditRepository: CreditRepository,
        private val thumbnailGenerator: ThumbnailGenerator
) : CoroutineWorker(context, workerParams) {

        companion object {
                private const val NOTIFICATION_ID = 1001

                const val KEY_IMAGE_URIS = "image_uris"
                const val KEY_PAGE_SIZE = "page_size"
                const val KEY_SCALE_MODE = "scale_mode"
                const val KEY_MARGIN = "margin"
                const val KEY_OUTPUT_FILENAME = "output_filename"
                const val KEY_SHOW_PAGE_NUMBERS = "show_page_numbers"
                const val KEY_APPLY_WATERMARK = "apply_watermark"
                const val KEY_ORIENTATION = "orientation"
                const val KEY_IMAGE_QUALITY = "image_quality"
                const val KEY_PAGE_COUNT = "page_count"
                const val KEY_DPI = "dpi"
                const val KEY_AUTO_ENHANCE = "auto_enhance"
                const val KEY_CUSTOM_WATERMARK_TEXT = "custom_watermark_text"
                const val KEY_PASSWORD = "password"
                const val KEY_IMAGES_PER_PAGE = "images_per_page"
                const val KEY_OCR_ENABLED = "ocr_enabled"

                const val KEY_PROGRESS_CURRENT = "progress_current"
                const val KEY_PROGRESS_TOTAL = "progress_total"

                const val KEY_RESULT_PDF_ID = "result_pdf_id"
                const val KEY_SHOULD_SHOW_REVIEW = "should_show_review"

                private const val COMPLETE_NOTIFICATION_ID = 1002
        }

        override suspend fun doWork(): Result {
                setForeground(createForegroundInfo())

                lateinit var outputFileName: String
                val isProUser = billingClientWrapper.isProUser.first()
                var pageCount = 0

                if (!isProUser) {
                        val credits = creditRepository.creditBalance.first()
                        if (credits <= 0) return Result.failure()
                }

                return runCatching {
                                val imageUris = inputData.getStringArray(KEY_IMAGE_URIS)
                                        ?.map { it.toUri() } ?: error("Missing image URIs")

                                val pageSize = inputData.getString(KEY_PAGE_SIZE)
                                        ?.let(PageSize::valueOf) ?: error("Missing page size")
                                val scaleMode = inputData.getString(KEY_SCALE_MODE)
                                        ?.let(ScaleMode::valueOf) ?: error("Missing scale mode")
                                val margin = inputData.getString(KEY_MARGIN)
                                        ?.let(com.neopulsar.pic2pdf.core.model.PdfMargin::valueOf)
                                        ?: com.neopulsar.pic2pdf.core.model.PdfMargin.NONE
                                outputFileName = inputData.getString(KEY_OUTPUT_FILENAME)
                                        ?: error("Missing output filename")
                                val showPageNumbers = inputData.getBoolean(KEY_SHOW_PAGE_NUMBERS, true)
                                val applyWatermark = inputData.getBoolean(KEY_APPLY_WATERMARK, true)
                                val orientation = inputData.getString(KEY_ORIENTATION)
                                        ?.let(PageOrientation::valueOf) ?: PageOrientation.PORTRAIT
                                val imageQuality = inputData.getInt(KEY_IMAGE_QUALITY, 80)
                                val dpi = inputData.getString(KEY_DPI)
                                        ?.let(com.neopulsar.pic2pdf.core.model.PdfDpi::valueOf)
                                        ?: com.neopulsar.pic2pdf.core.model.PdfDpi.DPI_150
                                val autoEnhance = inputData.getBoolean(KEY_AUTO_ENHANCE, false)
                                val customWatermarkText = inputData.getString(KEY_CUSTOM_WATERMARK_TEXT) ?: ""
                                val password = inputData.getString(KEY_PASSWORD) ?: ""
                                val imagesPerPage = inputData.getString(KEY_IMAGES_PER_PAGE)
                                        ?.let { runCatching { com.neopulsar.pic2pdf.core.model.ImagesPerPage.valueOf(it) }.getOrNull() }
                                        ?: com.neopulsar.pic2pdf.core.model.ImagesPerPage.ONE
                                val ocrEnabled = inputData.getBoolean(KEY_OCR_ENABLED, false)

                                // Actual PDF page count depends on how many images fit per page
                                pageCount = kotlin.math.ceil(imageUris.size.toDouble() / imagesPerPage.count).toInt()

                                pdfCreator.createPdf(
                                        context = applicationContext,
                                        imageUris = imageUris,
                                        pageSize = pageSize,
                                        dpi = dpi,
                                        orientation = orientation,
                                        scaleMode = scaleMode,
                                        margin = margin,
                                        imageQuality = imageQuality,
                                        outputFileName = outputFileName,
                                        showPageNumbers = showPageNumbers,
                                        applyWatermark = applyWatermark,
                                        customWatermarkText = customWatermarkText,
                                        autoEnhance = autoEnhance,
                                        password = password,
                                        imagesPerPage = imagesPerPage,
                                        ocrEnabled = ocrEnabled,
                                        onProgress = { current, total ->
                                                setProgressAsync(workDataOf(
                                                        KEY_PROGRESS_CURRENT to current,
                                                        KEY_PROGRESS_TOTAL to total
                                                ))
                                        }
                                ).getOrThrow()
                        }
                        .fold(
                                onSuccess = { createdUri ->
                                        if (!isProUser) creditRepository.useCredit()
                                        val totalPdfs = creditRepository.incrementPdfCount()
                                        val shouldShowReview = totalPdfs > 0 && totalPdfs % 3 == 0
                                        sendCompletionNotification(createdUri, outputFileName)
                                        val newPdfId = savePdfRecordToDatabase(outputFileName, createdUri, pageCount)
                                        if (newPdfId != -1L) {
                                                Result.success(workDataOf(
                                                        KEY_RESULT_PDF_ID to newPdfId,
                                                        KEY_SHOULD_SHOW_REVIEW to shouldShowReview
                                                ))
                                        } else {
                                                Result.failure()
                                        }
                                },
                                onFailure = {
                                        it.printStackTrace()
                                        Result.failure()
                                }
                        )
        }

        private fun createForegroundInfo(): ForegroundInfo {
                val notification: Notification = NotificationCompat.Builder(
                                applicationContext, Pic2PdfApp.PDF_NOTIFICATION_CHANNEL_ID
                        )
                        .setContentTitle(applicationContext.getString(R.string.notification_title))
                        .setContentText(applicationContext.getString(R.string.notification_text))
                        .setSmallIcon(R.drawable.ic_file_pdf)
                        .setOngoing(true)
                        .setProgress(0, 0, true)
                        .build()
                return ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        }

        private fun sendCompletionNotification(uri: Uri, fileName: String) {
                val openIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/pdf")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val openPi = PendingIntent.getActivity(
                        applicationContext, COMPLETE_NOTIFICATION_ID,
                        Intent.createChooser(openIntent, applicationContext.getString(R.string.open_pdf_chooser_title))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val sharePi = PendingIntent.getActivity(
                        applicationContext, COMPLETE_NOTIFICATION_ID + 1,
                        Intent.createChooser(shareIntent, applicationContext.getString(R.string.btn_share_pdf))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(applicationContext, Pic2PdfApp.PDF_COMPLETE_CHANNEL_ID)
                        .setContentTitle(applicationContext.getString(R.string.notification_complete_title))
                        .setContentText(applicationContext.getString(R.string.notification_complete_text, "$fileName.pdf"))
                        .setSmallIcon(R.drawable.ic_file_pdf)
                        .setAutoCancel(true)
                        .setContentIntent(openPi)
                        .addAction(0, applicationContext.getString(R.string.btn_open_pdf), openPi)
                        .addAction(0, applicationContext.getString(R.string.btn_share_pdf), sharePi)
                        .build()

                applicationContext.getSystemService(NotificationManager::class.java)
                        .notify(COMPLETE_NOTIFICATION_ID, notification)
        }

        private suspend fun savePdfRecordToDatabase(fileName: String, uri: Uri, pageCount: Int): Long {
                return runCatching {
                                val thumbnailPath = thumbnailGenerator.createThumbnail(applicationContext, uri)
                                val fileSize = applicationContext.contentResolver
                                        .openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0L
                                val entity = GeneratedPdfEntity(
                                        fileName = "$fileName.pdf",
                                        fileUri = uri.toString(),
                                        thumbnailPath = thumbnailPath,
                                        creationTimestamp = System.currentTimeMillis(),
                                        fileSizeInBytes = fileSize,
                                        pageCount = pageCount
                                )
                                pdfRepository.insertPdf(entity)
                        }
                        .onFailure { it.printStackTrace() }
                        .getOrDefault(-1L)
        }
}
