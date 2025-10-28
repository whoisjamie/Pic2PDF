package com.neopulsar.pic2pdf.core.worker

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.neopulsar.pic2pdf.core.data.database.dao.GeneratedPdfDao
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.pdf.PdfCreator
import com.neopulsar.pic2pdf.features.pdfbuilder.PageSize
import com.neopulsar.pic2pdf.features.pdfbuilder.ScaleMode

class PdfGenerationWorker(
    context: Context,
    params: WorkerParameters,
    private val pdfCreator: PdfCreator,
    private val pdfDao: GeneratedPdfDao
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_IMAGE_URIS = "image_uris"
        const val KEY_PAGE_SIZE = "page_size"
        const val KEY_SCALE_MODE = "scale_mode"
        const val KEY_OUTPUT_FILENAME = "output_filename"
        const val KEY_RESULT_URI = "result_uri"
        const val KEY_SHOW_PAGE_NUMBERS = "show_page_numbers"
    }

    override suspend fun doWork(): Result {
        try {
            // ✅ Extract and validate input data
            val imageUris = inputData.getStringArray(KEY_IMAGE_URIS)?.map { it.toUri() }
                ?: return Result.failure()
            val pageSize = inputData.getString(KEY_PAGE_SIZE)?.let(PageSize::valueOf)
                ?: return Result.failure()
            val scaleMode = inputData.getString(KEY_SCALE_MODE)?.let(ScaleMode::valueOf)
                ?: return Result.failure()
            val outputFileName = inputData.getString(KEY_OUTPUT_FILENAME)
                ?: return Result.failure()
            val showPageNumbers = inputData.getBoolean(KEY_SHOW_PAGE_NUMBERS, true)

            // Create the PDF using PdfCreator
            val result = pdfCreator.createPdf(
                context = applicationContext,
                imageUris = imageUris,
                pageSize = pageSize,
                scaleMode = scaleMode,
                outputFileName = outputFileName,
                showPageNumbers = showPageNumbers
            )

            return result.fold(
                onSuccess = { createdUri ->
                    // Save metadata to database
                    savePdfRecord(outputFileName, createdUri)

                    // Return URI for chaining
                    val outputData = workDataOf(KEY_RESULT_URI to createdUri.toString())
                    Result.success(outputData)
                },
                onFailure = { Result.failure() }
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.failure()
        }
    }

    /**
     * Save the generated PDF metadata to the database.
     * This is non-critical — failure here won’t fail the worker.
     */
    private suspend fun savePdfRecord(fileName: String, uri: Uri) {
        runCatching {
            val fileSize = applicationContext.contentResolver
                .openFileDescriptor(uri, "r")
                ?.use { it.statSize } ?: 0L

            val entity = GeneratedPdfEntity(
                fileName = "$fileName.pdf",
                fileUri = uri.toString(),
                creationTimestamp = System.currentTimeMillis(),
                fileSizeInBytes = fileSize
            )
            pdfDao.insertPdf(entity)
        }.onFailure {
            it.printStackTrace() // Non-fatal logging only
        }
    }
}
