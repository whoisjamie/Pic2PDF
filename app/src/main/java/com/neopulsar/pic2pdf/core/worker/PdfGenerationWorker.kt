package com.neopulsar.pic2pdf.core.worker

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
    private val pdfRepository: PdfRepository,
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
        const val KEY_ORIENTATION = "orientation"
        const val KEY_IMAGE_QUALITY = "image_quality"

        const val KEY_PROGRESS_CURRENT = "progress_current"
        const val KEY_PROGRESS_TOTAL = "progress_total"

        const val KEY_RESULT_PDF_ID = "result_pdf_id"
    }

    override suspend fun doWork(): Result {
        val isProUser = billingClientWrapper.isProUser.first()

        // 1. Fast-fail credit check
        if (!isProUser) {
            val credits = creditRepository.creditBalance.first()
            if (credits <= 0) return Result.failure()
        }

        // 2. Extract inputs (fail outside runCatching)
        val imageUris = inputData.getStringArray(KEY_IMAGE_URIS)?.map { it.toUri() }
            ?: return Result.failure()
        val pageSize = inputData.getString(KEY_PAGE_SIZE)?.let(PageSize::valueOf)
            ?: return Result.failure()
        val scaleMode = inputData.getString(KEY_SCALE_MODE)?.let(ScaleMode::valueOf)
            ?: return Result.failure()
        val outputFileName = inputData.getString(KEY_OUTPUT_FILENAME)
            ?: return Result.failure()
        val showPageNumbers = inputData.getBoolean(KEY_SHOW_PAGE_NUMBERS, true)
        val applyWatermark = inputData.getBoolean(KEY_APPLY_WATERMARK, true)
        val orientation = inputData.getString(KEY_ORIENTATION)?.let(PageOrientation::valueOf)
            ?: PageOrientation.PORTRAIT
        val imageQuality = inputData.getInt(KEY_IMAGE_QUALITY, 80)

        // 3. Real execution
        return runCatching {
            pdfCreator.createPdf(
                context = applicationContext,
                imageUris = imageUris,
                pageSize = pageSize,
                orientation = orientation,
                scaleMode = scaleMode,
                imageQuality = imageQuality,
                outputFileName = outputFileName,
                showPageNumbers = showPageNumbers,
                applyWatermark = applyWatermark,
                onProgress = { current, total ->
                    setProgressAsync(
                        workDataOf(
                            KEY_PROGRESS_CURRENT to current,
                            KEY_PROGRESS_TOTAL to total
                        )
                    )
                }
            ).getOrThrow()
        }.fold(
            onSuccess = { createdUri ->

                // Deduct credit AFTER real success
                if (!isProUser) creditRepository.useCredit()

                // Store in DB
                val pdfId = savePdfRecordToDatabase(outputFileName, createdUri)

                // If DB store failed: still SUCCESS
                if (pdfId == -1L) {
                    return Result.success(
                        workDataOf(
                            KEY_RESULT_PDF_ID to -1L,
                            "file_uri" to createdUri.toString()
                        )
                    )
                }

                // Normal success
                Result.success(workDataOf(KEY_RESULT_PDF_ID to pdfId))
            },
            onFailure = { err ->
                err.printStackTrace()
                Result.failure(err.asWorkData())
            }
        )
    }

    private fun Throwable.asWorkData() = workDataOf(
        "error" to (message ?: this::class.java.simpleName),
        "type" to this::class.java.simpleName
    )


    private suspend fun savePdfRecordToDatabase(fileName: String, uri: Uri): Long {
        return runCatching {
            val thumbnailPath = thumbnailGenerator.createThumbnail(applicationContext, uri)
            val fileSize = applicationContext.contentResolver
                .openFileDescriptor(uri, "r")
                ?.use { it.statSize } ?: 0L

            val entity = GeneratedPdfEntity(
                fileName = "$fileName.pdf",
                fileUri = uri.toString(),
                thumbnailPath = thumbnailPath,
                creationTimestamp = System.currentTimeMillis(),
                fileSizeInBytes = fileSize
            )
            pdfRepository.insertPdf(entity)
        }.onFailure { it.printStackTrace() }
            .getOrDefault(-1L)
    }
}