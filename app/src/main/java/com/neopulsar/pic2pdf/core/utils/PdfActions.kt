package com.neopulsar.pic2pdf.core.utils

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.neopulsar.pic2pdf.R

object PdfActions {
    fun openPdf(context: Context, uriString: String) {
        val openIntent =
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uriString.toUri(), "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
        val chooser =
                Intent.createChooser(openIntent, context.getString(R.string.open_pdf_chooser_title))
        // Verify that the intent will resolve to at least one activity
        if (openIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(chooser)
        } else {
            context.startActivity(chooser) // Try anyway, or handle error
        }
    }
}
