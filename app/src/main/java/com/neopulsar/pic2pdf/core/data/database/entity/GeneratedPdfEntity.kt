package com.neopulsar.pic2pdf.core.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a single record of a generated PDF file in the database.
 *
 * @property id The unique primary key for the database entry.
 * @property fileName The user-facing name of the PDF file.
 * @property fileUri The string representation of the content URI for the file, allowing access.
 * @property creationTimestamp The time the PDF was created, in milliseconds since the epoch.
 * @property fileSizeInBytes The size of the PDF file in bytes.
 */
@Entity(tableName = "generated_pdfs")
data class GeneratedPdfEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fileName: String,
    val fileUri: String,
    val thumbnailPath: String?,
    val creationTimestamp: Long,
    val fileSizeInBytes: Long,
    val pageCount: Int = 0,
    val isFavorite: Boolean = false
)