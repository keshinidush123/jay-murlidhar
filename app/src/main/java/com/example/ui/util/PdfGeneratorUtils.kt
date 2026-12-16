package com.example.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class PdfPageSize(val widthPt: Int, val heightPt: Int) {
    A4(595, 842),
    LETTER(612, 792),
    FIT_IMAGE(0, 0)
}

enum class PdfOrientation {
    AUTO, PORTRAIT, LANDSCAPE
}

enum class PdfMargin(val marginPt: Float) {
    NONE(0f),
    SMALL(24f),
    MEDIUM(48f)
}

data class PdfGenerationResult(
    val file: File,
    val pageCount: Int,
    val sizeBytes: Long
)

object PdfGeneratorUtils {

    private const val MAX_DECODE_DIM = 1650

    suspend fun generatePdfFromPhotos(
        context: Context,
        photoUriStrings: List<String>,
        fileName: String,
        pageSize: PdfPageSize,
        orientation: PdfOrientation,
        margin: PdfMargin
    ): PdfGenerationResult? = withContext(Dispatchers.IO) {
        if (photoUriStrings.isEmpty()) return@withContext null

        val outDir = File(context.filesDir, "generated_pdfs").apply { mkdirs() }
        val safeName = fileName.trim()
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
            .ifBlank { "Gallery_Photos" }
            .removeSuffix(".pdf")
            .take(40)
        val outFile = File(outDir, "${safeName}_${System.currentTimeMillis()}.pdf")

        val pdfDocument = PdfDocument()
        var pagesWritten = 0
        val bgPaint = Paint().apply { color = Color.WHITE }
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        try {
            photoUriStrings.forEachIndexed { index, uriStr ->
                val bitmap = decodeScaledBitmap(context, uriStr) ?: return@forEachIndexed
                try {
                    val bmpW = bitmap.width.coerceAtLeast(1)
                    val bmpH = bitmap.height.coerceAtLeast(1)

                    val (pageW, pageH) = when (pageSize) {
                        PdfPageSize.FIT_IMAGE -> {
                            val maxFitW = 842f
                            val scale = if (bmpW > maxFitW) maxFitW / bmpW else 1f
                            val w = (bmpW * scale).toInt().coerceIn(200, 1200)
                            val h = (bmpH * scale).toInt().coerceIn(200, 1600)
                            w to h
                        }
                        else -> {
                            val isPhotoLandscape = bmpW > bmpH
                            val useLandscape = when (orientation) {
                                PdfOrientation.AUTO -> isPhotoLandscape
                                PdfOrientation.LANDSCAPE -> true
                                PdfOrientation.PORTRAIT -> false
                            }
                            if (useLandscape) {
                                pageSize.heightPt to pageSize.widthPt
                            } else {
                                pageSize.widthPt to pageSize.heightPt
                            }
                        }
                    }

                    val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val canvas = page.canvas
                    canvas.drawRect(0f, 0f, pageW.toFloat(), pageH.toFloat(), bgPaint)

                    val pad = if (pageSize == PdfPageSize.FIT_IMAGE) 0f else margin.marginPt
                    val availW = (pageW - pad * 2f).coerceAtLeast(10f)
                    val availH = (pageH - pad * 2f).coerceAtLeast(10f)

                    val scale = minOf(availW / bmpW.toFloat(), availH / bmpH.toFloat())
                    val drawW = bmpW * scale
                    val drawH = bmpH * scale
                    val left = (pageW - drawW) / 2f
                    val top = (pageH - drawH) / 2f

                    val srcRect = Rect(0, 0, bmpW, bmpH)
                    val dstRect = RectF(left, top, left + drawW, top + drawH)
                    canvas.drawBitmap(bitmap, srcRect, dstRect, bitmapPaint)

                    pdfDocument.finishPage(page)
                    pagesWritten++
                } finally {
                    bitmap.recycle()
                }
            }

            if (pagesWritten == 0) {
                pdfDocument.close()
                outFile.delete()
                return@withContext null
            }

            FileOutputStream(outFile).use { fos ->
                pdfDocument.writeTo(fos)
            }
            pdfDocument.close()

            if (outFile.exists() && outFile.length() > 0L) {
                PdfGenerationResult(
                    file = outFile,
                    pageCount = pagesWritten,
                    sizeBytes = outFile.length()
                )
            } else {
                outFile.delete()
                null
            }
        } catch (_: Exception) {
            try {
                pdfDocument.close()
            } catch (_: Exception) {
            }
            outFile.delete()
            null
        }
    }

    suspend fun renderPdfPreviewPages(file: File, maxPages: Int = 8): List<Bitmap> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()
        val bitmaps = mutableListOf<Bitmap>()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val count = renderer.pageCount.coerceAtMost(maxPages)
            for (i in 0 until count) {
                val page = renderer.openPage(i)
                try {
                    val targetW = 720
                    val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                    val targetH = (targetW * ratio).toInt().coerceIn(200, 1280)
                    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmaps.add(bmp)
                } finally {
                    page.close()
                }
            }
        } catch (_: Exception) {
        } finally {
            try {
                renderer?.close()
            } catch (_: Exception) {
            }
            try {
                pfd?.close()
            } catch (_: Exception) {
            }
        }
        bitmaps
    }

    suspend fun copyFileToUri(context: Context, sourceFile: File, destUri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!sourceFile.exists()) return@withContext false
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun decodeScaledBitmap(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > MAX_DECODE_DIM ||
                boundsOpts.outHeight / sampleSize > MAX_DECODE_DIM
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }
}
