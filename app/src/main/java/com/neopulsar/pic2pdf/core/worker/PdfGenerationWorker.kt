package com.neopulsar.pic2pdf.core.worker

import android.app.Application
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
    // These @Assisted parameters are required by the HiltWorker contract.
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    // These are our app's dependencies, which Hilt will provide.
    private val pdfCreator: PdfCreator,
    private val pdfDao: GeneratedPdfDao,
    private val application: Application // Inject the Application context directly for stability.
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val KEY_IMAGE_URIS = "image_uris"
        const val KEY_PAGE_SIZE = "page_size"
        const val KEY_SCALE_MODE = "scale_mode"
        const val KEY_OUTPUT_FILENAME = "output_filename"
        const val KEY_RESULT_URI = "result_uri"
        const val KEY_SHOW_PAGE_NUMBERS = "show_page_numbers"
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
        val showPageNumbers = inputData.getBoolean(KEY_SHOW_PAGE_NUMBERS, true)

        // Convert the raw data into the types our PdfCreator understands.
        val imageUris = imageUriStrings.map { it.toUri() }
        val pageSize = PageSize.valueOf(pageSizeStr)
        val scaleMode = ScaleMode.valueOf(scaleModeStr)

        // Call our PDF creation logic, using the injected Application context.
        val result = pdfCreator.createPdf(
            context = application,
            imageUris = imageUris,
            pageSize = pageSize,
            scaleMode = scaleMode,
            outputFileName = outputFileName,
            showPageNumbers = showPageNumbers
        )

        // Handle the success or failure of the PDF creation.
        return result.fold(
            onSuccess = { createdUri ->
                // If PDF was created, save its metadata to our database.
                savePdfRecordToDatabase(outputFileName, createdUri)

                // Pass the URI of the created file as output data for potential future use.
                val outputData = workDataOf(KEY_RESULT_URI to createdUri.toString())
                Result.success(outputData)
            },
            onFailure = {
                // If PDF creation failed, propagate the failure back to WorkManager.
                Result.failure()
            }
        )
    }

    /**
     * Creates a GeneratedPdfEntity and inserts it into the Room database.
     */
    private suspend fun savePdfRecordToDatabase(fileName: String, uri: Uri) {
        try {
            // Get file size from the content resolver using the injected Application context.
            val fileSize = application.contentResolver.openFileDescriptor(uri, "r")?.use {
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
            // Log the error, but don't fail the worker. The PDF file was still created,
            // so we consider the main task a success even if the database save fails.
            e.printStackTrace()
        }
    }
}