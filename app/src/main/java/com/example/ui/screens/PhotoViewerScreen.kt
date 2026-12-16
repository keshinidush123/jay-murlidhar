package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AlbumWithPhotos
import com.example.data.local.PhotoEntity
import com.example.ui.components.AddToAlbumSheet
import com.example.ui.components.PhotoDetailsSheet
import com.example.ui.theme.HeartRose
import com.example.ui.theme.ViewerBackdrop
import kotlinx.coroutines.delay

@Composable
fun PhotoViewerScreen(
    photos: List<PhotoEntity>,
    initialIndex: Int,
    autoPlaySlideshow: Boolean,
    isSecureMode: Boolean,
    albums: List<AlbumWithPhotos>,
    onBack: () -> Unit,
    onToggleFavorite: (PhotoEntity) -> Unit,
    onToggleLock: (PhotoEntity) -> Unit,
    onShare: (PhotoEntity) -> Unit,
    onEdit: (PhotoEntity) -> Unit,
    onCutout: (PhotoEntity) -> Unit,
    onMakePdf: (PhotoEntity) -> Unit,
    onAddToWidget: (PhotoEntity) -> Unit,
    onTrash: (PhotoEntity) -> Unit,
    onAddToAlbum: (albumId: Long, albumName: String, photoId: Long) -> Unit,
    onCreateAlbumAndAdd: (albumName: String, photoId: Long) -> Unit,
    onUpdateMetadata: (photoId: Long, title: String, caption: String) -> Unit
) {
    if (photos.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val safeInitial = initialIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { photos.size })
    var showChrome by remember { mutableStateOf(!autoPlaySlideshow) }
    var isSlideshowPlaying by remember { mutableStateOf(autoPlaySlideshow) }
    var showDetailsSheet by remember { mutableStateOf(false) }
    var showAlbumSheet by remember { mutableStateOf(false) }

    LaunchedEffect(isSlideshowPlaying, photos.size) {
        while (isSlideshowPlaying && photos.size > 1) {
            delay(3500L)
            val nextPage = (pagerState.currentPage + 1) % photos.size
            pagerState.animateScrollToPage(nextPage)
        }
    }

    val currentPhoto = photos.getOrNull(pagerState.currentPage) ?: photos.first()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ViewerBackdrop)
    ) {
        HorizontalPager(
            state = pagerState,
            key = { index -> photos.getOrNull(index)?.id ?: index },
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val photo = photos[page]
            ZoomablePhotoPage(
                photo = photo,
                onTap = { showChrome = !showChrome },
                onLongPressCutout = { onCutout(photo) }
            )
        }

        // Top Bar Overlay
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("viewer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentPhoto.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${pagerState.currentPage + 1} / ${photos.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                    if (photos.size > 1) {
                        IconButton(
                            onClick = { isSlideshowPlaying = !isSlideshowPlaying },
                            modifier = Modifier.testTag("viewer_slideshow_toggle")
                        ) {
                            Icon(
                                imageVector = if (isSlideshowPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.menu_slideshow),
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(
                        onClick = { showDetailsSheet = true },
                        modifier = Modifier.testTag("viewer_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = stringResource(R.string.action_info),
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Bottom Action Bar Overlay
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (currentPhoto.caption.isNotBlank()) {
                    Text(
                        text = currentPhoto.caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ViewerActionItem(
                            icon = if (currentPhoto.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            label = stringResource(R.string.action_favorite),
                            tint = if (currentPhoto.isFavorite) HeartRose else Color.White,
                            onClick = { onToggleFavorite(currentPhoto) },
                            modifier = Modifier.testTag("viewer_favorite_button")
                        )
                        ViewerActionItem(
                            icon = Icons.Filled.ContentCut,
                            label = stringResource(R.string.label_cutout_short),
                            tint = Color.White,
                            onClick = { onCutout(currentPhoto) },
                            modifier = Modifier.testTag("viewer_cutout_button")
                        )
                        ViewerActionItem(
                            icon = Icons.Filled.Edit,
                            label = stringResource(R.string.action_edit),
                            tint = Color.White,
                            onClick = { onEdit(currentPhoto) },
                            modifier = Modifier.testTag("viewer_edit_button")
                        )
                        ViewerActionItem(
                            icon = Icons.Filled.PictureAsPdf,
                            label = stringResource(R.string.label_pdf_short),
                            tint = Color.White,
                            onClick = { onMakePdf(currentPhoto) },
                            modifier = Modifier.testTag("viewer_pdf_button")
                        )
                        ViewerActionItem(
                            icon = Icons.Filled.Share,
                            label = stringResource(R.string.action_share),
                            tint = Color.White,
                            onClick = { onShare(currentPhoto) },
                            modifier = Modifier.testTag("viewer_share_button")
                        )
                        if (!isSecureMode) {
                            ViewerActionItem(
                                icon = Icons.Filled.Widgets,
                                label = stringResource(R.string.label_widget_short),
                                tint = Color.White,
                                onClick = { onAddToWidget(currentPhoto) },
                                modifier = Modifier.testTag("viewer_widget_button")
                            )
                            ViewerActionItem(
                                icon = Icons.Filled.CreateNewFolder,
                                label = stringResource(R.string.label_album_short),
                                tint = Color.White,
                                onClick = { showAlbumSheet = true },
                                modifier = Modifier.testTag("viewer_album_button")
                            )
                        }
                        ViewerActionItem(
                            icon = if (isSecureMode) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            label = stringResource(
                                if (isSecureMode) R.string.label_unlock_short else R.string.label_lock_short
                            ),
                            tint = Color.White,
                            onClick = { onToggleLock(currentPhoto) },
                            modifier = Modifier.testTag("viewer_lock_button")
                        )
                        ViewerActionItem(
                            icon = Icons.Filled.DeleteOutline,
                            label = stringResource(R.string.action_delete),
                            tint = Color.White,
                            onClick = { onTrash(currentPhoto) },
                            modifier = Modifier.testTag("viewer_trash_button")
                        )
                    }
                }
                Spacer(modifier = Modifier.size(4.dp))
            }
        }
    }

    if (showDetailsSheet) {
        PhotoDetailsSheet(
            photo = currentPhoto,
            onSaveMetadata = { newTitle, newCaption ->
                onUpdateMetadata(currentPhoto.id, newTitle, newCaption)
            },
            onDismiss = { showDetailsSheet = false }
        )
    }

    if (showAlbumSheet) {
        AddToAlbumSheet(
            albums = albums,
            onSelectAlbum = { album ->
                showAlbumSheet = false
                onAddToAlbum(album.album.id, album.album.name, currentPhoto.id)
            },
            onCreateNewAlbum = { name ->
                showAlbumSheet = false
                onCreateAlbumAndAdd(name, currentPhoto.id)
            },
            onDismiss = { showAlbumSheet = false }
        )
    }
}

@Composable
private fun ViewerActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ZoomablePhotoPage(
    photo: PhotoEntity,
    onTap: () -> Unit,
    onLongPressCutout: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var scale by remember(photo.id) { mutableFloatStateOf(1f) }
    var offset by remember(photo.id) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(photo.id) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = {
                        if (scale <= 1.05f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPressCutout()
                        }
                    },
                    onDoubleTap = {
                        if (scale > 1.1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.4f
                        }
                    }
                )
            }
            .pointerInput(photo.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        if (pointerCount > 1 || scale > 1.02f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                            scale = newScale
                            if (newScale <= 1.01f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                val maxX = (size.width * (newScale - 1f)) / 2f
                                val maxY = (size.height * (newScale - 1f)) / 2f
                                offset = Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = photo.uriString,
            contentDescription = photo.title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}
