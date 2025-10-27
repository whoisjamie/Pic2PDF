package com.neopulsar.pic2pdf.core.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GeneratedPdfDao {

    /**
     * Inserts a new PDF record into the database. If a record with the same ID
     * already exists, it will be replaced.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPdf(pdf: GeneratedPdfEntity)

    /**
     * Deletes a specific PDF record from the database.
     */
    @Delete
    suspend fun deletePdf(pdf: GeneratedPdfEntity)

    /**
     * Retrieves all PDF records from the database, ordered by creation time descending.
     * This returns a Flow, which means the UI will automatically update
     * whenever the data in this table changes.
     */
    @Query("SELECT * FROM generated_pdfs ORDER BY creationTimestamp DESC")
    fun getAllPdfsStream(): Flow<List<GeneratedPdfEntity>>
}