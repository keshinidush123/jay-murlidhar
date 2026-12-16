package com.example.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.local.MusicTrackEntity
import com.example.widget.SoundWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

enum class SoundRepeatMode {
    OFF, ALL, ONE
}

data class SoundPlayerState(
    val queue: List<MusicTrackEntity> = emptyList(),
    val currentIndex: Int = -1,
    val currentTrack: MusicTrackEntity? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: SoundRepeatMode = SoundRepeatMode.ALL,
    val isMuted: Boolean = false
)

class SoundPlaybackController private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(SoundPlayerState())
    val state: StateFlow<SoundPlayerState> = _state.asStateFlow()

    private val player: ExoPlayer = ExoPlayer.Builder(appContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val progressRunnable = object : Runnable {
        override fun run() {
            val currentPos = player.currentPosition.coerceAtLeast(0L)
            val totalDur = player.duration.takeIf { it > 0L }
                ?: _state.value.currentTrack?.durationMs
                ?: 0L
            _state.update {
                it.copy(
                    positionMs = currentPos,
                    durationMs = totalDur
                )
            }
            if (_state.value.isPlaying) {
                mainHandler.postDelayed(this, 300L)
            }
        }
    }

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    mainHandler.removeCallbacks(progressRunnable)
                    mainHandler.post(progressRunnable)
                } else {
                    mainHandler.removeCallbacks(progressRunnable)
                }
                syncExternalSurfaces()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val dur = player.duration.takeIf { it > 0L }
                        ?: _state.value.currentTrack?.durationMs
                        ?: 0L
                    _state.update { it.copy(durationMs = dur) }
                } else if (playbackState == Player.STATE_ENDED) {
                    handleTrackEnded()
                }
            }
        })
    }

    fun updateLibraryQueue(tracks: List<MusicTrackEntity>) {
        val current = _state.value.currentTrack
        val newIndex = if (current != null) {
            tracks.indexOfFirst { it.id == current.id }
        } else {
            -1
        }
        _state.update { old ->
            if (current != null && newIndex == -1 && tracks.none { it.id == current.id }) {
                old.copy(queue = tracks)
            } else {
                old.copy(
                    queue = tracks,
                    currentIndex = newIndex,
                    currentTrack = if (newIndex >= 0) tracks[newIndex] else old.currentTrack
                )
            }
        }
    }

    fun playTrack(track: MusicTrackEntity, queue: List<MusicTrackEntity> = _state.value.queue) {
        mainHandler.post {
            val activeQueue = if (queue.isNotEmpty()) queue else listOf(track)
            val idx = activeQueue.indexOfFirst { it.id == track.id }.let { if (it >= 0) it else 0 }
            val resolvedTrack = activeQueue[idx]

            _state.update {
                it.copy(
                    queue = activeQueue,
                    currentIndex = idx,
                    currentTrack = resolvedTrack,
                    positionMs = 0L,
                    durationMs = resolvedTrack.durationMs
                )
            }

            player.setMediaItem(MediaItem.fromUri(Uri.parse(resolvedTrack.uriString)))
            player.prepare()
            player.volume = if (_state.value.isMuted) 0f else 1f
            player.play()
            syncExternalSurfaces()
        }
    }

    fun togglePlayPause() {
        mainHandler.post {
            val st = _state.value
            if (st.currentTrack == null) {
                val first = st.queue.firstOrNull() ?: return@post
                playTrack(first, st.queue)
                return@post
            }
            if (player.isPlaying) {
                player.pause()
            } else {
                if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                    player.setMediaItem(MediaItem.fromUri(Uri.parse(st.currentTrack.uriString)))
                    player.prepare()
                }
                player.play()
            }
            syncExternalSurfaces()
        }
    }

    fun playNext() {
        mainHandler.post {
            val st = _state.value
            val queue = st.queue
            if (queue.isEmpty()) return@post
            val nextIdx = if (st.shuffleEnabled && queue.size > 1) {
                val candidates = queue.indices.filter { it != st.currentIndex }
                candidates[Random.nextInt(candidates.size)]
            } else {
                val raw = st.currentIndex + 1
                if (raw >= queue.size) 0 else raw
            }
            playTrack(queue[nextIdx], queue)
        }
    }

    fun playPrevious() {
        mainHandler.post {
            val st = _state.value
            val queue = st.queue
            if (queue.isEmpty()) return@post
            if (player.currentPosition > 3000L) {
                player.seekTo(0L)
                _state.update { it.copy(positionMs = 0L) }
                return@post
            }
            val prevIdx = if (st.currentIndex <= 0) queue.lastIndex else st.currentIndex - 1
            playTrack(queue[prevIdx], queue)
        }
    }

    fun seekTo(positionMs: Long) {
        mainHandler.post {
            val clamped = positionMs.coerceAtLeast(0L)
            player.seekTo(clamped)
            _state.update { it.copy(positionMs = clamped) }
        }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                SoundRepeatMode.OFF -> SoundRepeatMode.ALL
                SoundRepeatMode.ALL -> SoundRepeatMode.ONE
                SoundRepeatMode.ONE -> SoundRepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun toggleMute() {
        mainHandler.post {
            val nextMuted = !_state.value.isMuted
            player.volume = if (nextMuted) 0f else 1f
            _state.update { it.copy(isMuted = nextMuted) }
        }
    }

    fun pauseIfPlaying() {
        mainHandler.post {
            if (player.isPlaying) {
                player.pause()
                syncExternalSurfaces()
            }
        }
    }

    fun stopAndDismissWidget() {
        mainHandler.post {
            mainHandler.removeCallbacks(progressRunnable)
            player.stop()
            player.clearMediaItems()
            _state.update {
                it.copy(
                    currentIndex = -1,
                    currentTrack = null,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 0L
                )
            }
            syncExternalSurfaces()
        }
    }

    private fun handleTrackEnded() {
        val st = _state.value
        val queue = st.queue
        if (queue.isEmpty()) {
            _state.update { it.copy(isPlaying = false, positionMs = 0L) }
            syncExternalSurfaces()
            return
        }
        when (st.repeatMode) {
            SoundRepeatMode.ONE -> {
                player.seekTo(0L)
                player.play()
            }
            SoundRepeatMode.ALL -> {
                playNext()
            }
            SoundRepeatMode.OFF -> {
                if (st.currentIndex in 0 until queue.lastIndex) {
                    playNext()
                } else {
                    player.pause()
                    player.seekTo(0L)
                    _state.update { it.copy(isPlaying = false, positionMs = 0L) }
                    syncExternalSurfaces()
                }
            }
        }
    }

    private fun syncExternalSurfaces() {
        val st = _state.value
        SoundWidgetProvider.updateAllWidgets(appContext, st)
        val serviceIntent = Intent(appContext, SoundPlaybackService::class.java).apply {
            action = if (st.currentTrack != null && st.isPlaying) {
                SoundPlaybackService.ACTION_SYNC_PLAYING
            } else {
                SoundPlaybackService.ACTION_STOP_SERVICE
            }
        }
        try {
            if (st.currentTrack != null && st.isPlaying) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    ContextCompat.startForegroundService(appContext, serviceIntent)
                } else {
                    appContext.startService(serviceIntent)
                }
            } else {
                appContext.stopService(Intent(appContext, SoundPlaybackService::class.java))
            }
        } catch (_: Exception) {
            // Avoid background start crashes if OS restricts FGS
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: SoundPlaybackController? = null

        fun getInstance(context: Context): SoundPlaybackController {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SoundPlaybackController(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }
}
