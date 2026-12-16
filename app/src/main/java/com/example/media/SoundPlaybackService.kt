package com.example.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

class SoundPlaybackService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val controller = SoundPlaybackController.getInstance(applicationContext)
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> {
                controller.togglePlayPause()
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                controller.playPrevious()
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                controller.playNext()
                return START_NOT_STICKY
            }
            ACTION_STOP_SERVICE -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val state = controller.state.value
        val track = state.currentTrack
        if (track == null || !state.isPlaying) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        val notification = buildNotification(
            title = track.title,
            artist = track.artist.ifBlank { getString(R.string.app_name) },
            isPlaying = state.isPlaying
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.sound_notification_channel),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.sound_widget_description)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(
        title: String,
        artist: String,
        isPlaying: Boolean
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, ROUTE_ARG_MUSIC_PLAYER)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = serviceActionPendingIntent(ACTION_PREV, 101)
        val playPausePending = serviceActionPendingIntent(ACTION_PLAY_PAUSE, 102)
        val nextPending = serviceActionPendingIntent(ACTION_NEXT, 103)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_widget_music_note)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(contentPendingIntent)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(R.drawable.ic_widget_prev, getString(R.string.music_prev_track), prevPending)
            .addAction(
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                getString(if (isPlaying) R.string.story_pause else R.string.story_play),
                playPausePending
            )
            .addAction(R.drawable.ic_widget_next, getString(R.string.music_next_track), nextPending)
            .build()
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, SoundPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ID = "gallery_sound_playback_channel"
        const val NOTIFICATION_ID = 4201
        const val ACTION_SYNC_PLAYING = "com.example.media.ACTION_SYNC_PLAYING"
        const val ACTION_STOP_SERVICE = "com.example.media.ACTION_STOP_SERVICE"
        const val ACTION_PLAY_PAUSE = "com.example.media.ACTION_PLAY_PAUSE"
        const val ACTION_PREV = "com.example.media.ACTION_PREV"
        const val ACTION_NEXT = "com.example.media.ACTION_NEXT"
        const val EXTRA_OPEN_ROUTE = "extra_open_route"
        const val ROUTE_ARG_MUSIC_PLAYER = "music_player"
    }
}
