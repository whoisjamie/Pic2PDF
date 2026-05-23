package com.neopulsar.pic2pdf.core.data.repository

import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import kotlinx.coroutines.flow.Flow

/**
 * Interface for accessing PDF data. This abstracts the data source (in this case, Room database)
 * from the ViewModels.
 */
interface PdfRepository {
    /** Retrieves a real-time stream of all generated PDFs, ordered by most recent. */
    fun getRecentPdfsStream(): Flow<List<GeneratedPdfEntity>>

    /** Inserts a new PDF record. Returns the new row ID. */
    suspend fun insertPdf(pdf: GeneratedPdfEntity): Long

    /** Deletes a given PDF record from the data source. */
    suspend fun deletePdf(pdf: GeneratedPdfEntity)

    /** Deletes the actual physical PDF file and thumbnail. */
    suspend fun deletePdfFiles(pdf: GeneratedPdfEntity)

    suspend fun renamePdf(pdf: GeneratedPdfEntity, newName: String): Result<Unit>

    suspend fun clearHistory()
    fun getPdfStream(id: Long): Flow<GeneratedPdfEntity?>
    suspend fun setFavorite(id: Long, isFavorite: Boolean)
}
