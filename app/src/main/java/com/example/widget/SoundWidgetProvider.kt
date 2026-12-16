package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.media.SoundPlaybackController
import com.example.media.SoundPlaybackService
import com.example.media.SoundPlayerState
import java.io.File

class SoundWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val state = SoundPlaybackController.getInstance(context).state.value
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId, state)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val controller = SoundPlaybackController.getInstance(context)
        when (intent.action) {
            ACTION_PLAY_PAUSE -> controller.togglePlayPause()
            ACTION_NEXT -> controller.playNext()
            ACTION_PREV -> controller.playPrevious()
            ACTION_STOP -> controller.stopAndDismissWidget()
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.widget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.widget.ACTION_NEXT"
        const val ACTION_PREV = "com.example.widget.ACTION_PREV"
        const val ACTION_STOP = "com.example.widget.ACTION_STOP"

        fun updateAllWidgets(context: Context, state: SoundPlayerState) {
            val manager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, SoundWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(componentName)
            for (id in ids) {
                updateSingleWidget(context, manager, id, state)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            state: SoundPlayerState
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_sound_player)
            val track = state.currentTrack

            if (track != null) {
                views.setTextViewText(
                    R.id.widget_status_label,
                    context.getString(
                        if (state.isPlaying) R.string.sound_widget_playing_status
                        else R.string.sound_widget_paused_status
                    )
                )
                views.setTextViewText(R.id.widget_track_title, track.title)
                views.setTextViewText(
                    R.id.widget_track_subtitle,
                    track.artist.ifBlank { context.getString(R.string.app_name) }
                )

                val artworkBitmap = loadSmallArtwork(track.artworkUriString)
                if (artworkBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_artwork, artworkBitmap)
                } else {
                    views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_widget_music_note)
                }
            } else {
                views.setTextViewText(
                    R.id.widget_status_label,
                    context.getString(R.string.sound_widget_idle_status)
                )
                views.setTextViewText(
                    R.id.widget_track_title,
                    context.getString(R.string.sound_widget_idle_title)
                )
                views.setTextViewText(
                    R.id.widget_track_subtitle,
                    context.getString(R.string.app_name)
                )
                views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_widget_music_note)
            }

            views.setImageViewResource(
                R.id.widget_btn_play_pause,
                if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(
                    SoundPlaybackService.EXTRA_OPEN_ROUTE,
                    SoundPlaybackService.ROUTE_ARG_MUSIC_PLAYER
                )
            }
            val openPending = PendingIntent.getActivity(
                context,
                200,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)
            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                broadcastPendingIntent(context, ACTION_PREV, 201)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                broadcastPendingIntent(context, ACTION_PLAY_PAUSE, 202)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                broadcastPendingIntent(context, ACTION_NEXT, 203)
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun broadcastPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, SoundWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun loadSmallArtwork(uriString: String): android.graphics.Bitmap? {
            if (uriString.isBlank()) return null
            return try {
                val path = Uri.parse(uriString).path ?: return null
                val file = File(path)
                if (!file.exists()) return null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 144 || bounds.outHeight / sample > 144) {
                    sample *= 2
                }
                BitmapFactory.decodeFile(
                    file.absolutePath,
                    BitmapFactory.Options().apply { inSampleSize = sample }
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
