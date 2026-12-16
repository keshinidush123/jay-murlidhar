package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.PhotoEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PhotoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (id in appWidgetIds) {
                    updateSingleWidget(context.applicationContext, appWidgetManager, id)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_PHOTO_NEXT) {
            val widgetId = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        PhotoWidgetPrefs(context).incrementCycleIndex(widgetId)
                        updateSingleWidget(
                            context.applicationContext,
                            AppWidgetManager.getInstance(context),
                            widgetId
                        )
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val prefs = PhotoWidgetPrefs(context)
        appWidgetIds.forEach { prefs.deleteWidgetConfig(it) }
    }

    companion object {
        const val ACTION_PHOTO_NEXT = "com.example.widget.ACTION_PHOTO_NEXT"
        const val EXTRA_OPEN_PHOTO_WIDGET = "extra_open_photo_widget"

        fun updateAllWidgets(context: Context, applyConfigToAll: PhotoWidgetConfig? = null) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val component = ComponentName(appCtx, PhotoWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (applyConfigToAll != null) {
                val prefs = PhotoWidgetPrefs(appCtx)
                prefs.saveDefaultConfig(applyConfigToAll)
                ids.forEach { id -> prefs.saveWidgetConfig(id, applyConfigToAll) }
            }
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                for (id in ids) {
                    updateSingleWidget(appCtx, manager, id)
                }
            }
        }

        private suspend fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = PhotoWidgetPrefs(context)
            val config = prefs.getWidgetConfig(appWidgetId)
            val dao = AppDatabase.getInstance(context).galleryDao()

            val activePhotos = dao.getActivePhotosOnce()
            val favoritePhotos = dao.getFavoritePhotosOnce()

            val pool: List<PhotoEntity> = when (config.sourceMode) {
                PhotoWidgetSourceMode.SINGLE_PHOTO -> {
                    val found = if (config.photoId > 0L) dao.getPhotoById(config.photoId) else null
                    if (found != null && !found.isTrashed && !found.isLocked) {
                        listOf(found)
                    } else {
                        activePhotos
                    }
                }
                PhotoWidgetSourceMode.FAVORITES -> favoritePhotos.ifEmpty { activePhotos }
                PhotoWidgetSourceMode.ALL_PHOTOS -> activePhotos
            }

            val views = RemoteViews(context.packageName, R.layout.widget_photo_frame)
            val photo = if (pool.isNotEmpty()) {
                val safeIdx = ((config.cycleIndex % pool.size) + pool.size) % pool.size
                pool[safeIdx]
            } else {
                null
            }

            if (photo != null) {
                val bitmap = PhotoWidgetBitmapUtils.buildFramedWidgetBitmap(
                    context = context,
                    uriString = photo.uriString,
                    frameStyle = config.frameStyle
                )
                if (bitmap != null) {
                    views.setImageViewBitmap(R.id.photo_widget_image, bitmap)
                } else {
                    views.setImageViewResource(R.id.photo_widget_image, R.mipmap.ic_launcher)
                }

                val showNext = config.sourceMode != PhotoWidgetSourceMode.SINGLE_PHOTO && pool.size > 1
                if (config.showCaption || showNext) {
                    views.setViewVisibility(R.id.photo_widget_caption_bar, View.VISIBLE)
                    views.setTextViewText(
                        R.id.photo_widget_caption_text,
                        if (config.showCaption) photo.title else ""
                    )
                    views.setViewVisibility(
                        R.id.photo_widget_next_btn,
                        if (showNext) View.VISIBLE else View.GONE
                    )
                } else {
                    views.setViewVisibility(R.id.photo_widget_caption_bar, View.GONE)
                }
            } else {
                views.setImageViewResource(R.id.photo_widget_image, R.mipmap.ic_launcher)
                views.setViewVisibility(R.id.photo_widget_caption_bar, View.VISIBLE)
                views.setTextViewText(
                    R.id.photo_widget_caption_text,
                    context.getString(R.string.photo_widget_empty)
                )
                views.setViewVisibility(R.id.photo_widget_next_btn, View.GONE)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_PHOTO_WIDGET, true)
            }
            val openPending = PendingIntent.getActivity(
                context,
                400 + appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.photo_widget_root, openPending)

            val nextIntent = Intent(context, PhotoWidgetProvider::class.java).apply {
                action = ACTION_PHOTO_NEXT
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                500 + appWidgetId,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.photo_widget_next_btn, nextPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
