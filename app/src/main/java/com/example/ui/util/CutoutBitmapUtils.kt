package com.example.ui.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

enum class CutoutShapeMode {
    LASSO,
    RECTANGLE,
    CIRCLE
}

data class CutoutSticker(
    val id: String = UUID.randomUUID().toString(),
    val bitmap: Bitmap
)

data class PlacedCutoutLayer(
    val id: String = UUID.randomUUID().toString(),
    val sticker: CutoutSticker,
    val centerXFraction: Float = 0.5f,
    val centerYFraction: Float = 0.5f,
    val widthFraction: Float = 0.35f,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f
)

object CutoutBitmapUtils {

    /**
     * Extracts the selected region (normalized 0f..1f coordinates) from [source]
     * as a tightly bounded transparent-background [Bitmap].
     */
    fun extractCutout(
        source: Bitmap,
        normalizedPoints: List<Offset>,
        mode: CutoutShapeMode
    ): Pair<Bitmap, RectF>? {
        if (normalizedPoints.size < 2 || source.width <= 0 || source.height <= 0) return null

        val w = source.width.toFloat()
        val h = source.height.toFloat()

        val pxPoints = normalizedPoints.map { pt ->
            Offset(
                x = (pt.x.coerceIn(0f, 1f)) * w,
                y = (pt.y.coerceIn(0f, 1f)) * h
            )
        }

        val bounds = RectF()
        val maskPath = Path()

        when (mode) {
            CutoutShapeMode.LASSO -> {
                if (pxPoints.size < 3) return null
                maskPath.moveTo(pxPoints.first().x, pxPoints.first().y)
                for (i in 1 until pxPoints.size) {
                    maskPath.lineTo(pxPoints[i].x, pxPoints[i].y)
                }
                maskPath.close()
                maskPath.computeBounds(bounds, true)
            }
            CutoutShapeMode.RECTANGLE -> {
                val start = pxPoints.first()
                val end = pxPoints.last()
                val left = min(start.x, end.x)
                val top = min(start.y, end.y)
                val right = max(start.x, end.x)
                val bottom = max(start.y, end.y)
                bounds.set(left, top, right, bottom)
                maskPath.addRect(bounds, Path.Direction.CW)
            }
            CutoutShapeMode.CIRCLE -> {
                val start = pxPoints.first()
                val end = pxPoints.last()
                val left = min(start.x, end.x)
                val top = min(start.y, end.y)
                val right = max(start.x, end.x)
                val bottom = max(start.y, end.y)
                bounds.set(left, top, right, bottom)
                maskPath.addOval(bounds, Path.Direction.CW)
            }
        }

        val cropLeft = bounds.left.toInt().coerceIn(0, source.width - 1)
        val cropTop = bounds.top.toInt().coerceIn(0, source.height - 1)
        val cropWidth = bounds.width().toInt().coerceIn(1, source.width - cropLeft)
        val cropHeight = bounds.height().toInt().coerceIn(1, source.height - cropTop)

        if (cropWidth < 16 || cropHeight < 16) return null

        val output = Bitmap.createBitmap(cropWidth, cropHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val localPath = Path(maskPath).apply {
            offset(-cropLeft.toFloat(), -cropTop.toFloat())
        }

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawPath(localPath, maskPaint)

        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(source, -cropLeft.toFloat(), -cropTop.toFloat(), imagePaint)

        val normalizedBounds = RectF(
            cropLeft / w,
            cropTop / h,
            (cropLeft + cropWidth) / w,
            (cropTop + cropHeight) / h
        )
        return output to normalizedBounds
    }

    /**
     * Composites [layers] on top of [background] at their normalized positions, scales, and rotations.
     */
    fun compositeCutouts(
        background: Bitmap,
        layers: List<PlacedCutoutLayer>
    ): Bitmap {
        val result = background.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val bgW = result.width.toFloat()
        val bgH = result.height.toFloat()

        layers.forEach { layer ->
            val stickerBmp = layer.sticker.bitmap
            val targetBaseWidth = layer.widthFraction * bgW
            val aspect = stickerBmp.height.toFloat() / stickerBmp.width.toFloat().coerceAtLeast(1f)
            val targetBaseHeight = targetBaseWidth * aspect

            val finalScaleX = (targetBaseWidth / stickerBmp.width.toFloat()) * layer.scale
            val finalScaleY = (targetBaseHeight / stickerBmp.height.toFloat()) * layer.scale

            val cx = layer.centerXFraction * bgW
            val cy = layer.centerYFraction * bgH

            val matrix = Matrix().apply {
                postTranslate(-stickerBmp.width / 2f, -stickerBmp.height / 2f)
                postScale(finalScaleX, finalScaleY)
                postRotate(layer.rotationDegrees)
                postTranslate(cx, cy)
            }
            canvas.drawBitmap(stickerBmp, matrix, paint)
        }
        return result
    }
}
