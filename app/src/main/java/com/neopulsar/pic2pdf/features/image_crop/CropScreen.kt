@file:OptIn(ExperimentalMaterial3Api::class)

package com.neopulsar.pic2pdf.features.image_crop

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.net.toUri
import com.neopulsar.pic2pdf.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

/** Handle/corner hit sensitivity in display px. */
private const val HANDLE = 26f
/** Minimum crop side length in display px. */
private const val MIN_CROP = 64f

/**
 * First-party crop editor replacing the deprecated crophopper library.
 * Loads the image, lets the user drag/resize a crop rectangle, then returns the
 * cropped bitmap URI via [onCropped].
 */
@Composable
fun CropScreen(uri: Uri, onCropped: (Uri) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val bitmap by produceState<Bitmap?>(initialValue = null, uri) {
        value =
                withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
    }

    if (bitmap == null) {
        Scaffold(topBar = { CropTopBar(onCancel = onCancel) }) { padding ->
            Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        return
    }

    CropEditor(
            bitmap = bitmap!!,
            onCropped = { cropped ->
                if (cropped != null) {
                    val file = File(context.cacheDir, "cropped_${System.currentTimeMillis()}.jpg")
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            FileOutputStream(file).use {
                                cropped.compress(Bitmap.CompressFormat.JPEG, 95, it)
                            }
                        }
                        onCropped(file.toUri())
                    }
                } else {
                    onCancel()
                }
            },
            onCancel = onCancel
    )
}

@Composable
private fun CropTopBar(onCancel: () -> Unit) {
    TopAppBar(
            title = { Text(stringResource(R.string.action_crop)) },
            navigationIcon = {
                IconButton(onClick = onCancel) {
                    Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                    )
                }
            }
    )
}

@Composable
private fun CropBottomBar(onConfirm: () -> Unit) {
    Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
            horizontalArrangement = Arrangement.Center
    ) {
        Button(onClick = onConfirm) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.label_apply))
        }
    }
}

@Composable
private fun CropEditor(
        bitmap: Bitmap,
        onCropped: (Bitmap?) -> Unit,
        onCancel: () -> Unit
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    var areaSize by remember { mutableStateOf(Size.Zero) }
    var imageRect by remember { mutableStateOf(Rect.Zero) }
    var cropRect by remember { mutableStateOf(Rect.Zero) }

    LaunchedEffect(imageBitmap, areaSize) {
        if (areaSize == Size.Zero) return@LaunchedEffect
        val newImageRect = fitRect(bitmap.width.toFloat(), bitmap.height.toFloat(), areaSize)
        imageRect = newImageRect
        if (cropRect == Rect.Zero) cropRect = initialCrop(newImageRect)
    }

    fun doCrop() {
        if (cropRect == Rect.Zero || imageRect == Rect.Zero) return
        val x = ((cropRect.left - imageRect.left) / imageRect.width * bitmap.width).toInt()
                .coerceIn(0, bitmap.width - 1)
        val y = ((cropRect.top - imageRect.top) / imageRect.height * bitmap.height).toInt()
                .coerceIn(0, bitmap.height - 1)
        val w = (cropRect.width / imageRect.width * bitmap.width).toInt().coerceIn(1, bitmap.width - x)
        val h = (cropRect.height / imageRect.height * bitmap.height).toInt().coerceIn(1, bitmap.height - y)
        val cropped = Bitmap.createBitmap(bitmap, x, y, w, h)
        onCropped(cropped)
    }

    Scaffold(
            topBar = { CropTopBar(onCancel = onCancel) },
            bottomBar = { CropBottomBar(onConfirm = ::doCrop) }
    ) { padding ->
        Box(
                modifier =
                        Modifier.fillMaxSize()
                                .padding(padding)
                                .background(Color.Black)
                                .onSizeChanged { areaSize = Size(it.width.toFloat(), it.height.toFloat()) }
                                .pointerInput(imageRect) {
                                    var dragAccum = Offset.Zero
                                    var dragMode = DragMode.None
                                    var dragStartCrop = Rect.Zero
                                    detectDragGestures(
                                            onDragStart = { offset ->
                                                dragStartCrop = cropRect
                                                dragAccum = Offset.Zero
                                                dragMode = hitTest(dragStartCrop, offset)
                                        },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragAccum += dragAmount
                                                cropRect =
                                                        applyDrag(
                                                                imageRect,
                                                                cropRect,
                                                                dragMode,
                                                                dragStartCrop,
                                                                dragAccum
                                                        )
                                        },
                                            onDragEnd = { dragMode = DragMode.None },
                                            onDragCancel = { dragMode = DragMode.None }
                                    )
                                }
                ) {
                    Canvas(Modifier.matchParentSize()) {
                        imageRect = fitRect(bitmap.width.toFloat(), bitmap.height.toFloat(), size)
                        cropRect = clampCrop(cropRect, imageRect)
                        drawImage(
                                imageBitmap,
                                dstOffset = IntOffset(imageRect.left.roundToInt(), imageRect.top.roundToInt()),
                                dstSize = IntSize(imageRect.width.roundToInt(), imageRect.height.roundToInt())
                        )
                        drawDimOutside(imageRect)
                        drawCropOverlay(cropRect)
                    }
        }
    }
}

