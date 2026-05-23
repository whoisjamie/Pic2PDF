package com.neopulsar.pic2pdf.features.pdf_annotation

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import com.neopulsar.pic2pdf.core.image.ThumbnailGenerator
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PdfAnnotationViewModel(
    private val pdfId: Long,
    private val pdfRepository: PdfRepository,
    private val thumbnailGenerator: ThumbnailGenerator,
    private val application: Application
) : ViewModel() {

    private val _state = MutableStateFlow(PdfAnnotationState())
    val state: StateFlow<PdfAnnotationState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            pdfRepository.getPdfStream(pdfId).first()?.let { entity ->
                _state.update {
                    it.copy(annotationPdf = AnnotationPdf(entity.id, entity.fileName, entity.fileUri))
                }
                renderFirstPage(entity.fileUri.toUri())
            }
        }
    }

    private suspend fun renderFirstPage(uri: Uri) = withContext(Dispatchers.IO) {
        runCatching {
            val fd = application.contentResolver.openFileDescriptor(uri, "r") ?: return@withContext
            val renderer = PdfRenderer(fd)
            val page = renderer.openPage(0)
            val bmp = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            renderer.close()
            fd.close()
            _state.update { it.copy(renderedPage = bmp) }
        }.onFailure {
            it.printStackTrace()
            _state.update { s -> s.copy(isRenderError = true) }
        }
    }

    fun startStroke(offset: Offset) {
        val current = _state.value
        _state.update { it.copy(currentStroke = DrawStroke(listOf(offset), current.selectedColor, current.strokeWidth)) }
    }

    fun continueStroke(offset: Offset) {
        val current = _state.value.currentStroke ?: return
        _state.update { it.copy(currentStroke = current.copy(points = current.points + offset)) }
    }

    fun endStroke() {
        val stroke = _state.value.currentStroke ?: return
        if (stroke.points.size > 1) {
            _state.update { it.copy(strokes = it.strokes + stroke, currentStroke = null) }
        } else {
            _state.update { it.copy(currentStroke = null) }
        }
    }

    fun undo() {
        _state.update { if (it.strokes.isNotEmpty()) it.copy(strokes = it.strokes.dropLast(1)) else it }
    }

    fun setColor(color: Color) {
        _state.update { it.copy(selectedColor = color) }
    }

    fun setStrokeWidth(width: Float) {
        _state.update { it.copy(strokeWidth = width) }
    }

    fun saveAnnotations(canvasWidth: Float, canvasHeight: Float) {
        if (canvasWidth <= 0f || canvasHeight <= 0f) return
        val pdfItem = _state.value.annotationPdf ?: return
        val strokes = _state.value.strokes
        if (strokes.isEmpty()) {
            _state.update { it.copy(isSaved = true) }
            return
        }
        _state.update { it.copy(isSaving = true) }

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val inputBytes = application.contentResolver.openInputStream(pdfItem.fileUri.toUri())
                        ?.use { it.readBytes() } ?: error("Cannot read source PDF")

                val pdDoc = PDDocument.load(ByteArrayInputStream(inputBytes))
                val totalPageCount = pdDoc.numberOfPages
                val page = pdDoc.getPage(0)
                val pdfW = page.mediaBox.width
                val pdfH = page.mediaBox.height

                val contentStream = PDPageContentStream(
                        pdDoc, page, PDPageContentStream.AppendMode.APPEND, true, true
                )
                try {
                    contentStream.setLineCapStyle(1)
                    contentStream.setLineJoinStyle(1)

                    strokes.forEach { stroke ->
                        if (stroke.points.size < 2) return@forEach
                        contentStream.setStrokingColor(stroke.color.red, stroke.color.green, stroke.color.blue)
                        val scaledWidth = (stroke.strokeWidth * pdfW / canvasWidth).coerceAtLeast(0.5f)
                        contentStream.setLineWidth(scaledWidth)

                        val first = stroke.points.first()
                        contentStream.moveTo(
                                first.x * pdfW / canvasWidth,
                                pdfH - first.y * pdfH / canvasHeight
                        )
                        stroke.points.drop(1).forEach { pt ->
                            contentStream.lineTo(
                                    pt.x * pdfW / canvasWidth,
                                    pdfH - pt.y * pdfH / canvasHeight
                            )
                        }
                        contentStream.stroke()
                    }
                } finally {
                    contentStream.close()
                }

                val outputBytes = ByteArrayOutputStream()
                pdDoc.save(outputBytes)
                pdDoc.close()

                val newName = pdfItem.name.removeSuffix(".pdf") + "_annotated"
                val newUri = saveAnnotatedPdf(outputBytes.toByteArray(), newName)

                val thumbnailPath = runCatching { thumbnailGenerator.createThumbnail(application, newUri) }.getOrNull()
                val fileSize = runCatching {
                    application.contentResolver.openFileDescriptor(newUri, "r")?.use { it.statSize } ?: 0L
                }.getOrDefault(0L)

                val entity = GeneratedPdfEntity(
                        fileName = "$newName.pdf",
                        fileUri = newUri.toString(),
                        thumbnailPath = thumbnailPath,
                        creationTimestamp = System.currentTimeMillis(),
                        fileSizeInBytes = fileSize,
                        pageCount = totalPageCount
                )
                pdfRepository.insertPdf(entity)
            }
                    .onSuccess { _state.update { it.copy(isSaving = false, isSaved = true) } }
                    .onFailure { e ->
                        e.printStackTrace()
                        _state.update { it.copy(isSaving = false, errorMessage = e.message) }
                    }
        }
    }

    private fun saveAnnotatedPdf(bytes: ByteArray, name: String): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveBytesQ(bytes, name)
        } else {
            saveBytesLegacy(bytes, name)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveBytesQ(bytes: ByteArray, name: String): Uri {
        val resolver = application.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.pdf")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Cannot create MediaStore entry for annotated PDF")
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
        return uri
    }

    private fun saveBytesLegacy(bytes: ByteArray, name: String): Uri {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "$name.pdf")
        FileOutputStream(file).use { it.write(bytes) }
        return Uri.fromFile(file)
    }
}
