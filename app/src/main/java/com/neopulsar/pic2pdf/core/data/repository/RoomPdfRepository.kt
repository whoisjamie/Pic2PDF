package com.neopulsar.pic2pdf.core.data.repository

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import androidx.core.net.toUri
import com.neopulsar.pic2pdf.core.data.database.dao.GeneratedPdfDao
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * The Room-based implementation of the PdfRepository. Handles CRUD operations and file metadata
 * sync with MediaStore.
 */
class RoomPdfRepository(private val pdfDao: GeneratedPdfDao, private val context: Context) :
        PdfRepository {

    override suspend fun renamePdf(pdf: GeneratedPdfEntity, newName: String): Result<Unit> =
            withContext(Dispatchers.IO) {
                return@withContext try {
                    val contentValues =
                            ContentValues().apply {
                                // Ensure new name has the .pdf extension
                                val finalName =
                                        if (newName.endsWith(".pdf")) newName else "$newName.pdf"
                                put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
                            }

                    // Update MediaStore entry
                    context.contentResolver.update(pdf.fileUri.toUri(), contentValues, null, null)

                    // Update Room database record
                    val updatedPdf =
                            pdf.copy(
                                    fileName =
                                            contentValues.getAsString(
                                                    MediaStore.MediaColumns.DISPLAY_NAME
                                            )
                            )
                    pdfDao.insertPdf(updatedPdf)

                    Result.success(Unit)
                } catch (e: Exception) {
                    e.printStackTrace()
                    Result.failure(e)
                }
            }

    override suspend fun insertPdf(pdf: GeneratedPdfEntity): Long {
        return pdfDao.insertPdf(pdf)
    }

    override fun getPdfStream(id: Long): Flow<GeneratedPdfEntity?> {
        return pdfDao.getPdfStreamById(id)
    }

    override fun getRecentPdfsStream(): Flow<List<GeneratedPdfEntity>> {
        return pdfDao.getAllPdfsStream()
    }

    override suspend fun deletePdf(pdf: GeneratedPdfEntity) {
        pdfDao.deletePdf(pdf)
    }

    override suspend fun deletePdfFiles(pdf: GeneratedPdfEntity): Unit =
            withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.delete(pdf.fileUri.toUri(), null, null)
                    pdf.thumbnailPath?.let { path ->
                        val file = File(path)
                        if (file.exists() && file.isFile) {
                            file.delete()
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

    override suspend fun setFavorite(id: Long, isFavorite: Boolean) {
        pdfDao.setFavorite(id, isFavorite)
    }

    override suspend fun clearHistory(): Unit =
            withContext(Dispatchers.IO) {
                pdfDao.clearHistory()
                // Also clear the cached filtered/cropped images
                clearCacheDirectory()
            }

    private fun clearCacheDirectory() {
        context.cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && file.extension in listOf("jpg", "jpeg", "png")) {
                file.delete()
            }
        }
    }
}
