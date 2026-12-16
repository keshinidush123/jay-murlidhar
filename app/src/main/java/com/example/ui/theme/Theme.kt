package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalCustomBgImageActive = compositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
    primary = AmberCoralDark,
    onPrimary = Color(0xFF471604),
    primaryContainer = AmberContainerDark,
    onPrimaryContainer = AmberOnContainerDark,
    secondary = StoneSecondaryDark,
    onSecondary = Color(0xFF342A22),
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = WarmIvory,
    tertiary = Color(0xFFE9C46A),
    background = ObsidianBg,
    onBackground = WarmIvory,
    surface = ObsidianSurface,
    onSurface = WarmIvory,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = MutedAsh,
    outline = OutlineDark,
    error = HeartRose,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainerLight,
    onPrimaryContainer = TerracottaOnContainerLight,
    secondary = StoneSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = GalleryCardLight,
    onSecondaryContainer = InkCharcoal,
    tertiary = Color(0xFF2A6F68),
    background = GalleryCream,
    onBackground = InkCharcoal,
    surface = GalleryCream,
    onSurface = InkCharcoal,
    surfaceVariant = GallerySurfaceLight,
    onSurfaceVariant = InkMutedLight,
    outline = OutlineLight,
    error = HeartRose,
    onError = Color.White
)

val GalleryShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LuminaGalleryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    customBgColorArgb: Long? = null,
    hasCustomBgImage: Boolean = false,
    content: @Composable () -> Unit
) {
    val customBgColor = customBgColorArgb?.let { Color(it.toInt()) }
    val effectiveDark = customBgColor?.let { it.luminance() < 0.45f } ?: darkTheme
    val baseScheme = if (effectiveDark) DarkColorScheme else LightColorScheme

    val colorScheme = if (customBgColor != null) {
        val surfaceShift = if (effectiveDark) {
            blendColors(customBgColor, Color.White, 0.06f)
        } else {
            blendColors(customBgColor, Color.Black, 0.03f)
        }
        val cardShift = if (effectiveDark) {
            blendColors(customBgColor, Color.White, 0.12f)
        } else {
            blendColors(customBgColor, Color.Black, 0.07f)
        }
        baseScheme.copy(
            background = customBgColor,
            surface = surfaceShift,
            surfaceVariant = cardShift,
            secondaryContainer = cardShift
        )
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !effectiveDark
            }
        }
    }

    CompositionLocalProvider(LocalCustomBgImageActive provides hasCustomBgImage) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = GalleryShapes,
            content = content
        )
    }
}

private fun blendColors(base: Color, overlay: Color, ratio: Float): Color {
    val r = ratio.coerceIn(0f, 1f)
    return Color(
        red = base.red * (1f - r) + overlay.red * r,
        green = base.green * (1f - r) + overlay.green * r,
        blue = base.blue * (1f - r) + overlay.blue * r,
        alpha = 1f
    )
}
