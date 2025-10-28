package com.neopulsar.pic2pdf.core.data.repository

import com.neopulsar.pic2pdf.core.data.database.dao.GeneratedPdfDao
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import kotlinx.coroutines.flow.Flow

/**
 * The Room-based implementation of the PdfRepository.
 * It uses the GeneratedPdfDao to interact with the database.
 */
class RoomPdfRepository(
    private val pdfDao: GeneratedPdfDao
) : PdfRepository {

    override fun getRecentPdfsStream(): Flow<List<GeneratedPdfEntity>> {
        return pdfDao.getAllPdfsStream()
    }

    override suspend fun deletePdf(pdf: GeneratedPdfEntity) {
        pdfDao.deletePdf(pdf)
    }
}