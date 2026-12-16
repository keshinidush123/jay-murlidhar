package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PhotoEntity
import com.example.ui.theme.ViewerBackdrop
import com.example.ui.util.CropAspect
import com.example.ui.util.PhotoEditAdjustments
import com.example.ui.util.PhotoFilterPreset
import com.example.ui.util.buildComposeColorMatrix
import com.example.ui.util.presetDefaultAdjustments

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorScreen(
    photo: PhotoEntity?,
    isSaving: Boolean,
    onCancel: () -> Unit,
    onSaveCopy: (PhotoEditAdjustments) -> Unit
) {
    if (photo == null) return

    var adjustments by remember(photo.id) { mutableStateOf(PhotoEditAdjustments()) }
    var activeTabIndex by remember { mutableIntStateOf(0) } // 0=Filters, 1=Adjust, 2=Crop & Flip
    var activeSliderIndex by remember { mutableIntStateOf(0) }
    var isComparingOriginal by remember { mutableStateOf(false) }

    val displayedAdjustments = if (isComparingOriginal) PhotoEditAdjustments() else adjustments

    val animatedRotation by animateFloatAsState(
        targetValue = displayedAdjustments.rotationDegrees.toFloat(),
        label = "editor_rotation"
    )
    val animatedScaleX by animateFloatAsState(
        targetValue = if (displayedAdjustments.flipHorizontal) -1f else 1f,
        label = "editor_flip_h"
    )
    val animatedScaleY by animateFloatAsState(
        targetValue = if (displayedAdjustments.flipVertical) -1f else 1f,
        label = "editor_flip_v"
    )
    val activeColorFilter = remember(displayedAdjustments) {
        ColorFilter.colorMatrix(buildComposeColorMatrix(displayedAdjustments))
    }

    Scaffold(
        containerColor = ViewerBackdrop,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.editor_title), color = Color.White) },
                navigationIcon = {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("editor_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (adjustments.hasChanges) {
                        IconButton(
                            onClick = { isComparingOriginal = !isComparingOriginal },
                            modifier = Modifier.testTag("editor_compare_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Compare,
                                contentDescription = stringResource(R.string.editor_compare),
                                tint = if (isComparingOriginal) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            isComparingOriginal = false
                            adjustments = PhotoEditAdjustments()
                        },
                        enabled = adjustments.hasChanges && !isSaving,
                        modifier = Modifier.testTag("editor_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_reset),
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = { onSaveCopy(adjustments) },
                        enabled = adjustments.hasChanges && !isSaving,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .testTag("editor_save_copy_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(stringResource(R.string.action_save_copy))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ViewerBackdrop
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Live Preview Canvas with Crop Aspect + Vignette + Flip + Rotation
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                val cropRatio = displayedAdjustments.cropAspect.ratio
                Box(
                    modifier = Modifier
                        .then(
                            if (cropRatio != null) {
                                Modifier
                                    .aspectRatio(cropRatio, matchHeightConstraintsFirst = cropRatio < 1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            } else {
                                Modifier.fillMaxSize()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = photo.uriString,
                        contentDescription = photo.title,
                        contentScale = if (cropRatio != null) ContentScale.Crop else ContentScale.Fit,
                        colorFilter = activeColorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = animatedRotation
                                scaleX = animatedScaleX
                                scaleY = animatedScaleY
                            }
                    )

                    if (displayedAdjustments.vignette > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        0.45f to Color.Transparent,
                                        1.0f to Color.Black.copy(
                                            alpha = displayedAdjustments.vignette.coerceIn(0f, 0.85f)
                                        )
                                    )
                                )
                        )
                    }
                }
            }

            // Studio Controls Panel
            Surface(
                color = Color(0xFF16181F),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TabRow(
                        selectedTabIndex = activeTabIndex,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Tab(
                            selected = activeTabIndex == 0,
                            onClick = { activeTabIndex = 0 },
                            text = { Text(stringResource(R.string.editor_tab_filters)) },
                            icon = { Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("editor_tab_filters")
                        )
                        Tab(
                            selected = activeTabIndex == 1,
                            onClick = { activeTabIndex = 1 },
                            text = { Text(stringResource(R.string.editor_tab_adjust)) },
                            icon = { Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("editor_tab_adjust")
                        )
                        Tab(
                            selected = activeTabIndex == 2,
                            onClick = { activeTabIndex = 2 },
                            text = { Text(stringResource(R.string.editor_tab_crop)) },
                            icon = { Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("editor_tab_crop")
                        )
                    }

                    when (activeTabIndex) {
                        0 -> {
                            val presets = listOf(
                                PhotoFilterPreset.ORIGINAL to R.string.filter_original,
                                PhotoFilterPreset.VIVID to R.string.filter_vivid,
                                PhotoFilterPreset.MONO to R.string.filter_mono,
                                PhotoFilterPreset.WARM to R.string.filter_warm,
                                PhotoFilterPreset.COOL to R.string.filter_cool,
                                PhotoFilterPreset.SEPIA to R.string.filter_sepia
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(presets, key = { it.first.id }) { (preset, labelRes) ->
                                    val isSelected = adjustments.preset == preset
                                    val presetFilter = remember(preset) {
                                        ColorFilter.colorMatrix(
                                            buildComposeColorMatrix(presetDefaultAdjustments(preset))
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                adjustments = presetDefaultAdjustments(preset).copy(
                                                    rotationDegrees = adjustments.rotationDegrees,
                                                    flipHorizontal = adjustments.flipHorizontal,
                                                    flipVertical = adjustments.flipVertical,
                                                    cropAspect = adjustments.cropAspect,
                                                    vignette = adjustments.vignette
                                                )
                                            }
                                            .testTag("filter_preset_${preset.id}")
                                    ) {
                                        AsyncImage(
                                            model = photo.uriString,
                                            contentDescription = stringResource(labelRes),
                                            contentScale = ContentScale.Crop,
                                            colorFilter = presetFilter,
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .then(
                                                    if (isSelected) {
                                                        Modifier.border(
                                                            2.dp,
                                                            MaterialTheme.colorScheme.primary,
                                                            RoundedCornerShape(12.dp)
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val sliders = listOf(
                                    0 to R.string.editor_brightness,
                                    1 to R.string.editor_contrast,
                                    2 to R.string.editor_saturation,
                                    3 to R.string.editor_warmth,
                                    4 to R.string.editor_vignette
                                )
                                items(sliders, key = { it.first }) { (idx, labelRes) ->
                                    FilterChip(
                                        selected = activeSliderIndex == idx,
                                        onClick = { activeSliderIndex = idx },
                                        label = { Text(stringResource(labelRes)) }
                                    )
                                }
                            }

                            val (sliderValue, valueRange, onValueChange) = when (activeSliderIndex) {
                                0 -> Triple(
                                    adjustments.brightness,
                                    -0.45f..0.45f
                                ) { v: Float -> adjustments = adjustments.copy(brightness = v) }
                                1 -> Triple(
                                    adjustments.contrast,
                                    0.5f..1.6f
                                ) { v: Float -> adjustments = adjustments.copy(contrast = v) }
                                2 -> Triple(
                                    adjustments.saturation,
                                    0f..2f
                                ) { v: Float -> adjustments = adjustments.copy(saturation = v) }
                                3 -> Triple(
                                    adjustments.warmth,
                                    -0.4f..0.4f
                                ) { v: Float -> adjustments = adjustments.copy(warmth = v) }
                                else -> Triple(
                                    adjustments.vignette,
                                    0f..0.8f
                                ) { v: Float -> adjustments = adjustments.copy(vignette = v) }
                            }

                            Slider(
                                value = sliderValue,
                                onValueChange = onValueChange,
                                valueRange = valueRange,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .testTag("editor_adjustment_slider")
                            )
                        }

                        else -> {
                            val cropAspects = listOf(
                                CropAspect.ORIGINAL to R.string.crop_original,
                                CropAspect.SQUARE_1_1 to R.string.crop_1_1,
                                CropAspect.RATIO_4_3 to R.string.crop_4_3,
                                CropAspect.RATIO_3_4 to R.string.crop_3_4,
                                CropAspect.RATIO_16_9 to R.string.crop_16_9
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(cropAspects, key = { it.first.id }) { (aspect, labelRes) ->
                                    FilterChip(
                                        selected = adjustments.cropAspect == aspect,
                                        onClick = { adjustments = adjustments.copy(cropAspect = aspect) },
                                        label = { Text(stringResource(labelRes)) },
                                        modifier = Modifier.testTag("crop_aspect_${aspect.id}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        adjustments = adjustments.copy(
                                            rotationDegrees = (adjustments.rotationDegrees + 90) % 360
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("editor_rotate_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.RotateRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_rotate), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        adjustments = adjustments.copy(
                                            flipHorizontal = !adjustments.flipHorizontal
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("editor_flip_h_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Flip,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.editor_flip_h), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
