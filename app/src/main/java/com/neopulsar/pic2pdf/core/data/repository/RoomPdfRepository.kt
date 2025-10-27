package com.neopulsar.pic2pdf.core.data.repository

import com.neopulsar.pic2pdf.core.data.database.dao.GeneratedPdfDao
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The Room-based implementation of the PdfRepository.
 * It uses the GeneratedPdfDao to interact with the database.
 */
@Singleton
class RoomPdfRepository @Inject constructor(
    private val pdfDao: GeneratedPdfDao
) : PdfRepository {

    override fun getRecentPdfsStream(): Flow<List<GeneratedPdfEntity>> {
        return pdfDao.getAllPdfsStream()
    }

    override suspend fun deletePdf(pdf: GeneratedPdfEntity) {
        pdfDao.deletePdf(pdf)
    }
}