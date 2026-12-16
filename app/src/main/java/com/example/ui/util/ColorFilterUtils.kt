package com.example.ui.util

import android.graphics.ColorMatrix as AndroidColorMatrix
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix

enum class PhotoFilterPreset(val id: String) {
    ORIGINAL("original"),
    VIVID("vivid"),
    MONO("mono"),
    WARM("warm"),
    COOL("cool"),
    SEPIA("sepia")
}

enum class CropAspect(val id: String, val ratio: Float?) {
    ORIGINAL("original", null),
    SQUARE_1_1("1_1", 1f),
    RATIO_4_3("4_3", 4f / 3f),
    RATIO_3_4("3_4", 3f / 4f),
    RATIO_16_9("16_9", 16f / 9f)
}

data class PhotoEditAdjustments(
    val brightness: Float = 0f,     // -0.5f .. 0.5f
    val contrast: Float = 1f,       // 0.5f .. 1.6f
    val saturation: Float = 1f,     // 0f .. 2f
    val warmth: Float = 0f,         // -0.4f .. 0.4f
    val vignette: Float = 0f,       // 0f .. 0.85f
    val rotationDegrees: Int = 0,   // 0, 90, 180, 270
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropAspect: CropAspect = CropAspect.ORIGINAL,
    val preset: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL
) {
    val hasChanges: Boolean
        get() = brightness != 0f || contrast != 1f || saturation != 1f ||
            warmth != 0f || vignette != 0f || rotationDegrees % 360 != 0 ||
            flipHorizontal || flipVertical || cropAspect != CropAspect.ORIGINAL ||
            preset != PhotoFilterPreset.ORIGINAL
}

fun presetDefaultAdjustments(preset: PhotoFilterPreset): PhotoEditAdjustments {
    return when (preset) {
        PhotoFilterPreset.ORIGINAL -> PhotoEditAdjustments(preset = preset)
        PhotoFilterPreset.VIVID -> PhotoEditAdjustments(
            brightness = 0.04f,
            contrast = 1.18f,
            saturation = 1.38f,
            warmth = 0.05f,
            preset = preset
        )
        PhotoFilterPreset.MONO -> PhotoEditAdjustments(
            brightness = 0.02f,
            contrast = 1.2f,
            saturation = 0f,
            warmth = 0f,
            preset = preset
        )
        PhotoFilterPreset.WARM -> PhotoEditAdjustments(
            brightness = 0.03f,
            contrast = 1.08f,
            saturation = 1.12f,
            warmth = 0.24f,
            preset = preset
        )
        PhotoFilterPreset.COOL -> PhotoEditAdjustments(
            brightness = 0f,
            contrast = 1.1f,
            saturation = 1.05f,
            warmth = -0.24f,
            preset = preset
        )
        PhotoFilterPreset.SEPIA -> PhotoEditAdjustments(
            brightness = 0.02f,
            contrast = 1.06f,
            saturation = 0.28f,
            warmth = 0.3f,
            preset = preset
        )
    }
}

fun buildAndroidColorMatrix(adjustments: PhotoEditAdjustments): AndroidColorMatrix {
    val result = AndroidColorMatrix()

    // 1. Saturation
    val satMatrix = AndroidColorMatrix()
    satMatrix.setSaturation(adjustments.saturation.coerceIn(0f, 2f))
    result.postConcat(satMatrix)

    // 2. Contrast + Brightness
    val c = adjustments.contrast.coerceIn(0.4f, 1.8f)
    val t = (1f - c) * 127.5f + (adjustments.brightness * 255f)
    val bcMatrix = AndroidColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, t,
            0f, c, 0f, 0f, t,
            0f, 0f, c, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )
    )
    result.postConcat(bcMatrix)

    // 3. Warmth (shifts red/green up and blue down, or vice versa)
    val w = adjustments.warmth.coerceIn(-0.5f, 0.5f)
    if (w != 0f) {
        val rScale = 1f + w * 0.35f
        val gScale = 1f + w * 0.08f
        val bScale = 1f - w * 0.35f
        val warmMatrix = AndroidColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, 0f,
                0f, gScale, 0f, 0f, 0f,
                0f, 0f, bScale, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(warmMatrix)
    }

    return result
}

fun buildComposeColorMatrix(adjustments: PhotoEditAdjustments): ComposeColorMatrix {
    return ComposeColorMatrix(buildAndroidColorMatrix(adjustments).array)
}
