package com.example.ui.screens

import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.util.StoryTrackOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryCreatorScreen(
    allPhotos: List<PhotoEntity>,
    initialSelectedIds: List<Long>,
    builtInTracks: List<StoryTrackOption>,
    isSaving: Boolean,
    onImportCustomSong: (Uri, (StoryTrackOption) -> Unit) -> Unit,
    onSaveStory: (
        title: String,
        photoIds: List<Long>,
        songTitle: String,
        songUriString: String,
        secondsPerSlide: Int,
        transitionStyle: String
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var storyTitle by remember { mutableStateOf("") }
    val selectedOrder = remember(initialSelectedIds) {
        mutableStateListOf<Long>().apply {
            val validIds = allPhotos.map { it.id }.toSet()
            initialSelectedIds.filter { it in validIds }.distinct().forEach { add(it) }
        }
    }
    var secondsPerSlide by remember { mutableIntStateOf(3) }
    var transitionStyle by remember { mutableStateOf("KEN_BURNS") }

    val importedTracks = remember { mutableStateListOf<StoryTrackOption>() }
    var selectedTrackId by remember(builtInTracks) {
        mutableStateOf(builtInTracks.firstOrNull()?.id ?: "none")
    }
    var previewingTrackId by remember { mutableStateOf<String?>(null) }

    val mediaPlayer = remember { mutableStateOf<MediaPlayer?>(null) }

    val stopPreview: () -> Unit = remember {
        {
            try {
                mediaPlayer.value?.stop()
            } catch (_: Exception) {
            }
            try {
                mediaPlayer.value?.release()
            } catch (_: Exception) {
            }
            mediaPlayer.value = null
            previewingTrackId = null
        }
    }

    val startPreview: (StoryTrackOption) -> Unit = remember(context) {
        { track ->
            stopPreview()
            try {
                val player = MediaPlayer().apply {
                    setDataSource(context, Uri.parse(track.uriString))
                    isLooping = true
                    setOnPreparedListener {
                        it.start()
                        previewingTrackId = track.id
                    }
                    setOnErrorListener { _, _, _ ->
                        stopPreview()
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer.value = player
            } catch (_: Exception) {
                stopPreview()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                stopPreview()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopPreview()
        }
    }

    BackHandler {
        stopPreview()
        onBack()
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportCustomSong(uri) { importedOption ->
                importedTracks.add(0, importedOption)
                selectedTrackId = importedOption.id
            }
        }
    }

    val allTracks = remember(importedTracks.toList(), builtInTracks) {
        importedTracks + builtInTracks
    }

    val selectedTrack = allTracks.find { it.id == selectedTrackId }
    val selectedSongTitle = when {
        selectedTrack == null -> ""
        selectedTrack.customTitle != null -> selectedTrack.customTitle
        selectedTrack.titleRes != null -> stringResource(selectedTrack.titleRes)
        else -> ""
    }
    val selectedSongUri = selectedTrack?.uriString ?: ""

    val photoRows = remember(allPhotos) {
        allPhotos.chunked(3)
    }
    val selectedPhotoEntities = remember(selectedOrder.toList(), allPhotos) {
        val map = allPhotos.associateBy { it.id }
        selectedOrder.mapNotNull { map[it] }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.story_creator_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            stopPreview()
                            onBack()
                        },
                        modifier = Modifier.testTag("story_creator_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            stopPreview()
                            onSaveStory(
                                storyTitle,
                                selectedOrder.toList(),
                                selectedSongTitle,
                                selectedSongUri,
                                secondsPerSlide,
                                transitionStyle
                            )
                        },
                        enabled = selectedOrder.isNotEmpty() && !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("story_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoStories,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.story_save_play),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isSaving) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Story Title
                item {
                    OutlinedTextField(
                        value = storyTitle,
                        onValueChange = { storyTitle = it },
                        label = { Text(stringResource(R.string.story_title_label)) },
                        placeholder = { Text(stringResource(R.string.story_default_title)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_title_input")
                    )
                }

                // 2. Ordered Selected Sequence Strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (selectedOrder.isNotEmpty()) {
                                stringResource(R.string.story_photos_selected_hint, selectedOrder.size)
                            } else {
                                stringResource(R.string.story_pick_photos_hint)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (selectedPhotoEntities.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(selectedPhotoEntities, key = { _, p -> p.id }) { idx, photo ->
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { selectedOrder.remove(photo.id) }
                                    ) {
                                        AsyncImage(
                                            model = photo.uriString,
                                            contentDescription = photo.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                                .size(20.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Background Song Picker
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.story_music_label),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedButton(
                                onClick = {
                                    stopPreview()
                                    audioPickerLauncher.launch(arrayOf("audio/*"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("story_pick_device_song_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AudioFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.story_pick_device_song),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        // No Music option
                        val noMusicSelected = selectedTrackId == "none"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (noMusicSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            border = BorderStroke(
                                width = if (noMusicSelected) 1.5.dp else 1.dp,
                                color = if (noMusicSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    stopPreview()
                                    selectedTrackId = "none"
                                }
                                .testTag("story_track_none")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicOff,
                                    contentDescription = null,
                                    tint = if (noMusicSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.story_no_music),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (noMusicSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                if (noMusicSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Built-in & Device Audio Tracks
                        allTracks.forEach { track ->
                            val isSelected = selectedTrackId == track.id
                            val isPlayingPreview = previewingTrackId == track.id
                            val label = track.customTitle
                                ?: track.titleRes?.let { stringResource(it) }
                                ?: track.id

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedTrackId = track.id }
                                    .testTag("story_track_${track.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.MusicNote,
                                                contentDescription = null,
                                                tint = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            selectedTrackId = track.id
                                            if (isPlayingPreview) {
                                                stopPreview()
                                            } else {
                                                startPreview(track)
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("story_preview_track_${track.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingPreview) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                            contentDescription = stringResource(
                                                if (isPlayingPreview) R.string.story_preview_stop else R.string.story_preview_play
                                            ),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Slide Duration & Motion Style
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.story_duration_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 4, 5).forEach { secs ->
                                FilterChip(
                                    selected = secondsPerSlide == secs,
                                    onClick = { secondsPerSlide = secs },
                                    label = { Text(stringResource(R.string.story_duration_sec, secs)) },
                                    modifier = Modifier.testTag("story_duration_${secs}s")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.story_transition_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val styles = listOf(
                                "KEN_BURNS" to R.string.story_transition_ken_burns,
                                "FADE" to R.string.story_transition_fade,
                                "SLIDE" to R.string.story_transition_slide
                            )
                            styles.forEach { (key, resId) ->
                                FilterChip(
                                    selected = transitionStyle == key,
                                    onClick = { transitionStyle = key },
                                    label = { Text(stringResource(resId)) },
                                    modifier = Modifier.testTag("story_transition_${key.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // 5. Multi-Photo Picker Grid (chunked rows inside LazyColumn)
                itemsIndexed(photoRows) { _, rowPhotos ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (colIndex in 0 until 3) {
                            val photo = rowPhotos.getOrNull(colIndex)
                            if (photo == null) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val orderIndex = selectedOrder.indexOf(photo.id)
                                val isSelected = orderIndex >= 0
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 0.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            if (isSelected) {
                                                selectedOrder.remove(photo.id)
                                            } else {
                                                selectedOrder.add(photo.id)
                                            }
                                        }
                                        .testTag("story_photo_pick_${photo.id}")
                                ) {
                                    AsyncImage(
                                        model = photo.uriString,
                                        contentDescription = photo.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${orderIndex + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
