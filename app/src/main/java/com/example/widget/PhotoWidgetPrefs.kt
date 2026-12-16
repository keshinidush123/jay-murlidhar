package com.example.widget

import android.content.Context

enum class PhotoWidgetSourceMode {
    SINGLE_PHOTO,
    ALL_PHOTOS,
    FAVORITES
}

enum class PhotoWidgetFrameStyle {
    ROUNDED,
    CIRCLE,
    POLAROID
}

data class PhotoWidgetConfig(
    val sourceMode: PhotoWidgetSourceMode = PhotoWidgetSourceMode.ALL_PHOTOS,
    val photoId: Long = 0L,
    val frameStyle: PhotoWidgetFrameStyle = PhotoWidgetFrameStyle.ROUNDED,
    val showCaption: Boolean = true,
    val cycleIndex: Int = 0
)

class PhotoWidgetPrefs(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("gallery_photo_widget_prefs", Context.MODE_PRIVATE)

    fun saveDefaultConfig(config: PhotoWidgetConfig) {
        prefs.edit()
            .putString("default_source", config.sourceMode.name)
            .putLong("default_photo_id", config.photoId)
            .putString("default_frame", config.frameStyle.name)
            .putBoolean("default_caption", config.showCaption)
            .putInt("default_cycle", config.cycleIndex)
            .apply()
    }

    fun getDefaultConfig(): PhotoWidgetConfig {
        val source = runCatching {
            PhotoWidgetSourceMode.valueOf(
                prefs.getString("default_source", PhotoWidgetSourceMode.ALL_PHOTOS.name)
                    ?: PhotoWidgetSourceMode.ALL_PHOTOS.name
            )
        }.getOrDefault(PhotoWidgetSourceMode.ALL_PHOTOS)

        val frame = runCatching {
            PhotoWidgetFrameStyle.valueOf(
                prefs.getString("default_frame", PhotoWidgetFrameStyle.ROUNDED.name)
                    ?: PhotoWidgetFrameStyle.ROUNDED.name
            )
        }.getOrDefault(PhotoWidgetFrameStyle.ROUNDED)

        return PhotoWidgetConfig(
            sourceMode = source,
            photoId = prefs.getLong("default_photo_id", 0L),
            frameStyle = frame,
            showCaption = prefs.getBoolean("default_caption", true),
            cycleIndex = prefs.getInt("default_cycle", 0)
        )
    }

    fun hasWidgetConfig(appWidgetId: Int): Boolean {
        return prefs.contains("w_${appWidgetId}_source")
    }

    fun saveWidgetConfig(appWidgetId: Int, config: PhotoWidgetConfig) {
        prefs.edit()
            .putString("w_${appWidgetId}_source", config.sourceMode.name)
            .putLong("w_${appWidgetId}_photo_id", config.photoId)
            .putString("w_${appWidgetId}_frame", config.frameStyle.name)
            .putBoolean("w_${appWidgetId}_caption", config.showCaption)
            .putInt("w_${appWidgetId}_cycle", config.cycleIndex)
            .apply()
    }

    fun getWidgetConfig(appWidgetId: Int): PhotoWidgetConfig {
        if (!hasWidgetConfig(appWidgetId)) {
            val def = getDefaultConfig()
            saveWidgetConfig(appWidgetId, def)
            return def
        }
        val source = runCatching {
            PhotoWidgetSourceMode.valueOf(
                prefs.getString("w_${appWidgetId}_source", PhotoWidgetSourceMode.ALL_PHOTOS.name)
                    ?: PhotoWidgetSourceMode.ALL_PHOTOS.name
            )
        }.getOrDefault(PhotoWidgetSourceMode.ALL_PHOTOS)

        val frame = runCatching {
            PhotoWidgetFrameStyle.valueOf(
                prefs.getString("w_${appWidgetId}_frame", PhotoWidgetFrameStyle.ROUNDED.name)
                    ?: PhotoWidgetFrameStyle.ROUNDED.name
            )
        }.getOrDefault(PhotoWidgetFrameStyle.ROUNDED)

        return PhotoWidgetConfig(
            sourceMode = source,
            photoId = prefs.getLong("w_${appWidgetId}_photo_id", 0L),
            frameStyle = frame,
            showCaption = prefs.getBoolean("w_${appWidgetId}_caption", true),
            cycleIndex = prefs.getInt("w_${appWidgetId}_cycle", 0)
        )
    }

    fun incrementCycleIndex(appWidgetId: Int) {
        val current = getWidgetConfig(appWidgetId)
        saveWidgetConfig(appWidgetId, current.copy(cycleIndex = current.cycleIndex + 1))
    }

    fun deleteWidgetConfig(appWidgetId: Int) {
        prefs.edit()
            .remove("w_${appWidgetId}_source")
            .remove("w_${appWidgetId}_photo_id")
            .remove("w_${appWidgetId}_frame")
            .remove("w_${appWidgetId}_caption")
            .remove("w_${appWidgetId}_cycle")
            .apply()
    }
}