private enum class DragMode {
    None, Move,
    Left, Right, Top, Bottom,
    TopLeft, TopRight, BottomLeft, BottomRight
}

private fun fitRect(srcW: Float, srcH: Float, dst: Size): Rect {
    if (srcW <= 0f || srcH <= 0f || dst == Size.Zero) return Rect.Zero
    val scale = minOf(dst.width / srcW, dst.height / srcH)
    val w = srcW * scale
    val h = srcH * scale
    return Rect(
            left = (dst.width - w) / 2f,
            top = (dst.height - h) / 2f,
            right = (dst.width + w) / 2f,
            bottom = (dst.height + h) / 2f
    )
}

private fun initialCrop(image: Rect): Rect {
    val w = image.width * 0.9f
    val h = image.height * 0.9f
    return Rect(
            left = image.left + (image.width - w) / 2f,
            top = image.top + (image.height - h) / 2f,
            right = image.left + (image.width + w) / 2f,
            bottom = image.top + (image.height + h) / 2f
    )
}

private fun clampCrop(rect: Rect, image: Rect): Rect {
    if (rect == Rect.Zero) return initialCrop(image)
    val left = rect.left.coerceIn(image.left, image.right - MIN_CROP)
    val top = rect.top.coerceIn(image.top, image.bottom - MIN_CROP)
    val right = rect.right.coerceIn(left + MIN_CROP, image.right)
    val bottom = rect.bottom.coerceIn(top + MIN_CROP, image.bottom)
    return Rect(left, top, right, bottom)
}

private fun DrawScope.drawDimOutside(imageRect: Rect) {
    val outer = Rect(Offset.Zero, size)
    val path = Path().apply {
        addRect(Rect(outer.left, outer.top, outer.right, imageRect.top))
        addRect(Rect(outer.left, imageRect.bottom, outer.right, outer.bottom))
        addRect(Rect(outer.left, imageRect.top, imageRect.left, imageRect.bottom))
        addRect(Rect(imageRect.right, imageRect.top, outer.right, imageRect.bottom))
    }
    drawPath(path, Color.Black.copy(alpha = 0.55f))
}

private fun DrawScope.drawCropOverlay(rect: Rect) {
    drawRect(
            color = Color.White,
            topLeft = rect.topLeft,
            size = Size(rect.width, rect.height),
            style = Stroke(2.dp.toPx())
    )
    val thirdW = rect.width / 3f
    val thirdH = rect.height / 3f
    for (i in 1..2) {
        val x = rect.left + thirdW * i
        drawLine(Color.White.copy(alpha = 0.6f), Offset(x, rect.top), Offset(x, rect.bottom),
                strokeWidth = 1.dp.toPx())
        val y = rect.top + thirdH * i
        drawLine(Color.White.copy(alpha = 0.6f), Offset(rect.left, y), Offset(rect.right, y),
                strokeWidth = 1.dp.toPx())
    }
    val r = 9.dp.toPx()
    listOf(rect.topLeft, rect.topRight, rect.bottomLeft, rect.bottomRight).forEach { corner ->
        drawCircle(Color.White, r, corner)
    }
}

