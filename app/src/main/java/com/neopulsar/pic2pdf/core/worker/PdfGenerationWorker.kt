package com.neopulsar.pic2pdf.core.worker

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.neopulsar.pic2pdf.core.billing.BillingClientWrapper
import com.neopulsar.pic2pdf.core.data.database.dao.GeneratedPdfDao
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.ScaleMode
import com.neopulsar.pic2pdf.core.pdf.PdfCreator
import kotlinx.coroutines.flow.first

class PdfGenerationWorker(
    appContext: Context,
    workerParams: WorkerParameters,
    private val pdfCreator: PdfCreator,
    private val pdfDao: GeneratedPdfDao,
    private val billingClientWrapper: BillingClientWrapper
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val KEY_IMAGE_URIS = "image_uris"
        const val KEY_PAGE_SIZE = "page_size"
        const val KEY_SCALE_MODE = "scale_mode"
        const val KEY_OUTPUT_FILENAME = "output_filename"
        const val KEY_RESULT_URI = "result_uri"
        const val KEY_SHOW_PAGE_NUMBERS = "show_page_numbers"
        const val KEY_APPLY_WATERMARK = "apply_watermark"
    }

    override suspend fun doWork(): Result = runCatching {
        val imageUris = inputData.getStringArray(KEY_IMAGE_URIS)?.map { it.toUri() }
            ?: return Result.failure()
        val pageSize = inputData.getString(KEY_PAGE_SIZE)?.let(PageSize::valueOf)
            ?: return Result.failure()
        val scaleMode = inputData.getString(KEY_SCALE_MODE)?.let(ScaleMode::valueOf)
            ?: return Result.failure()
        val outputFileName = inputData.getString(KEY_OUTPUT_FILENAME)
            ?: return Result.failure()
        val showPageNumbers = inputData.getBoolean(KEY_SHOW_PAGE_NUMBERS, true)
        val isPro = billingClientWrapper.isProUser.first()
        val applyWatermark = inputData.getBoolean(KEY_APPLY_WATERMARK, true)


        val result = pdfCreator.createPdf(
            context = applicationContext,
            imageUris = imageUris,
            pageSize = pageSize,
            scaleMode = scaleMode,
            outputFileName = outputFileName,
            showPageNumbers = showPageNumbers,
            applyWatermark = applyWatermark
        )

        result.fold(
            onSuccess = { uri ->
                savePdfRecord(outputFileName, uri)
                Result.success(workDataOf(KEY_RESULT_URI to uri.toString()))
            },
            onFailure = { Result.failure() }
        )
    }.getOrElse {
        it.printStackTrace()
        Result.failure()
    }

    private suspend fun savePdfRecord(fileName: String, uri: Uri) {
        runCatching {
            val fileSize = applicationContext.contentResolver
                .openFileDescriptor(uri, "r")
                ?.use { it.statSize } ?: 0L

            pdfDao.insertPdf(
                GeneratedPdfEntity(
                    fileName = "$fileName.pdf",
                    fileUri = uri.toString(),
                    creationTimestamp = System.currentTimeMillis(),
                    fileSizeInBytes = fileSize
                )
            )
        }.onFailure { it.printStackTrace() }
    }
}
