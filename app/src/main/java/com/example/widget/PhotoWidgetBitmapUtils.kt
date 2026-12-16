package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import kotlin.math.max
import kotlin.math.min

object PhotoWidgetBitmapUtils {

    private fun calculateWidgetMemoryCapBytes(context: Context): Long {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = context.getSystemService(WindowManager::class.java)
                ?.currentWindowMetrics
                ?.bounds
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                return 6L * bounds.width().toLong() * bounds.height().toLong()
            }
        }
        val dm = context.resources.displayMetrics
        return 6L * dm.widthPixels.toLong() * dm.heightPixels.toLong()
    }

    fun buildFramedWidgetBitmap(
        context: Context,
        uriString: String,
        frameStyle: PhotoWidgetFrameStyle,
        maxWidthDp: Int = 260,
        maxHeightDp: Int = 260
    ): Bitmap? {
        val decoded = decodeDownsampledBitmap(
            context = context,
            uriString = uriString,
            maxWidthDp = maxWidthDp,
            maxHeightDp = maxHeightDp
        ) ?: return null

        val targetSide = min(
            max(decoded.width, decoded.height).coerceIn(220, 520),
            520
        )

        val result = try {
            when (frameStyle) {
                PhotoWidgetFrameStyle.ROUNDED -> renderRoundedCard(decoded, targetSide)
                PhotoWidgetFrameStyle.CIRCLE -> renderCircleFrame(decoded, targetSide)
                PhotoWidgetFrameStyle.POLAROID -> renderPolaroidFrame(decoded, targetSide)
            }
        } finally {
            if (!decoded.isRecycled) decoded.recycle()
        }
        return result
    }

    private fun decodeDownsampledBitmap(
        context: Context,
        uriString: String,
        maxWidthDp: Int,
        maxHeightDp: Int
    ): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            val targetW = max(1, (maxWidthDp * density).toInt())
            val targetH = max(1, (maxHeightDp * density).toInt())

            var sampleSize = 1
            while (
                (bounds.outWidth / (sampleSize * 2) >= targetW &&
                    bounds.outHeight / (sampleSize * 2) >= targetH) ||
                (bounds.outWidth / sampleSize > targetW * 2) ||
                (bounds.outHeight / sampleSize > targetH * 2)
            ) {
                sampleSize *= 2
            }

            val perImageCapBytes = calculateWidgetMemoryCapBytes(context)
            val bytesPerPixel = 4L
            while (
                max(1, bounds.outWidth / sampleSize).toLong() *
                max(1, bounds.outHeight / sampleSize).toLong() *
                bytesPerPixel > perImageCapBytes
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun renderRoundedCard(source: Bitmap, side: Int): Bitmap {
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val rect = RectF(0f, 0f, side.toFloat(), side.toFloat())
        val radius = side * 0.12f

        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        drawCenterCrop(canvas, source, rect, paint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(2f, side * 0.012f)
            color = Color.argb(90, 255, 255, 255)
        }
        val halfStroke = borderPaint.strokeWidth / 2f
        canvas.drawRoundRect(
            RectF(halfStroke, halfStroke, side - halfStroke, side - halfStroke),
            radius,
            radius,
            borderPaint
        )
        return out
    }

    private fun renderCircleFrame(source: Bitmap, side: Int): Bitmap {
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val cx = side / 2f
        val cy = side / 2f
        val radius = side / 2f - side * 0.02f

        canvas.drawCircle(cx, cy, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        drawCenterCrop(canvas, source, RectF(0f, 0f, side.toFloat(), side.toFloat()), paint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(3f, side * 0.024f)
            color = Color.argb(225, 255, 245, 224)
        }
        canvas.drawCircle(cx, cy, radius - ringPaint.strokeWidth / 2f, ringPaint)
        return out
    }

    private fun renderPolaroidFrame(source: Bitmap, side: Int): Bitmap {
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 247, 242)
        }
        val outerRect = RectF(0f, 0f, side.toFloat(), side.toFloat())
        canvas.drawRoundRect(outerRect, side * 0.08f, side * 0.08f, bgPaint)

        val pad = side * 0.06f
        val bottomPad = side * 0.16f
        val innerRect = RectF(pad, pad, side - pad, side - bottomPad)

        val saveLayer = canvas.saveLayer(innerRect, null)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawRoundRect(innerRect, side * 0.04f, side * 0.04f, maskPaint)
        maskPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        drawCenterCrop(canvas, source, innerRect, maskPaint)
        canvas.restoreToCount(saveLayer)

        return out
    }

    private fun drawCenterCrop(canvas: Canvas, source: Bitmap, dest: RectF, paint: Paint) {
        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()
        val dstW = dest.width()
        val dstH = dest.height()
        if (srcW <= 0f || srcH <= 0f || dstW <= 0f || dstH <= 0f) return

        val srcAspect = srcW / srcH
        val dstAspect = dstW / dstH
        val srcRect = if (srcAspect > dstAspect) {
            val cropW = srcH * dstAspect
            val left = ((srcW - cropW) / 2f).toInt()
            Rect(left, 0, (left + cropW).toInt().coerceAtMost(source.width), source.height)
        } else {
            val cropH = srcW / dstAspect
            val top = ((srcH - cropH) / 2f).toInt()
            Rect(0, top, source.width, (top + cropH).toInt().coerceAtMost(source.height))
        }
        canvas.drawBitmap(source, srcRect, dest, paint)
    }
}
