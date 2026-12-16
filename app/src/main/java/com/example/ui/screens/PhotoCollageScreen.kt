package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.BorderAll
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PhotoEntity
import com.example.ui.theme.LocalCustomBgImageActive
import com.example.ui.util.CollageAspectRatio
import com.example.ui.util.CollageBitmapUtils
import com.example.ui.util.CollageFramePalette
import com.example.ui.util.CollageLayoutMode
import com.example.ui.util.CollageRenderConfig
import com.example.ui.util.CollageShapeStyle
import kotlin.math.min
import kotlin.math.roundToInt

private enum class CollageControlTab {
    PHOTOS,
    LAYOUT,
    SHAPE,
    FRAME
}

private class CollageCellComposeShape(
    private val shapeStyle: CollageShapeStyle
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val rect = android.graphics.RectF(0f, 0f, size.width, size.height)
        val corner = min(size.width, size.height) * 0.10f
        val path = CollageBitmapUtils.buildShapePath(rect, shapeStyle, corner)
        return Outline.Generic(path.asComposePath())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoCollageScreen(
    allPhotos: List<PhotoEntity>,
    initialSelectedIds: List<Long>,
    isSaving: Boolean,
    onSaveCollage: (config: CollageRenderConfig, title: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPhotoIds by remember(initialSelectedIds, allPhotos) {
        val validInitial = initialSelectedIds.filter { id -> allPhotos.any { it.id == id } }.take(9)
        val defaults = if (validInitial.isNotEmpty()) {
            validInitial
        } else {
            allPhotos.take(4).map { it.id }
        }
        mutableStateOf(defaults)
    }

    var layoutMode by remember { mutableStateOf(CollageLayoutMode.GRID) }
    var shapeStyle by remember { mutableStateOf(CollageShapeStyle.MIXED) }
    var aspectRatio by remember { mutableStateOf(CollageAspectRatio.SQUARE_1_1) }
    var palette by remember { mutableStateOf(CollageFramePalette.CREAM) }
    var spacingFraction by remember { mutableFloatStateOf(0.35f) }
    var showBorders by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf(CollageControlTab.SHAPE) }
    var swapSourceIndex by remember { mutableIntStateOf(-1) }

    val photoById = remember(allPhotos) { allPhotos.associateBy { it.id } }
    val selectedPhotos = remember(selectedPhotoIds, photoById) {
        selectedPhotoIds.mapNotNull { photoById[it] }
    }
    val renderConfig = remember(
        selectedPhotos,
        layoutMode,
        shapeStyle,
        aspectRatio,
        palette,
        spacingFraction,
        showBorders
    ) {
        CollageRenderConfig(
            photoUris = selectedPhotos.map { it.uriString },
            layoutMode = layoutMode,
            shapeStyle = shapeStyle,
            aspectRatio = aspectRatio,
            palette = palette,
            spacingFraction = spacingFraction,
            showBorders = showBorders
        )
    }

    val defaultTitle = stringResource(R.string.collage_default_title)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.collage_studio_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.collage_selected_count, selectedPhotos.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("collage_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (selectedPhotos.size > 1) {
                        IconButton(
                            onClick = {
                                swapSourceIndex = -1
                                selectedPhotoIds = selectedPhotoIds.shuffled()
                            },
                            modifier = Modifier.testTag("collage_shuffle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shuffle,
                                contentDescription = stringResource(R.string.collage_shuffle)
                            )
                        }
                    }
                    Button(
                        onClick = { onSaveCollage(renderConfig, defaultTitle) },
                        enabled = !isSaving && selectedPhotos.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("collage_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_save))
                        }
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
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            if (isSaving) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Live Interactive Collage Frame Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (selectedPhotos.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .aspectRatio(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.collage_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        CollageFramePreview(
                            photos = selectedPhotos,
                            config = renderConfig,
                            swapSourceIndex = swapSourceIndex,
                            onSlotTap = { tappedIndex ->
                                if (selectedPhotos.size <= 1) return@CollageFramePreview
                                if (swapSourceIndex == -1) {
                                    swapSourceIndex = tappedIndex
                                } else if (swapSourceIndex == tappedIndex) {
                                    swapSourceIndex = -1
                                } else {
                                    val mutable = selectedPhotoIds.toMutableList()
                                    if (swapSourceIndex in mutable.indices && tappedIndex in mutable.indices) {
                                        val tmp = mutable[swapSourceIndex]
                                        mutable[swapSourceIndex] = mutable[tappedIndex]
                                        mutable[tappedIndex] = tmp
                                        selectedPhotoIds = mutable
                                    }
                                    swapSourceIndex = -1
                                }
                            },
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .widthIn(max = 380.dp)
                                .aspectRatio(aspectRatio.ratio)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (swapSourceIndex >= 0) {
                                stringResource(R.string.collage_swap_second_hint)
                            } else {
                                stringResource(R.string.collage_swap_hint)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom Control Panel
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 12.dp)
                ) {
                    // Tab selector pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CollageTabPill(
                            label = stringResource(R.string.collage_tab_photos),
                            icon = Icons.Filled.Collections,
                            selected = activeTab == CollageControlTab.PHOTOS,
                            onClick = { activeTab = CollageControlTab.PHOTOS },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("collage_tab_photos")
                        )
                        CollageTabPill(
                            label = stringResource(R.string.collage_tab_layout),
                            icon = Icons.Filled.GridView,
                            selected = activeTab == CollageControlTab.LAYOUT,
                            onClick = { activeTab = CollageControlTab.LAYOUT },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("collage_tab_layout")
                        )
                        CollageTabPill(
                            label = stringResource(R.string.collage_tab_shapes),
                            icon = Icons.Filled.Star,
                            selected = activeTab == CollageControlTab.SHAPE,
                            onClick = { activeTab = CollageControlTab.SHAPE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("collage_tab_shapes")
                        )
                        CollageTabPill(
                            label = stringResource(R.string.collage_tab_frame),
                            icon = Icons.Filled.Palette,
                            selected = activeTab == CollageControlTab.FRAME,
                            onClick = { activeTab = CollageControlTab.FRAME },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("collage_tab_frame")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when (activeTab) {
                        CollageControlTab.PHOTOS -> {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(allPhotos, key = { it.id }) { photo ->
                                    val orderIndex = selectedPhotoIds.indexOf(photo.id)
                                    val isSelected = orderIndex >= 0
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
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
                                            .clickable {
                                                swapSourceIndex = -1
                                                selectedPhotoIds = if (isSelected) {
                                                    selectedPhotoIds - photo.id
                                                } else if (selectedPhotoIds.size < 9) {
                                                    selectedPhotoIds + photo.id
                                                } else {
                                                    selectedPhotoIds.dropLast(1) + photo.id
                                                }
                                            }
                                            .testTag("collage_pick_${photo.id}")
                                    ) {
                                        AsyncImage(
                                            model = photo.uriString,
                                            contentDescription = photo.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (isSelected) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(22.dp)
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

                        CollageControlTab.LAYOUT -> {
                            val layoutOptions = listOf(
                                Triple(CollageLayoutMode.GRID, R.string.collage_layout_grid, Icons.Filled.GridView),
                                Triple(CollageLayoutMode.SPOTLIGHT, R.string.collage_layout_spotlight, Icons.Filled.AutoAwesomeMosaic),
                                Triple(CollageLayoutMode.CIRCLE_RING, R.string.collage_layout_ring, Icons.Filled.RadioButtonUnchecked),
                                Triple(CollageLayoutMode.SCRAPBOOK, R.string.collage_layout_scrapbook, Icons.Filled.Style),
                                Triple(CollageLayoutMode.STRIPS, R.string.collage_layout_strips, Icons.Filled.ViewColumn),
                                Triple(CollageLayoutMode.HEART_CLUSTER, R.string.collage_layout_heart, Icons.Filled.Favorite)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(layoutOptions, key = { it.first.name }) { (mode, labelRes, icon) ->
                                    FilterChip(
                                        selected = layoutMode == mode,
                                        onClick = {
                                            layoutMode = mode
                                            if (mode == CollageLayoutMode.CIRCLE_RING && shapeStyle == CollageShapeStyle.ROUNDED) {
                                                shapeStyle = CollageShapeStyle.CIRCLE
                                            } else if (mode == CollageLayoutMode.HEART_CLUSTER && shapeStyle == CollageShapeStyle.ROUNDED) {
                                                shapeStyle = CollageShapeStyle.HEART
                                            }
                                        },
                                        label = { Text(stringResource(labelRes)) },
                                        leadingIcon = {
                                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        modifier = Modifier.testTag("collage_layout_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        CollageControlTab.SHAPE -> {
                            val shapeOptions = listOf(
                                Triple(CollageShapeStyle.MIXED, R.string.collage_shape_mixed, Icons.Filled.AutoAwesomeMosaic),
                                Triple(CollageShapeStyle.HEART, R.string.collage_shape_heart, Icons.Filled.Favorite),
                                Triple(CollageShapeStyle.CIRCLE, R.string.collage_shape_circle, Icons.Filled.RadioButtonUnchecked),
                                Triple(CollageShapeStyle.STAR, R.string.collage_shape_star, Icons.Filled.Star),
                                Triple(CollageShapeStyle.HEXAGON, R.string.collage_shape_hexagon, Icons.Filled.Hexagon),
                                Triple(CollageShapeStyle.DIAMOND, R.string.collage_shape_diamond, Icons.Filled.CheckCircle),
                                Triple(CollageShapeStyle.ARCH, R.string.collage_shape_arch, Icons.Filled.CropSquare),
                                Triple(CollageShapeStyle.ROUNDED, R.string.collage_shape_rounded, Icons.Filled.RoundedCorner)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(shapeOptions, key = { it.first.name }) { (style, labelRes, icon) ->
                                    FilterChip(
                                        selected = shapeStyle == style,
                                        onClick = { shapeStyle = style },
                                        label = { Text(stringResource(labelRes)) },
                                        leadingIcon = {
                                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        modifier = Modifier.testTag("collage_shape_${style.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        CollageControlTab.FRAME -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Aspect ratios
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AspectRatio,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    val ratios = listOf(
                                        CollageAspectRatio.SQUARE_1_1 to "1:1",
                                        CollageAspectRatio.PORTRAIT_4_5 to "4:5",
                                        CollageAspectRatio.CLASSIC_3_4 to "3:4",
                                        CollageAspectRatio.LANDSCAPE_4_3 to "4:3"
                                    )
                                    ratios.forEach { (r, label) ->
                                        FilterChip(
                                            selected = aspectRatio == r,
                                            onClick = { aspectRatio = r },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("collage_ratio_${r.name.lowercase()}")
                                        )
                                    }
                                }

                                // Frame Background Colors
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(CollageFramePalette.entries, key = { it.name }) { pal ->
                                        val selected = palette == pal
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(
                                                            Color(pal.startColorArgb),
                                                            Color(pal.endColorArgb)
                                                        )
                                                    )
                                                )
                                                .border(
                                                    width = if (selected) 3.dp else 1.dp,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                                    },
                                                    shape = CircleShape
                                                )
                                                .clickable { palette = pal }
                                                .testTag("collage_palette_${pal.name.lowercase()}")
                                        )
                                    }
                                }

                                // Spacing + Border toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.BorderAll,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.collage_spacing),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Slider(
                                        value = spacingFraction,
                                        onValueChange = { spacingFraction = it },
                                        valueRange = 0f..1f,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.collage_border),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Switch(
                                        checked = showBorders,
                                        onCheckedChange = { showBorders = it },
                                        modifier = Modifier.testTag("collage_border_switch")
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

@Composable
private fun CollageFramePreview(
    photos: List<PhotoEntity>,
    config: CollageRenderConfig,
    swapSourceIndex: Int,
    onSlotTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val slots = remember(photos.size, config.layoutMode) {
        CollageBitmapUtils.computeSlots(photos.size, config.layoutMode)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 8.dp,
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(config.palette.startColorArgb),
                            Color(config.palette.endColorArgb)
                        )
                    )
                )
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val outerPad = widthPx * (0.025f + config.spacingFraction * 0.045f)
            val contentW = (widthPx - outerPad * 2f).coerceAtLeast(40f)
            val contentH = (heightPx - outerPad * 2f).coerceAtLeast(40f)
            val cellGap = widthPx * (0.008f + config.spacingFraction * 0.032f)
            val borderStrokePx = (widthPx * 0.008f).coerceIn(2f, 8f)

            slots.forEachIndexed { index, slot ->
                val photo = photos.getOrNull(index) ?: return@forEachIndexed
                val rawL = outerPad + slot.left * contentW
                val rawT = outerPad + slot.top * contentH
                val rawR = outerPad + slot.right * contentW
                val rawB = outerPad + slot.bottom * contentH

                val inset = cellGap * 0.5f
                val cellL = (rawL + inset).coerceAtMost(rawR - 12f)
                val cellT = (rawT + inset).coerceAtMost(rawB - 12f)
                val cellW = (rawR - inset - cellL).coerceAtLeast(12f)
                val cellH = (rawB - inset - cellT).coerceAtLeast(12f)

                val effectiveShape = CollageBitmapUtils.resolveEffectiveShape(
                    index = index,
                    globalStyle = config.shapeStyle,
                    slotSpec = slot
                )
                val composeShape = remember(effectiveShape) {
                    CollageCellComposeShape(effectiveShape)
                }
                val isSwapSelected = swapSourceIndex == index
                val borderColor = if (isSwapSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color(config.palette.borderColorArgb)
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(cellL.roundToInt(), cellT.roundToInt()) }
                        .size(
                            width = with(density) { cellW.toDp() },
                            height = with(density) { cellH.toDp() }
                        )
                        .graphicsLayer { rotationZ = slot.rotationDeg }
                        .clip(composeShape)
                        .clickable { onSlotTap(index) }
                        .testTag("collage_slot_$index")
                ) {
                    AsyncImage(
                        model = photo.uriString,
                        contentDescription = photo.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (config.showBorders || isSwapSelected) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val rect = android.graphics.RectF(0f, 0f, size.width, size.height)
                            val corner = min(size.width, size.height) * 0.10f
                            val path = CollageBitmapUtils.buildShapePath(rect, effectiveShape, corner)
                            drawPath(
                                path = path.asComposePath(),
                                color = borderColor,
                                style = Stroke(
                                    width = if (isSwapSelected) borderStrokePx * 2f else borderStrokePx,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollageTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        } else null,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