private fun hitTest(rect: Rect, p: Offset): DragMode {
    val near = { a: Offset, b: Offset -> (a - b).getDistance() <= HANDLE }
    return when {
        near(p, rect.topLeft) -> DragMode.TopLeft
        near(p, rect.topRight) -> DragMode.TopRight
        near(p, rect.bottomLeft) -> DragMode.BottomLeft
        near(p, rect.bottomRight) -> DragMode.BottomRight
        abs(p.y - rect.top) <= HANDLE -> DragMode.Top
        abs(rect.bottom - p.y) <= HANDLE -> DragMode.Bottom
        abs(p.x - rect.left) <= HANDLE -> DragMode.Left
        abs(rect.right - p.x) <= HANDLE -> DragMode.Right
        rect.contains(p) -> DragMode.Move
        else -> DragMode.None
    }
}

private fun applyDrag(
        image: Rect,
        rect: Rect,
        mode: DragMode,
        startCrop: Rect,
        amount: Offset
): Rect {
    when (mode) {
        DragMode.None -> return rect
        DragMode.Move -> {
            var left = startCrop.left + amount.x
            var top = startCrop.top + amount.y
            var right = startCrop.right + amount.x
            var bottom = startCrop.bottom + amount.y
            if (left < image.left) {
                right += image.left - left
                left = image.left
            }
            if (right > image.right) {
                left += image.right - right
                right = image.right
            }
            if (top < image.top) {
                bottom += image.top - top
                top = image.top
            }
            if (bottom > image.bottom) {
                top += image.bottom - bottom
                bottom = image.bottom
            }
            return Rect(left, top, right, bottom)
        }
        DragMode.Left -> {
            val left = (startCrop.left + amount.x).coerceIn(image.left, startCrop.right - MIN_CROP)
            return Rect(left, startCrop.top, startCrop.right, startCrop.bottom)
        }
        DragMode.Right -> {
            val right = (startCrop.right + amount.x).coerceIn(startCrop.left + MIN_CROP, image.right)
            return Rect(startCrop.left, startCrop.top, right, startCrop.bottom)
        }
        DragMode.Top -> {
            val top = (startCrop.top + amount.y).coerceIn(image.top, startCrop.bottom - MIN_CROP)
            return Rect(startCrop.left, top, startCrop.right, startCrop.bottom)
        }
        DragMode.Bottom -> {
            val bottom = (startCrop.bottom + amount.y).coerceIn(startCrop.top + MIN_CROP, image.bottom)
            return Rect(startCrop.left, startCrop.top, startCrop.right, bottom)
        }
        DragMode.TopLeft -> {
            val left = (startCrop.left + amount.x).coerceIn(image.left, startCrop.right - MIN_CROP)
            val top = (startCrop.top + amount.y).coerceIn(image.top, startCrop.bottom - MIN_CROP)
            return Rect(left, top, startCrop.right, startCrop.bottom)
        }
        DragMode.TopRight -> {
            val right = (startCrop.right + amount.x).coerceIn(startCrop.left + MIN_CROP, image.right)
            val top = (startCrop.top + amount.y).coerceIn(image.top, startCrop.bottom - MIN_CROP)
            return Rect(startCrop.left, top, right, startCrop.bottom)
        }
        DragMode.BottomLeft -> {
            val left = (startCrop.left + amount.x).coerceIn(image.left, startCrop.right - MIN_CROP)
            val bottom = (startCrop.bottom + amount.y).coerceIn(startCrop.top + MIN_CROP, image.bottom)
            return Rect(left, startCrop.top, startCrop.right, bottom)
        }
        DragMode.BottomRight -> {
            val right = (startCrop.right + amount.x).coerceIn(startCrop.left + MIN_CROP, image.right)
            val bottom = (startCrop.bottom + amount.y).coerceIn(startCrop.top + MIN_CROP, image.bottom)
            return Rect(startCrop.left, startCrop.top, right, bottom)
        }
    }
}
