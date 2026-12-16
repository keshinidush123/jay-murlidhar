package com.example.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class CollageLayoutMode {
    GRID,
    SPOTLIGHT,
    CIRCLE_RING,
    SCRAPBOOK,
    STRIPS,
    HEART_CLUSTER
}

enum class CollageShapeStyle {
    ROUNDED,
    CIRCLE,
    HEART,
    STAR,
    HEXAGON,
    DIAMOND,
    ARCH,
    MIXED
}

enum class CollageAspectRatio(val ratio: Float) {
    SQUARE_1_1(1f),
    PORTRAIT_4_5(0.8f),
    CLASSIC_3_4(0.75f),
    LANDSCAPE_4_3(4f / 3f)
}

enum class CollageFramePalette(
    val startColorArgb: Long,
    val endColorArgb: Long,
    val borderColorArgb: Long
) {
    CREAM(0xFFFAF6F0, 0xFFF2E8DC, 0xFFFFFFFF),
    PURE_WHITE(0xFFFFFFFF, 0xFFF4F5F8, 0xFFFFFFFF),
    MIDNIGHT(0xFF15142E, 0xFF282356, 0xFFE8E4FF),
    ROSE_GOLD(0xFFFDE8E9, 0xFFF8CFD5, 0xFFFFFFFF),
    MINT_BREEZE(0xFFE3F5EC, 0xFFCDE9DA, 0xFFFFFFFF),
    SUNSET_PEACH(0xFFFFE7D4, 0xFFFFCFB3, 0xFFFFFFFF),
    ROYAL_INDIGO(0xFF1F2D6B, 0xFF3E4FA1, 0xFFFFFFFF),
    CHARCOAL(0xFF1E2024, 0xFF2F333A, 0xFFECEFF4)
}

data class CollageSlotSpec(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val rotationDeg: Float = 0f,
    val forcedShape: CollageShapeStyle? = null
)

data class CollageRenderConfig(
    val photoUris: List<String>,
    val layoutMode: CollageLayoutMode,
    val shapeStyle: CollageShapeStyle,
    val aspectRatio: CollageAspectRatio,
    val palette: CollageFramePalette,
    val spacingFraction: Float,
    val showBorders: Boolean
)

object CollageBitmapUtils {

    fun computeSlots(
        count: Int,
        layoutMode: CollageLayoutMode
    ): List<CollageSlotSpec> {
        val n = count.coerceIn(1, 9)
        return when (layoutMode) {
            CollageLayoutMode.GRID -> computeGridSlots(n)
            CollageLayoutMode.SPOTLIGHT -> computeSpotlightSlots(n)
            CollageLayoutMode.CIRCLE_RING -> computeCircleRingSlots(n)
            CollageLayoutMode.SCRAPBOOK -> computeScrapbookSlots(n)
            CollageLayoutMode.STRIPS -> computeStripsSlots(n)
            CollageLayoutMode.HEART_CLUSTER -> computeHeartClusterSlots(n)
        }
    }

    fun resolveEffectiveShape(
        index: Int,
        globalStyle: CollageShapeStyle,
        slotSpec: CollageSlotSpec
    ): CollageShapeStyle {
        if (slotSpec.forcedShape != null && globalStyle == CollageShapeStyle.ROUNDED) {
            return slotSpec.forcedShape
        }
        return when (globalStyle) {
            CollageShapeStyle.MIXED -> {
                val cycle = listOf(
                    CollageShapeStyle.HEART,
                    CollageShapeStyle.CIRCLE,
                    CollageShapeStyle.STAR,
                    CollageShapeStyle.HEXAGON,
                    CollageShapeStyle.DIAMOND,
                    CollageShapeStyle.ARCH,
                    CollageShapeStyle.ROUNDED
                )
                cycle[index % cycle.size]
            }
            else -> globalStyle
        }
    }

