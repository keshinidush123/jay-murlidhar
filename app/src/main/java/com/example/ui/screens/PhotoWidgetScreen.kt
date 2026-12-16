package com.example.ui.screens

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CropDin
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PhotoEntity
import com.example.ui.theme.LocalCustomBgImageActive
import com.example.widget.PhotoWidgetConfig
import com.example.widget.PhotoWidgetFrameStyle
import com.example.widget.PhotoWidgetPrefs
import com.example.widget.PhotoWidgetProvider
import com.example.widget.PhotoWidgetSourceMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoWidgetScreen(
    allPhotos: List<PhotoEntity>,
    favoritePhotos: List<PhotoEntity>,
    initialPhotoId: Long = 0L,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) { PhotoWidgetPrefs(context) }
    val savedDefault = remember(prefs) { prefs.getDefaultConfig() }

    var sourceMode by remember(initialPhotoId) {
        mutableStateOf(
            if (initialPhotoId > 0L) PhotoWidgetSourceMode.SINGLE_PHOTO
            else savedDefault.sourceMode
        )
    }
    var selectedPhotoId by remember(initialPhotoId, allPhotos) {
        val fallback = allPhotos.firstOrNull()?.id ?: 0L
        val resolved = when {
            initialPhotoId > 0L && allPhotos.any { it.id == initialPhotoId } -> initialPhotoId
            savedDefault.photoId > 0L && allPhotos.any { it.id == savedDefault.photoId } -> savedDefault.photoId
            else -> fallback
        }
        mutableLongStateOf(resolved)
    }
    var frameStyle by remember { mutableStateOf(savedDefault.frameStyle) }
    var showCaption by remember { mutableStateOf(savedDefault.showCaption) }

    val existingWidgetCount = remember(context) {
        val manager = AppWidgetManager.getInstance(context)
        manager.getAppWidgetIds(ComponentName(context, PhotoWidgetProvider::class.java)).size
    }

    val previewPhoto = remember(sourceMode, selectedPhotoId, allPhotos, favoritePhotos) {
        when (sourceMode) {
            PhotoWidgetSourceMode.SINGLE_PHOTO ->
                allPhotos.firstOrNull { it.id == selectedPhotoId } ?: allPhotos.firstOrNull()
            PhotoWidgetSourceMode.FAVORITES ->
                favoritePhotos.firstOrNull() ?: allPhotos.firstOrNull()
            PhotoWidgetSourceMode.ALL_PHOTOS ->
                allPhotos.firstOrNull()
        }
    }

    val buildConfig = {
        PhotoWidgetConfig(
            sourceMode = sourceMode,
            photoId = selectedPhotoId,
            frameStyle = frameStyle,
            showCaption = showCaption,
            cycleIndex = 0
        )
    }

    val addPhotoWidgetToHome: () -> Unit = {
        val config = buildConfig()
        prefs.saveDefaultConfig(config)
        PhotoWidgetProvider.updateAllWidgets(context, config)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, PhotoWidgetProvider::class.java)
            if (manager.isRequestPinAppWidgetSupported) {
                val callbackIntent = Intent(context, PhotoWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                }
                val callback = PendingIntent.getBroadcast(
                    context,
                    601,
                    callbackIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                manager.requestPinAppWidget(provider, null, callback)
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.photo_widget_pin_manual_hint),
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.photo_widget_pin_manual_hint),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.photo_widget_studio_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("photo_widget_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(
                        alpha = if (LocalCustomBgImageActive.current) 0.48f else 1f
                    )
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Home Screen Widget Preview
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.photo_widget_preview_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF1A1645),
                                        Color(0xFF2D276E)
                                    )
                                )
                            )
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PhotoWidgetLivePreview(
                            photo = previewPhoto,
                            frameStyle = frameStyle,
                            showCaption = showCaption,
                            showNextArrow = sourceMode != PhotoWidgetSourceMode.SINGLE_PHOTO && allPhotos.size > 1
                        )
                    }
                }
            }

            // Source Mode Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.photo_widget_source_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = sourceMode == PhotoWidgetSourceMode.SINGLE_PHOTO,
                        onClick = { sourceMode = PhotoWidgetSourceMode.SINGLE_PHOTO },
                        label = { Text(stringResource(R.string.photo_widget_source_single)) },
                        modifier = Modifier.testTag("photo_widget_source_single")
                    )
                    FilterChip(
                        selected = sourceMode == PhotoWidgetSourceMode.ALL_PHOTOS,
                        onClick = { sourceMode = PhotoWidgetSourceMode.ALL_PHOTOS },
                        label = { Text(stringResource(R.string.photo_widget_source_all)) },
                        modifier = Modifier.testTag("photo_widget_source_all")
                    )
                    FilterChip(
                        selected = sourceMode == PhotoWidgetSourceMode.FAVORITES,
                        onClick = { sourceMode = PhotoWidgetSourceMode.FAVORITES },
                        label = { Text(stringResource(R.string.nav_favorites)) },
                        modifier = Modifier.testTag("photo_widget_source_favorites")
                    )
                }
            }

            // Photo Picker Strip when SINGLE_PHOTO is chosen
            if (sourceMode == PhotoWidgetSourceMode.SINGLE_PHOTO && allPhotos.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.photo_widget_pick_photo),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(allPhotos, key = { it.id }) { photo ->
                            val isSelected = photo.id == selectedPhotoId
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedPhotoId = photo.id }
                                    .testTag("photo_widget_pick_${photo.id}")
                            ) {
                                AsyncImage(
                                    model = photo.uriString,
                                    contentDescription = photo.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(20.dp)
                                            .background(Color.White, CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Frame Style Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.photo_widget_frame_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = frameStyle == PhotoWidgetFrameStyle.ROUNDED,
                        onClick = { frameStyle = PhotoWidgetFrameStyle.ROUNDED },
                        label = { Text(stringResource(R.string.photo_widget_frame_rounded)) },
                        leadingIcon = {
                            Icon(Icons.Filled.RoundedCorner, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("photo_widget_frame_rounded")
                    )
                    FilterChip(
                        selected = frameStyle == PhotoWidgetFrameStyle.CIRCLE,
                        onClick = { frameStyle = PhotoWidgetFrameStyle.CIRCLE },
                        label = { Text(stringResource(R.string.photo_widget_frame_circle)) },
                        leadingIcon = {
                            Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("photo_widget_frame_circle")
                    )
                    FilterChip(
                        selected = frameStyle == PhotoWidgetFrameStyle.POLAROID,
                        onClick = { frameStyle = PhotoWidgetFrameStyle.POLAROID },
                        label = { Text(stringResource(R.string.photo_widget_frame_polaroid)) },
                        leadingIcon = {
                            Icon(Icons.Filled.CropDin, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("photo_widget_frame_polaroid")
                    )
                }
            }

            // Show Title Switch
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.photo_widget_show_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.photo_widget_show_title_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = showCaption,
                        onCheckedChange = { showCaption = it },
                        modifier = Modifier.testTag("photo_widget_caption_switch")
                    )
                }
            }

            // Primary Action: Pin Photo Widget to Home Screen
            Button(
                onClick = addPhotoWidgetToHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("photo_widget_add_home_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddToHomeScreen,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.photo_widget_add_home),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (existingWidgetCount > 0) {
                OutlinedButton(
                    onClick = {
                        val config = buildConfig()
                        PhotoWidgetProvider.updateAllWidgets(context, config)
                        Toast.makeText(
                            context,
                            context.getString(R.string.msg_photo_widget_updated),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("photo_widget_update_existing_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.photo_widget_update_existing, existingWidgetCount))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PhotoWidgetLivePreview(
    photo: PhotoEntity?,
    frameStyle: PhotoWidgetFrameStyle,
    showCaption: Boolean,
    showNextArrow: Boolean
) {
    val frameShape = when (frameStyle) {
        PhotoWidgetFrameStyle.ROUNDED -> RoundedCornerShape(20.dp)
        PhotoWidgetFrameStyle.CIRCLE -> CircleShape
        PhotoWidgetFrameStyle.POLAROID -> RoundedCornerShape(14.dp)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (frameStyle == PhotoWidgetFrameStyle.POLAROID) {
            Surface(
                shape = frameShape,
                color = Color(0xFFFAF7F2),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (photo != null) {
                        AsyncImage(
                            model = photo.uriString,
                            contentDescription = photo.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = frameShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(
                    width = if (frameStyle == PhotoWidgetFrameStyle.CIRCLE) 3.dp else 1.5.dp,
                    color = Color.White.copy(alpha = 0.72f)
                ),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                if (photo != null) {
                    AsyncImage(
                        model = photo.uriString,
                        contentDescription = photo.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (showCaption || showNextArrow) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0x9912102E),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showCaption) {
                            photo?.title ?: stringResource(R.string.photo_widget_empty)
                        } else {
                            ""
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (showNextArrow) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
