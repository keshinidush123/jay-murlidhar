package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppearanceSettings(
    val darkThemeOverride: Boolean? = null,
    val customBgColorArgb: Long? = null,
    val bgImageUri: String = "",
    val bgOverlayAlpha: Float = 0.55f
)

class AppearancePrefs(context: Context) {
    private val prefs = context.getSharedPreferences("ahir_appearance_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppearanceSettings> = _settings.asStateFlow()

    private fun load(): AppearanceSettings {
        val darkPref = if (prefs.contains(KEY_DARK_OVERRIDE)) {
            prefs.getBoolean(KEY_DARK_OVERRIDE, false)
        } else {
            null
        }
        val bgColor = if (prefs.contains(KEY_BG_COLOR)) {
            prefs.getLong(KEY_BG_COLOR, 0L)
        } else {
            null
        }
        val bgImage = prefs.getString(KEY_BG_IMAGE, "") ?: ""
        val alpha = prefs.getFloat(KEY_BG_ALPHA, 0.55f).coerceIn(0.10f, 0.88f)
        return AppearanceSettings(
            darkThemeOverride = darkPref,
            customBgColorArgb = bgColor,
            bgImageUri = bgImage,
            bgOverlayAlpha = alpha
        )
    }

    fun setDarkThemeOverride(dark: Boolean?) {
        prefs.edit().apply {
            if (dark == null) remove(KEY_DARK_OVERRIDE)
            else putBoolean(KEY_DARK_OVERRIDE, dark)
        }.apply()
        _settings.value = _settings.value.copy(darkThemeOverride = dark)
    }

    fun setCustomBgColor(argb: Long?) {
        prefs.edit().apply {
            if (argb == null) remove(KEY_BG_COLOR)
            else putLong(KEY_BG_COLOR, argb)
        }.apply()
        _settings.value = _settings.value.copy(customBgColorArgb = argb)
    }

    fun setBgImageUri(uriString: String) {
        prefs.edit().putString(KEY_BG_IMAGE, uriString).apply()
        _settings.value = _settings.value.copy(bgImageUri = uriString)
    }

    fun setBgOverlayAlpha(alpha: Float) {
        val clamped = alpha.coerceIn(0.10f, 0.88f)
        prefs.edit().putFloat(KEY_BG_ALPHA, clamped).apply()
        _settings.value = _settings.value.copy(bgOverlayAlpha = clamped)
    }

    fun resetAll() {
        prefs.edit().clear().apply()
        _settings.value = AppearanceSettings()
    }

    companion object {
        private const val KEY_DARK_OVERRIDE = "dark_override"
        private const val KEY_BG_COLOR = "bg_color_argb"
        private const val KEY_BG_IMAGE = "bg_image_uri"
        private const val KEY_BG_ALPHA = "bg_overlay_alpha"
    }
}
