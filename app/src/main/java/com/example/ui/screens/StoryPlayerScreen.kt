package com.example.ui.screens

import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PhotoEntity
import com.example.data.local.StoryEntity

@Composable
fun StoryPlayerScreen(
    story: StoryEntity?,
    allPhotos: List<PhotoEntity>,
    onDeleteStory: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val slides = remember(story, allPhotos) {
        if (story == null) emptyList()
        else {
            val map = allPhotos.associateBy { it.id }
            story.photoIds.mapNotNull { map[it] }
        }
    }

    var currentIndex by remember(story?.id) { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val slideProgress = remember { Animatable(0f) }

    val mediaPlayerHolder = remember { mutableStateOf<MediaPlayer?>(null) }
    val isPlayerPrepared = remember { mutableStateOf(false) }

    val releaseAudio: () -> Unit = remember {
        {
            isPlayerPrepared.value = false
            try {
                mediaPlayerHolder.value?.stop()
            } catch (_: Exception) {
            }
            try {
                mediaPlayerHolder.value?.release()
            } catch (_: Exception) {
            }
            mediaPlayerHolder.value = null
        }
    }

    DisposableEffect(story?.id, story?.songUriString) {
        val songUri = story?.songUriString.orEmpty()
        if (songUri.isNotBlank() && slides.isNotEmpty()) {
            try {
                val player = MediaPlayer().apply {
                    setDataSource(context, Uri.parse(songUri))
                    isLooping = true
                    setOnPreparedListener { mp ->
                        isPlayerPrepared.value = true
                        val vol = if (isMuted) 0f else 1f
                        mp.setVolume(vol, vol)
                        if (!isPaused) {
                            mp.start()
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        releaseAudio()
                        true
                    }
                    prepareAsync()
                }
                mediaPlayerHolder.value = player
            } catch (_: Exception) {
                releaseAudio()
            }
        }
        onDispose {
            releaseAudio()
        }
    }

    LaunchedEffect(isPaused, isMuted, isPlayerPrepared.value) {
        val player = mediaPlayerHolder.value ?: return@LaunchedEffect
        if (!isPlayerPrepared.value) return@LaunchedEffect
        try {
            val vol = if (isMuted) 0f else 1f
            player.setVolume(vol, vol)
            if (isPaused && player.isPlaying) {
                player.pause()
            } else if (!isPaused && !player.isPlaying) {
                player.start()
            }
        } catch (_: Exception) {
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isPaused = true
                    try {
                        if (mediaPlayerHolder.value?.isPlaying == true) {
                            mediaPlayerHolder.value?.pause()
                        }
                    } catch (_: Exception) {
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler {
        releaseAudio()
        onBack()
    }

    // Ensure currentIndex stays bounded if photos changed
    if (slides.isNotEmpty() && currentIndex >= slides.size) {
        currentIndex = 0
    }

    // Auto-advance timer driven by slideProgress Animatable
    LaunchedEffect(story?.id, currentIndex, isPaused, slides.size) {
        if (story == null || slides.isEmpty()) return@LaunchedEffect
        if (isPaused) return@LaunchedEffect

        val totalDurationMs = (story.secondsPerSlide.coerceIn(2, 10) * 1000L)
        val remainingFraction = (1f - slideProgress.value).coerceIn(0.01f, 1f)
        val durationMs = (totalDurationMs * remainingFraction).toInt().coerceAtLeast(100)

        slideProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
        )
        slideProgress.snapTo(0f)
        currentIndex = (currentIndex + 1) % slides.size
    }

    // Reset progress when user jumps slides manually
    val goToSlide: (Int) -> Unit = { targetIndex ->
        if (slides.isNotEmpty()) {
            val bounded = ((targetIndex % slides.size) + slides.size) % slides.size
            currentIndex = bounded
        }
    }

    LaunchedEffect(currentIndex) {
        slideProgress.snapTo(0f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (story == null || slides.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.story_empty_photos),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = {
                    releaseAudio()
                    onBack()
                }) {
                    Text(stringResource(R.string.action_back), color = Color.White)
                }
            }
            return@Box
        }

        val currentPhoto = slides[currentIndex]

        // Slide visual canvas with tap left/right navigation
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(slides.size) {
                    detectTapGestures { offset ->
                        if (offset.x < size.width * 0.30f) {
                            goToSlide(currentIndex - 1)
                        } else {
                            goToSlide(currentIndex + 1)
                        }
                    }
                }
        ) {
            AnimatedContent(
                targetState = currentPhoto,
                transitionSpec = {
                    when (story.transitionStyle) {
                        "SLIDE" -> {
                            (slideInHorizontally(tween(420)) { it / 2 } + fadeIn(tween(420))) togetherWith
                                (slideOutHorizontally(tween(420)) { -it / 2 } + fadeOut(tween(320)))
                        }
                        else -> {
                            fadeIn(tween(550)) togetherWith fadeOut(tween(550))
                        }
                    }
                },
                label = "story_slide_transition"
            ) { photo ->
                val zoomScale = if (story.transitionStyle == "KEN_BURNS") {
                    1.0f + (0.12f * slideProgress.value)
                } else {
                    1.0f
                }
                val panX = if (story.transitionStyle == "KEN_BURNS") {
                    val direction = if (currentIndex % 2 == 0) 1f else -1f
                    direction * 18f * slideProgress.value
                } else {
                    0f
                }

                AsyncImage(
                    model = photo.uriString,
                    contentDescription = photo.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panX
                        }
                )
            }
        }

        // Top scrim + segmented progress + header controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Segmented progress bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                slides.forEachIndexed { idx, _ ->
                    val segFraction = when {
                        idx < currentIndex -> 1f
                        idx == currentIndex -> slideProgress.value.coerceIn(0f, 1f)
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.30f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(segFraction)
                                .height(3.5.dp)
                                .background(Color.White)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = story.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${currentIndex + 1} / ${slides.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        if (story.songTitle.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = story.songTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (story.songUriString.isNotBlank()) {
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier.testTag("story_player_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(
                                if (isMuted) R.string.story_unmute else R.string.story_mute
                            ),
                            tint = Color.White
                        )
                    }
                }

                IconButton(
                    onClick = { isPaused = !isPaused },
                    modifier = Modifier.testTag("story_player_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = stringResource(
                            if (isPaused) R.string.story_play else R.string.story_pause
                        ),
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = {
                        isPaused = true
                        showDeleteDialog = true
                    },
                    modifier = Modifier.testTag("story_player_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = {
                        releaseAudio()
                        onBack()
                    },
                    modifier = Modifier.testTag("story_player_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_back),
                        tint = Color.White
                    )
                }
            }
        }

        // Bottom caption scrim
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                    )
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            Text(
                text = currentPhoto.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (currentPhoto.caption.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentPhoto.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (showDeleteDialog && story != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                isPaused = false
            },
            title = { Text(stringResource(R.string.story_delete_title)) },
            text = { Text(stringResource(R.string.story_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        releaseAudio()
                        onDeleteStory(story.id)
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.action_delete_forever))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    isPaused = false
                }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