    fun buildShapePath(
        rect: RectF,
        shape: CollageShapeStyle,
        cornerRadiusPx: Float
    ): Path {
        val path = Path()
        val w = rect.width()
        val h = rect.height()
        val cx = rect.centerX()
        val cy = rect.centerY()
        val size = min(w, h)
        val r = size / 2f

        when (shape) {
            CollageShapeStyle.ROUNDED -> {
                path.addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
            }
            CollageShapeStyle.CIRCLE -> {
                path.addCircle(cx, cy, r, Path.Direction.CW)
            }
            CollageShapeStyle.ARCH -> {
                val topRadius = (w / 2f).coerceAtLeast(4f)
                val bottomRadius = (cornerRadiusPx * 0.65f).coerceAtMost(w * 0.2f)
                path.addRoundRect(
                    rect,
                    floatArrayOf(
                        topRadius, topRadius,
                        topRadius, topRadius,
                        bottomRadius, bottomRadius,
                        bottomRadius, bottomRadius
                    ),
                    Path.Direction.CW
                )
            }
            CollageShapeStyle.DIAMOND -> {
                val rx = w / 2f
                val ry = h / 2f
                path.moveTo(cx, cy - ry)
                path.lineTo(cx + rx, cy)
                path.lineTo(cx, cy + ry)
                path.lineTo(cx - rx, cy)
                path.close()
            }
            CollageShapeStyle.HEXAGON -> {
                for (i in 0 until 6) {
                    val angle = (PI / 3.0) * i - PI / 2.0
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
            CollageShapeStyle.STAR -> {
                val outerR = r
                val innerR = r * 0.46f
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) outerR else innerR
                    val angle = (PI / 5.0) * i - PI / 2.0
                    val x = cx + (rad * cos(angle)).toFloat()
                    val y = cy + (rad * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
            CollageShapeStyle.HEART, CollageShapeStyle.MIXED -> {
                val left = cx - r
                val top = cy - r
                val s = r * 2f
                path.moveTo(left + s * 0.5f, top + s * 0.90f)
                path.cubicTo(
                    left + s * 0.08f, top + s * 0.64f,
                    left + s * 0.02f, top + s * 0.34f,
                    left + s * 0.24f, top + s * 0.17f
                )
                path.cubicTo(
                    left + s * 0.38f, top + s * 0.06f,
                    left + s * 0.49f, top + s * 0.18f,
                    left + s * 0.50f, top + s * 0.28f
                )
                path.cubicTo(
                    left + s * 0.51f, top + s * 0.18f,
                    left + s * 0.62f, top + s * 0.06f,
                    left + s * 0.76f, top + s * 0.17f
                )
                path.cubicTo(
                    left + s * 0.98f, top + s * 0.34f,
                    left + s * 0.92f, top + s * 0.64f,
                    left + s * 0.50f, top + s * 0.90f
                )
                path.close()
            }
        }
        return path
    }

    fun renderCollageBitmap(
        context: Context,
        config: CollageRenderConfig,
        outputBaseSize: Int = 1600
    ): Bitmap? {
        if (config.photoUris.isEmpty()) return null

        val ratio = config.aspectRatio.ratio
        val outWidth: Int
        val outHeight: Int
        if (ratio >= 1f) {
            outWidth = outputBaseSize
            outHeight = (outputBaseSize / ratio).toInt().coerceAtLeast(400)
        } else {
            outHeight = outputBaseSize
            outWidth = (outputBaseSize * ratio).toInt().coerceAtLeast(400)
        }

        val result = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                outWidth.toFloat(),
                outHeight.toFloat(),
                config.palette.startColorArgb.toInt(),
                config.palette.endColorArgb.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, outWidth.toFloat(), outHeight.toFloat(), bgPaint)

        val slots = computeSlots(config.photoUris.size, config.layoutMode)
        val outerPadding = outWidth * (0.025f + config.spacingFraction * 0.045f)
        val contentWidth = (outWidth - outerPadding * 2f).coerceAtLeast(100f)
        val contentHeight = (outHeight - outerPadding * 2f).coerceAtLeast(100f)
        val cellGap = outWidth * (0.008f + config.spacingFraction * 0.032f)

        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x26000000
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.palette.borderColorArgb.toInt()
            style = Paint.Style.STROKE
            strokeWidth = (outWidth * 0.008f).coerceIn(6f, 16f)
            strokeJoin = Paint.Join.ROUND
        }

        slots.forEachIndexed { index, slot ->
            val uriString = config.photoUris.getOrNull(index) ?: return@forEachIndexed
            val rawLeft = outerPadding + slot.left * contentWidth
            val rawTop = outerPadding + slot.top * contentHeight
            val rawRight = outerPadding + slot.right * contentWidth
            val rawBottom = outerPadding + slot.bottom * contentHeight

            val inset = cellGap * 0.5f
            val rect = RectF(
                (rawLeft + inset).coerceAtMost(rawRight - 20f),
                (rawTop + inset).coerceAtMost(rawBottom - 20f),
                (rawRight - inset).coerceAtLeast(rawLeft + 20f),
                (rawBottom - inset).coerceAtLeast(rawTop + 20f)
            )

            val effectiveShape = resolveEffectiveShape(index, config.shapeStyle, slot)
            val cornerRadius = min(rect.width(), rect.height()) * 0.10f
            val shapePath = buildShapePath(rect, effectiveShape, cornerRadius)

            val maxDecodeDim = maxOf(rect.width(), rect.height()).toInt().coerceIn(320, 1280)
            val srcBitmap = decodeSampledBitmap(context, uriString, maxDecodeDim) ?: return@forEachIndexed

            try {
                canvas.save()
                if (slot.rotationDeg != 0f) {
                    canvas.rotate(slot.rotationDeg, rect.centerX(), rect.centerY())
                }

                // Subtle soft drop shadow behind shaped cell
                canvas.save()
                canvas.translate(0f, outWidth * 0.004f)
                canvas.drawPath(shapePath, shadowPaint)
                canvas.restore()

                canvas.save()
                canvas.clipPath(shapePath)

                val drawMatrix = buildCenterCropMatrix(
                    srcWidth = srcBitmap.width.toFloat(),
                    srcHeight = srcBitmap.height.toFloat(),
                    dstRect = rect
                )
                canvas.drawBitmap(srcBitmap, drawMatrix, bitmapPaint)
                canvas.restore()

                if (config.showBorders) {
                    canvas.drawPath(shapePath, borderPaint)
                }

                canvas.restore()
            } finally {
                srcBitmap.recycle()
            }
        }

        return result
    }

    private fun buildCenterCropMatrix(
        srcWidth: Float,
        srcHeight: Float,
        dstRect: RectF
    ): Matrix {
        val scale = maxOf(
            dstRect.width() / srcWidth.coerceAtLeast(1f),
            dstRect.height() / srcHeight.coerceAtLeast(1f)
        )
        val dx = dstRect.centerX() - (srcWidth * scale) / 2f
        val dy = dstRect.centerY() - (srcHeight * scale) / 2f
        return Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
    }

    private fun decodeSampledBitmap(context: Context, uriString: String, maxDim: Int): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun computeGridSlots(n: Int): List<CollageSlotSpec> = when (n) {
        1 -> listOf(CollageSlotSpec(0.05f, 0.05f, 0.95f, 0.95f))
        2 -> listOf(
            CollageSlotSpec(0f, 0f, 0.5f, 1f),
            CollageSlotSpec(0.5f, 0f, 1f, 1f)
        )
        3 -> listOf(
            CollageSlotSpec(0f, 0f, 0.55f, 1f),
            CollageSlotSpec(0.55f, 0f, 1f, 0.5f),
            CollageSlotSpec(0.55f, 0.5f, 1f, 1f)
        )
        4 -> listOf(
            CollageSlotSpec(0f, 0f, 0.5f, 0.5f),
            CollageSlotSpec(0.5f, 0f, 1f, 0.5f),
            CollageSlotSpec(0f, 0.5f, 0.5f, 1f),
            CollageSlotSpec(0.5f, 0.5f, 1f, 1f)
        )
        5 -> listOf(
            CollageSlotSpec(0f, 0f, 0.5f, 0.52f),
            CollageSlotSpec(0.5f, 0f, 1f, 0.52f),
            CollageSlotSpec(0f, 0.52f, 1f / 3f, 1f),
            CollageSlotSpec(1f / 3f, 0.52f, 2f / 3f, 1f),
            CollageSlotSpec(2f / 3f, 0.52f, 1f, 1f)
        )
        6 -> listOf(
            CollageSlotSpec(0f, 0f, 0.5f, 1f / 3f),
            CollageSlotSpec(0.5f, 0f, 1f, 1f / 3f),
            CollageSlotSpec(0f, 1f / 3f, 0.5f, 2f / 3f),
            CollageSlotSpec(0.5f, 1f / 3f, 1f, 2f / 3f),
            CollageSlotSpec(0f, 2f / 3f, 0.5f, 1f),
            CollageSlotSpec(0.5f, 2f / 3f, 1f, 1f)
        )
        7 -> listOf(
            CollageSlotSpec(0f, 0f, 0.5f, 0.34f),
            CollageSlotSpec(0.5f, 0f, 1f, 0.34f),
            CollageSlotSpec(0f, 0.34f, 1f / 3f, 0.67f),
            CollageSlotSpec(1f / 3f, 0.34f, 2f / 3f, 0.67f),
            CollageSlotSpec(2f / 3f, 0.34f, 1f, 0.67f),
            CollageSlotSpec(0f, 0.67f, 0.5f, 1f),
            CollageSlotSpec(0.5f, 0.67f, 1f, 1f)
        )
        8 -> listOf(
            CollageSlotSpec(0f, 0f, 0.5f, 0.32f),
            CollageSlotSpec(0.5f, 0f, 1f, 0.32f),
            CollageSlotSpec(0f, 0.32f, 1f / 3f, 0.66f),
            CollageSlotSpec(1f / 3f, 0.32f, 2f / 3f, 0.66f),
            CollageSlotSpec(2f / 3f, 0.32f, 1f, 0.66f),
            CollageSlotSpec(0f, 0.66f, 1f / 3f, 1f),
            CollageSlotSpec(1f / 3f, 0.66f, 2f / 3f, 1f),
            CollageSlotSpec(2f / 3f, 0.66f, 1f, 1f)
        )
        else -> {
            val cols = 3
            val rows = 3
            (0 until 9).map { idx ->
                val r = idx / cols
                val c = idx % cols
                CollageSlotSpec(
                    left = c / 3f,
                    top = r / 3f,
                    right = (c + 1) / 3f,
                    bottom = (r + 1) / 3f
                )
            }
        }
    }

    private fun computeSpotlightSlots(n: Int): List<CollageSlotSpec> {
        if (n <= 1) return computeGridSlots(n)
        if (n == 2) {
            return listOf(
                CollageSlotSpec(0f, 0f, 1f, 0.62f),
                CollageSlotSpec(0.18f, 0.52f, 0.82f, 1f, forcedShape = CollageShapeStyle.CIRCLE)
            )
        }
        val others = n - 1
        val heroHeight = if (others <= 4) 0.62f else 0.54f
        val list = mutableListOf(CollageSlotSpec(0f, 0f, 1f, heroHeight))
        if (others <= 4) {
            for (i in 0 until others) {
                list.add(
                    CollageSlotSpec(
                        left = i.toFloat() / others,
                        top = heroHeight,
                        right = (i + 1).toFloat() / others,
                        bottom = 1f
                    )
                )
            }
        } else {
            val topRow = (others + 1) / 2
            val bottomRow = others - topRow
            val midY = heroHeight + (1f - heroHeight) * 0.5f
            for (i in 0 until topRow) {
                list.add(
                    CollageSlotSpec(
                        left = i.toFloat() / topRow,
                        top = heroHeight,
                        right = (i + 1).toFloat() / topRow,
                        bottom = midY
                    )
                )
            }
            for (i in 0 until bottomRow) {
                list.add(
                    CollageSlotSpec(
                        left = i.toFloat() / bottomRow,
                        top = midY,
                        right = (i + 1).toFloat() / bottomRow,
                        bottom = 1f
                    )
                )
            }
        }
        return list
    }

    private fun computeCircleRingSlots(n: Int): List<CollageSlotSpec> {
        if (n == 1) return computeGridSlots(1)
        val center = CollageSlotSpec(
            left = 0.25f,
            top = 0.25f,
            right = 0.75f,
            bottom = 0.75f,
            forcedShape = CollageShapeStyle.CIRCLE
        )
        val ringCount = n - 1
        val radius = 0.34f
        val satSize = when {
            ringCount <= 3 -> 0.30f
            ringCount <= 5 -> 0.26f
            else -> 0.22f
        }
        val half = satSize / 2f
        val ring = (0 until ringCount).map { i ->
            val angle = (2.0 * PI / ringCount) * i - PI / 2.0
            val cx = 0.5f + (radius * cos(angle)).toFloat()
            val cy = 0.5f + (radius * sin(angle)).toFloat()
            CollageSlotSpec(
                left = (cx - half).coerceIn(0f, 1f - satSize),
                top = (cy - half).coerceIn(0f, 1f - satSize),
                right = (cx + half).coerceIn(satSize, 1f),
                bottom = (cy + half).coerceIn(satSize, 1f),
                forcedShape = CollageShapeStyle.CIRCLE
            )
        }
        return listOf(center) + ring
    }

    private fun computeScrapbookSlots(n: Int): List<CollageSlotSpec> {
        val presets = listOf(
            CollageSlotSpec(0.04f, 0.05f, 0.54f, 0.52f, rotationDeg = -6f),
            CollageSlotSpec(0.46f, 0.04f, 0.96f, 0.50f, rotationDeg = 5f),
            CollageSlotSpec(0.05f, 0.48f, 0.53f, 0.95f, rotationDeg = 4f),
            CollageSlotSpec(0.45f, 0.46f, 0.96f, 0.95f, rotationDeg = -5f),
            CollageSlotSpec(0.24f, 0.26f, 0.76f, 0.74f, rotationDeg = 2f),
            CollageSlotSpec(0.02f, 0.26f, 0.44f, 0.68f, rotationDeg = -8f),
            CollageSlotSpec(0.56f, 0.26f, 0.98f, 0.68f, rotationDeg = 7f),
            CollageSlotSpec(0.26f, 0.02f, 0.72f, 0.42f, rotationDeg = -3f),
            CollageSlotSpec(0.28f, 0.58f, 0.74f, 0.98f, rotationDeg = 4f)
        )
        return presets.take(n)
    }

    private fun computeStripsSlots(n: Int): List<CollageSlotSpec> {
        if (n <= 4) {
            return (0 until n).map { i ->
                CollageSlotSpec(
                    left = i.toFloat() / n,
                    top = 0f,
                    right = (i + 1).toFloat() / n,
                    bottom = 1f
                )
            }
        }
        val topCount = n / 2
        val bottomCount = n - topCount
        val list = mutableListOf<CollageSlotSpec>()
        for (i in 0 until topCount) {
            list.add(
                CollageSlotSpec(
                    left = i.toFloat() / topCount,
                    top = 0f,
                    right = (i + 1).toFloat() / topCount,
                    bottom = 0.5f
                )
            )
        }
        for (i in 0 until bottomCount) {
            list.add(
                CollageSlotSpec(
                    left = i.toFloat() / bottomCount,
                    top = 0.5f,
                    right = (i + 1).toFloat() / bottomCount,
                    bottom = 1f
                )
            )
        }
        return list
    }

    private fun computeHeartClusterSlots(n: Int): List<CollageSlotSpec> {
        if (n == 1) {
            return listOf(
                CollageSlotSpec(0.06f, 0.06f, 0.94f, 0.94f, forcedShape = CollageShapeStyle.HEART)
            )
        }
        val center = CollageSlotSpec(
            left = 0.22f,
            top = 0.20f,
            right = 0.78f,
            bottom = 0.76f,
            forcedShape = CollageShapeStyle.HEART
        )
        val corners = listOf(
            CollageSlotSpec(0.02f, 0.02f, 0.34f, 0.34f, rotationDeg = -5f, forcedShape = CollageShapeStyle.HEART),
            CollageSlotSpec(0.66f, 0.02f, 0.98f, 0.34f, rotationDeg = 5f, forcedShape = CollageShapeStyle.HEART),
            CollageSlotSpec(0.02f, 0.64f, 0.34f, 0.96f, rotationDeg = 4f, forcedShape = CollageShapeStyle.HEART),
            CollageSlotSpec(0.66f, 0.64f, 0.98f, 0.96f, rotationDeg = -4f, forcedShape = CollageShapeStyle.HEART),
            CollageSlotSpec(0.35f, 0.01f, 0.65f, 0.28f, forcedShape = CollageShapeStyle.CIRCLE),
            CollageSlotSpec(0.35f, 0.71f, 0.65f, 0.99f, forcedShape = CollageShapeStyle.HEART),
            CollageSlotSpec(0.01f, 0.35f, 0.28f, 0.63f, forcedShape = CollageShapeStyle.DIAMOND),
            CollageSlotSpec(0.72f, 0.35f, 0.99f, 0.63f, forcedShape = CollageShapeStyle.STAR)
        )
        return listOf(center) + corners.take((n - 1).coerceAtLeast(0))
    }
}
