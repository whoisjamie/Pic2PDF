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
        if (openIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(chooser)
        } else {
            context.startActivity(chooser)
        }
    }

    fun sharePdf(context: Context, uriString: String) {
        val shareIntent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uriString.toUri())
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
        context.startActivity(Intent.createChooser(shareIntent, null))
    }
}
