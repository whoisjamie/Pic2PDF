package com.neopulsar.pic2pdf.core.image

import android.content.Context
import android.net.Uri

interface ThumbnailGenerator {
    /**
     * Renders the first page of a PDF into a bitmap and saves it as a thumbnail.
     * @param pdfUri The content URI of the PDF file.
     * @return The absolute path to the saved thumbnail image file, or null on failure.
     */
    suspend fun createThumbnail(context: Context, pdfUri: Uri): String?
}