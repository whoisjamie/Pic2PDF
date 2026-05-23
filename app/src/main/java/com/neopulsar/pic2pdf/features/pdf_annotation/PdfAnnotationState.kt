package com.neopulsar.pic2pdf.features.pdf_annotation

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

data class DrawStroke(
    val points: List<Offset>,
    val color: Color,
    val strokeWidth: Float
)

data class AnnotationPdf(
    val id: Long,
    val name: String,
    val fileUri: String
)

data class PdfAnnotationState(
    val annotationPdf: AnnotationPdf? = null,
    val renderedPage: Bitmap? = null,
    val isRenderError: Boolean = false,
    val strokes: List<DrawStroke> = emptyList(),
    val currentStroke: DrawStroke? = null,
    val selectedColor: Color = Color.Red,
    val strokeWidth: Float = 8f,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null
)
