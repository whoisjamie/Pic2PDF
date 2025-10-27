package com.neopulsar.pic2pdf.core.worker

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.neopulsar.pic2pdf.core.data.database.dao.GeneratedPdfDao
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.pdf.PdfCreator
import com.neopulsar.pic2pdf.features.pdfbuilder.PageSize
import com.neopulsar.pic2pdf.features.pdfbuilder.ScaleMode
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class PdfGenerationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val pdfCreator: PdfCreator,
    private val pdfDao: GeneratedPdfDao
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val KEY_IMAGE_URIS = "image_uris"
        const val KEY_PAGE_SIZE = "page_size"
        const val KEY_SCALE_MODE = "scale_mode"
        const val KEY_OUTPUT_FILENAME = "output_filename"
        const val KEY_RESULT_URI = "result_uri"
    }

    /**
     * This is the entry point for the background work. WorkManager calls this function.
     * It's where we extract our input data, call our business logic (PdfCreator),
     * and return the result of the operation.
     */
    override suspend fun doWork(): Result {
        // Extract the input data passed from the ViewModel.
        val imageUriStrings = inputData.getStringArray(KEY_IMAGE_URIS) ?: return Result.failure()
        val pageSizeStr = inputData.getString(KEY_PAGE_SIZE) ?: return Result.failure()
        val scaleModeStr = inputData.getString(KEY_SCALE_MODE) ?: return Result.failure()
        val outputFileName = inputData.getString(KEY_OUTPUT_FILENAME) ?: return Result.failure()

        // Convert the raw data into the types our PdfCreator understands.
        val imageUris = imageUriStrings.map { it.toUri() }
        val pageSize = PageSize.valueOf(pageSizeStr)
        val scaleMode = ScaleMode.valueOf(scaleModeStr)

        // Call our PDF creation logic.
        val result = pdfCreator.createPdf(
            context = applicationContext,
            imageUris = imageUris,
            pageSize = pageSize,
            scaleMode = scaleMode,
            outputFileName = outputFileName
        )

        return result.fold(
            onSuccess = { createdUri ->
                // <-- THIS IS THE NEW LOGIC -->
                savePdfRecordToDatabase(outputFileName, createdUri)

                val outputData = workDataOf(KEY_RESULT_URI to createdUri.toString())
                Result.success(outputData)
            },
            onFailure = {
                Result.failure()
            }
        )
    }

    /**
     * Creates a GeneratedPdfEntity and inserts it into the Room database.
     */
    private suspend fun savePdfRecordToDatabase(fileName: String, uri: Uri) {
        try {
            // Get file size from the content resolver
            val fileSize = applicationContext.contentResolver.openFileDescriptor(uri, "r")?.use {
                it.statSize
            } ?: 0L

            val entity = GeneratedPdfEntity(
                fileName = "$fileName.pdf",
                fileUri = uri.toString(),
                creationTimestamp = System.currentTimeMillis(),
                fileSizeInBytes = fileSize
            )
            pdfDao.insertPdf(entity)
        } catch (e: Exception) {
            // Log the error, but don't fail the worker. The PDF was still created.
            e.printStackTrace()
        }
    }
}