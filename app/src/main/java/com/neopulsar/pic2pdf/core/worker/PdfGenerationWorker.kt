package com.neopulsar.pic2pdf.core.worker

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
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
    private val pdfRepository: PdfRepository, // Changed from GeneratedPdfDao
    private val application: Application,
    private val billingClientWrapper: BillingClientWrapper,
    private val creditRepository: CreditRepository,
    private val thumbnailGenerator: ThumbnailGenerator
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val KEY_IMAGE_URIS = "image_uris"
        const val KEY_PAGE_SIZE = "page_size"
        const val KEY_SCALE_MODE = "scale_mode"
        const val KEY_OUTPUT_FILENAME = "output_filename"
        const val KEY_SHOW_PAGE_NUMBERS = "show_page_numbers"
        const val KEY_APPLY_WATERMARK = "apply_watermark"
        const val KEY_ORIENTATION = "orientation"       // <-- added key
        const val KEY_IMAGE_QUALITY = "image_quality"   // <-- added key

        // Progress keys
        const val KEY_PROGRESS_CURRENT = "progress_current"
        const val KEY_PROGRESS_TOTAL = "progress_total"

        // Result key
        const val KEY_RESULT_PDF_ID = "result_pdf_id"
    }

    override suspend fun doWork(): Result {
        lateinit var outputFileName: String

        return runCatching {
            // --- Extract input data ---
            val imageUris = inputData.getStringArray(KEY_IMAGE_URIS)?.map { it.toUri() }
                ?: error("Missing image URIs")
            val pageSize = inputData.getString(KEY_PAGE_SIZE)?.let(PageSize::valueOf)
                ?: error("Missing page size")
            val scaleMode = inputData.getString(KEY_SCALE_MODE)?.let(ScaleMode::valueOf)
                ?: error("Missing scale mode")
            outputFileName = inputData.getString(KEY_OUTPUT_FILENAME)
                ?: error("Missing output filename")

            val showPageNumbers = inputData.getBoolean(KEY_SHOW_PAGE_NUMBERS, true)
            val applyWatermark = inputData.getBoolean(KEY_APPLY_WATERMARK, true)

            // --- Extract new values ---
            val orientation = inputData.getString(KEY_ORIENTATION)?.let(PageOrientation::valueOf)
                ?: PageOrientation.PORTRAIT
            val imageQuality = inputData.getInt(KEY_IMAGE_QUALITY, 80) // default 80%

            // --- Billing / Credit Logic ---
            val isProUser = billingClientWrapper.isProUser.first()
            if (!isProUser) {
                creditRepository.useCredit()
            }

            // --- Generate PDF ---
            pdfCreator.createPdf(
                context = application,
                imageUris = imageUris,
                pageSize = pageSize,
                orientation = orientation, // <-- new param
                scaleMode = scaleMode,
                imageQuality = imageQuality, // <-- new param
                outputFileName = outputFileName,
                showPageNumbers = showPageNumbers,
                applyWatermark = applyWatermark,
                onProgress = { current, total ->
                    val progressData = workDataOf(
                        KEY_PROGRESS_CURRENT to current,
                        KEY_PROGRESS_TOTAL to total
                    )
                    setProgressAsync(progressData)
                }
            ).getOrThrow()
        }.fold(
            onSuccess = { createdUri ->
                val newPdfId = savePdfRecordToDatabase(outputFileName, createdUri)
                if (newPdfId != -1L) {
                    Result.success(workDataOf(KEY_RESULT_PDF_ID to newPdfId))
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

    /**
     * Saves generated PDF metadata to the database.
     * @return The inserted record ID or -1L if saving fails.
     */
    private suspend fun savePdfRecordToDatabase(fileName: String, uri: Uri): Long {
        return runCatching {
            val thumbnailPath = thumbnailGenerator.createThumbnail(application, uri)

            val fileSize = application.contentResolver
                .openFileDescriptor(uri, "r")
                ?.use { it.statSize } ?: 0L

            val entity = GeneratedPdfEntity(
                fileName = "$fileName.pdf",
                fileUri = uri.toString(),
                thumbnailPath = thumbnailPath,
                creationTimestamp = System.currentTimeMillis(),
                fileSizeInBytes = fileSize
            )
            // Use repository instead of DAO directly
            pdfRepository.insertPdf(entity)
        }.onFailure { it.printStackTrace() }
            .getOrDefault(-1L)
    }
}