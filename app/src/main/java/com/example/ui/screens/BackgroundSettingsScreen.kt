package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatColorReset
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AppearanceSettings
import com.example.data.local.PhotoEntity
import kotlin.math.roundToInt

private data class BgColorPreset(
    val id: String,
    val argb: Long?,
    val previewColor: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundSettingsScreen(
    settings: AppearanceSettings,
    allPhotos: List<PhotoEntity>,
    isProcessing: Boolean,
    onSetThemeOverride: (Boolean?) -> Unit,
    onSetBgColor: (Long?) -> Unit,
    onSelectGalleryBgImage: (String) -> Unit,
    onImportDeviceBgImage: (Uri) -> Unit,
    onClearBgImage: () -> Unit,
    onSetOverlayAlpha: (Float) -> Unit,
    onResetAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportDeviceBgImage(uri)
        }
    }

    val presets = remember {
        listOf(
            BgColorPreset("default", null, Color(0xFFFAF8F5)),
            BgColorPreset("ivory", 0xFFFAF6EE, Color(0xFFFAF6EE)),
            BgColorPreset("ocean", 0xFFE6F1F8, Color(0xFFE6F1F8)),
            BgColorPreset("mint", 0xFFE7F4EE, Color(0xFFE7F4EE)),
            BgColorPreset("blush", 0xFFFCECEF, Color(0xFFFCECEF)),
            BgColorPreset("sand", 0xFFF7E7D4, Color(0xFFF7E7D4)),
            BgColorPreset("indigo", 0xFF141838, Color(0xFF141838)),
            BgColorPreset("forest", 0xFF102820, Color(0xFF102820)),
            BgColorPreset("plum", 0xFF2B1331, Color(0xFF2B1331)),
            BgColorPreset("obsidian", 0xFF0A0A0C, Color(0xFF0A0A0C))
        )
    }

    val initialHsv = remember(settings.customBgColorArgb) {
        val hsv = FloatArray(3)
        val colorInt = settings.customBgColorArgb?.toInt() ?: 0xFFE6F1F8.toInt()
        AndroidColor.colorToHSV(colorInt, hsv)
        hsv
    }
    var hue by remember(settings.customBgColorArgb) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(settings.customBgColorArgb) { mutableFloatStateOf(initialHsv[1].coerceAtLeast(0.15f)) }
    var value by remember(settings.customBgColorArgb) { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.12f)) }

    val applyCustomHsv: () -> Unit = {
        val argbInt = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
        onSetBgColor(argbInt.toLong() and 0xFFFFFFFFL)
    }

    val previewBgColor = settings.customBgColorArgb?.let { Color(it.toInt()) }
        ?: MaterialTheme.colorScheme.background
    val hasBgImage = settings.bgImageUri.isNotBlank()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.bg_settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("bg_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onResetAll,
                        modifier = Modifier.testTag("bg_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_reset)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(
                        alpha = if (hasBgImage) 0.45f else 1f
                    )
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isProcessing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                // 1. Live Preview Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(previewBgColor)
                        ) {
                            if (hasBgImage) {
                                AsyncImage(
                                    model = settings.bgImageUri,
                                    contentDescription = stringResource(R.string.bg_preview_label),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(previewBgColor.copy(alpha = settings.bgOverlayAlpha))
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.brand_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.bg_preview_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    allPhotos.take(3).forEach { photo ->
                                        AsyncImage(
                                            model = photo.uriString,
                                            contentDescription = photo.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(78.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    if (allPhotos.isEmpty()) {
                                        repeat(3) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(78.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Theme Mode
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.bg_theme_mode_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.darkThemeOverride == null && settings.customBgColorArgb == null,
                                onClick = {
                                    onSetBgColor(null)
                                    onSetThemeOverride(null)
                                },
                                label = { Text(stringResource(R.string.bg_mode_system)) },
                                modifier = Modifier.testTag("bg_mode_system")
                            )
                            FilterChip(
                                selected = settings.darkThemeOverride == false && settings.customBgColorArgb == null,
                                onClick = {
                                    onSetBgColor(null)
                                    onSetThemeOverride(false)
                                },
                                label = { Text(stringResource(R.string.bg_mode_light)) },
                                modifier = Modifier.testTag("bg_mode_light")
                            )
                            FilterChip(
                                selected = settings.darkThemeOverride == true && settings.customBgColorArgb == null,
                                onClick = {
                                    onSetBgColor(null)
                                    onSetThemeOverride(true)
                                },
                                label = { Text(stringResource(R.string.bg_mode_dark)) },
                                modifier = Modifier.testTag("bg_mode_dark")
                            )
                        }
                    }
                }

                // 3. Background Color Presets + Custom Color Sliders
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (hasBgImage) 0.84f else 0.96f),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.bg_color_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(presets, key = { it.id }) { preset ->
                                    val isSelected = settings.customBgColorArgb == preset.argb
                                    val checkTint = if (preset.previewColor.luminance() < 0.45f) {
                                        Color.White
                                    } else {
                                        Color.Black
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(preset.previewColor)
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable { onSetBgColor(preset.argb) }
                                            .testTag("bg_preset_${preset.id}")
                                    ) {
                                        if (preset.argb == null) {
                                            Icon(
                                                imageVector = Icons.Filled.FormatColorReset,
                                                contentDescription = stringResource(R.string.bg_color_default),
                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else checkTint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = checkTint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Custom Color Sliders
                            Text(
                                text = stringResource(R.string.bg_custom_color_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Hue Bar indicator
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.Red,
                                                Color.Yellow,
                                                Color.Green,
                                                Color.Cyan,
                                                Color.Blue,
                                                Color.Magenta,
                                                Color.Red
                                            )
                                        )
                                    )
                            )
                            Slider(
                                value = hue,
                                onValueChange = {
                                    hue = it
                                    applyCustomHsv()
                                },
                                valueRange = 0f..360f,
                                modifier = Modifier.testTag("bg_hue_slider")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.bg_color_richness),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Slider(
                                        value = sat,
                                        onValueChange = {
                                            sat = it
                                            applyCustomHsv()
                                        },
                                        valueRange = 0f..1f,
                                        modifier = Modifier.testTag("bg_sat_slider")
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.bg_color_brightness),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Slider(
                                        value = value,
                                        onValueChange = {
                                            value = it
                                            applyCustomHsv()
                                        },
                                        valueRange = 0.05f..1f,
                                        modifier = Modifier.testTag("bg_val_slider")
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Background Image Section
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (hasBgImage) 0.84f else 0.96f),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.bg_image_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        bgPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("bg_pick_device_image_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.bg_pick_image_device),
                                        maxLines = 1
                                    )
                                }

                                if (hasBgImage) {
                                    OutlinedButton(
                                        onClick = onClearBgImage,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("bg_clear_image_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.HideImage,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.bg_clear_image))
                                    }
                                }
                            }

                            if (allPhotos.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.bg_pick_from_gallery),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(allPhotos, key = { it.id }) { photo ->
                                        val isCurrent = settings.bgImageUri == photo.uriString
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .border(
                                                    width = if (isCurrent) 2.5.dp else 1.dp,
                                                    color = if (isCurrent) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { onSelectGalleryBgImage(photo.uriString) }
                                                .testTag("bg_gallery_pick_${photo.id}")
                                        ) {
                                            AsyncImage(
                                                model = photo.uriString,
                                                contentDescription = photo.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (isCurrent) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                        .size(20.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (hasBgImage) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(R.string.bg_overlay_opacity_label),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${(settings.bgOverlayAlpha * 100f).roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Slider(
                                        value = settings.bgOverlayAlpha,
                                        onValueChange = onSetOverlayAlpha,
                                        valueRange = 0.10f..0.88f,
                                        modifier = Modifier.testTag("bg_dim_slider")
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
