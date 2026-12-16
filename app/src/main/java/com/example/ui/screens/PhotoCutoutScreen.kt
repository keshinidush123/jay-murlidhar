package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PhotoEntity
import com.example.ui.theme.ViewerBackdrop
import com.example.ui.util.CutoutBitmapUtils
import com.example.ui.util.CutoutShapeMode
import com.example.ui.util.CutoutSticker
import com.example.ui.util.PlacedCutoutLayer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoCutoutScreen(
    initialPhoto: PhotoEntity?,
    allPhotos: List<PhotoEntity>,
    cutoutTray: List<CutoutSticker>,
    isSaving: Boolean,
    loadBitmap: suspend (String) -> Bitmap?,
    onCopyCutout: (CutoutSticker) -> Unit,
    onSaveComposite: (targetPhoto: PhotoEntity, compositeBitmap: Bitmap) -> Unit,
    onCancel: () -> Unit
) {
    if (initialPhoto == null) return

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var currentTargetPhoto by remember(initialPhoto.id) { mutableStateOf(initialPhoto) }
    var backgroundBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingBitmap by remember { mutableStateOf(true) }

    var shapeMode by remember { mutableStateOf(CutoutShapeMode.LASSO) }
    var isSelectingRegion by remember { mutableStateOf(true) }
    val activeDragPoints = remember { mutableStateListOf<Offset>() }

    var placedLayers by remember { mutableStateOf<List<PlacedCutoutLayer>>(emptyList()) }
    var activeLayerId by remember { mutableStateOf<String?>(null) }
    var showTargetPhotoPicker by remember { mutableStateOf(false) }

    LaunchedEffect(currentTargetPhoto.uriString) {
        isLoadingBitmap = true
        backgroundBitmap = loadBitmap(currentTargetPhoto.uriString)
        isLoadingBitmap = false
    }

    val activeLayer = placedLayers.firstOrNull { it.id == activeLayerId } ?: placedLayers.lastOrNull()

    Scaffold(
        containerColor = ViewerBackdrop,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cutout_title), color = Color.White) },
                navigationIcon = {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("cutout_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            val bg = backgroundBitmap ?: return@Button
                            if (placedLayers.isNotEmpty()) {
                                val composite = CutoutBitmapUtils.compositeCutouts(bg, placedLayers)
                                onSaveComposite(currentTargetPhoto, composite)
                            }
                        },
                        enabled = placedLayers.isNotEmpty() && backgroundBitmap != null && !isSaving,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .testTag("cutout_save_button")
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
            // Interactive Canvas Workspace
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                val bg = backgroundBitmap
                if (isLoadingBitmap || bg == null) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                } else {
                    val bmpRatio = bg.width.toFloat() / bg.height.toFloat().coerceAtLeast(1f)
                    val maxW = constraints.maxWidth.toFloat()
                    val maxH = constraints.maxHeight.toFloat()
                    val containerRatio = maxW / maxH.coerceAtLeast(1f)

                    val (canvasPxW, canvasPxH) = if (bmpRatio > containerRatio) {
                        maxW to (maxW / bmpRatio)
                    } else {
                        (maxH * bmpRatio) to maxH
                    }

                    val canvasDpW = with(density) { canvasPxW.toDp() }
                    val canvasDpH = with(density) { canvasPxH.toDp() }

                    Box(
                        modifier = Modifier
                            .size(canvasDpW, canvasDpH)
                            .clip(RoundedCornerShape(10.dp))
                            .pointerInput(isSelectingRegion, shapeMode, bg) {
                                if (!isSelectingRegion) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        activeDragPoints.clear()
                                        activeDragPoints.add(
                                            Offset(
                                                (startOffset.x / canvasPxW).coerceIn(0f, 1f),
                                                (startOffset.y / canvasPxH).coerceIn(0f, 1f)
                                            )
                                        )
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val norm = Offset(
                                            (change.position.x / canvasPxW).coerceIn(0f, 1f),
                                            (change.position.y / canvasPxH).coerceIn(0f, 1f)
                                        )
                                        activeDragPoints.add(norm)
                                    },
                                    onDragEnd = {
                                        val extracted = CutoutBitmapUtils.extractCutout(
                                            source = bg,
                                            normalizedPoints = activeDragPoints.toList(),
                                            mode = shapeMode
                                        )
                                        activeDragPoints.clear()
                                        if (extracted != null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            val (stickerBitmap, normBounds) = extracted
                                            val sticker = CutoutSticker(bitmap = stickerBitmap)
                                            onCopyCutout(sticker)
                                            val newLayer = PlacedCutoutLayer(
                                                sticker = sticker,
                                                centerXFraction = normBounds.centerX(),
                                                centerYFraction = normBounds.centerY(),
                                                widthFraction = normBounds.width().coerceIn(0.12f, 0.9f),
                                                scale = 1.05f
                                            )
                                            placedLayers = placedLayers + newLayer
                                            activeLayerId = newLayer.id
                                            isSelectingRegion = false
                                        }
                                    },
                                    onDragCancel = {
                                        activeDragPoints.clear()
                                    }
                                )
                            }
                            .testTag("cutout_canvas")
                    ) {
                        Image(
                            bitmap = bg.asImageBitmap(),
                            contentDescription = currentTargetPhoto.title,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Placed draggable cutouts
                        placedLayers.forEach { layer ->
                            val isSelected = layer.id == activeLayer?.id
                            val stickerAspect = layer.sticker.bitmap.height.toFloat() /
                                layer.sticker.bitmap.width.toFloat().coerceAtLeast(1f)
                            val baseWidthPx = layer.widthFraction * canvasPxW
                            val baseHeightPx = baseWidthPx * stickerAspect
                            val baseWidthDp = with(density) { baseWidthPx.toDp() }
                            val baseHeightDp = with(density) { baseHeightPx.toDp() }

                            val offsetX = (layer.centerXFraction * canvasPxW - baseWidthPx / 2f).roundToInt()
                            val offsetY = (layer.centerYFraction * canvasPxH - baseHeightPx / 2f).roundToInt()

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(offsetX, offsetY) }
                                    .size(baseWidthDp, baseHeightDp)
                                    .graphicsLayer {
                                        scaleX = layer.scale
                                        scaleY = layer.scale
                                        rotationZ = layer.rotationDegrees
                                    }
                                    .shadow(if (isSelected) 12.dp else 4.dp, RoundedCornerShape(4.dp))
                                    .then(
                                        if (isSelected && !isSelectingRegion) {
                                            Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(6.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .pointerInput(layer.id, isSelectingRegion) {
                                        if (isSelectingRegion) return@pointerInput
                                        detectTapGestures(
                                            onTap = { activeLayerId = layer.id }
                                        )
                                    }
                                    .pointerInput(layer.id, isSelectingRegion, canvasPxW, canvasPxH) {
                                        if (isSelectingRegion) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = {
                                                activeLayerId = layer.id
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                placedLayers = placedLayers.map { item ->
                                                    if (item.id == layer.id) {
                                                        item.copy(
                                                            centerXFraction = (item.centerXFraction + dragAmount.x / canvasPxW)
                                                                .coerceIn(0.05f, 0.95f),
                                                            centerYFraction = (item.centerYFraction + dragAmount.y / canvasPxH)
                                                                .coerceIn(0.05f, 0.95f)
                                                        )
                                                    } else item
                                                }
                                            }
                                        )
                                    }
                                    .testTag("placed_cutout_${layer.id}")
                            ) {
                                Image(
                                    bitmap = layer.sticker.bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // Active Selection Path Drawing Overlay
                        if (isSelectingRegion && activeDragPoints.size >= 2) {
                            val primaryColor = MaterialTheme.colorScheme.primary
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val pts = activeDragPoints.map {
                                    Offset(it.x * size.width, it.y * size.height)
                                }
                                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                                val stroke = Stroke(
                                    width = 6f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = dashEffect
                                )

                                when (shapeMode) {
                                    CutoutShapeMode.LASSO -> {
                                        val p = Path().apply {
                                            moveTo(pts.first().x, pts.first().y)
                                            for (i in 1 until pts.size) {
                                                lineTo(pts[i].x, pts[i].y)
                                            }
                                        }
                                        drawPath(p, color = Color.White, style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                        drawPath(p, color = primaryColor, style = stroke)
                                    }
                                    CutoutShapeMode.RECTANGLE -> {
                                        val left = min(pts.first().x, pts.last().x)
                                        val top = min(pts.first().y, pts.last().y)
                                        val w = max(pts.first().x, pts.last().x) - left
                                        val h = max(pts.first().y, pts.last().y) - top
                                        drawRect(
                                            color = primaryColor.copy(alpha = 0.16f),
                                            topLeft = Offset(left, top),
                                            size = Size(w, h)
                                        )
                                        drawRect(
                                            color = Color.White,
                                            topLeft = Offset(left, top),
                                            size = Size(w, h),
                                            style = Stroke(width = 6f)
                                        )
                                        drawRect(
                                            color = primaryColor,
                                            topLeft = Offset(left, top),
                                            size = Size(w, h),
                                            style = stroke
                                        )
                                    }
                                    CutoutShapeMode.CIRCLE -> {
                                        val left = min(pts.first().x, pts.last().x)
                                        val top = min(pts.first().y, pts.last().y)
                                        val w = max(pts.first().x, pts.last().x) - left
                                        val h = max(pts.first().y, pts.last().y) - top
                                        drawOval(
                                            color = primaryColor.copy(alpha = 0.16f),
                                            topLeft = Offset(left, top),
                                            size = Size(w, h)
                                        )
                                        drawOval(
                                            color = Color.White,
                                            topLeft = Offset(left, top),
                                            size = Size(w, h),
                                            style = Stroke(width = 6f)
                                        )
                                        drawOval(
                                            color = primaryColor,
                                            topLeft = Offset(left, top),
                                            size = Size(w, h),
                                            style = stroke
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Studio Controls
            Surface(
                color = Color(0xFF16181F),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isSelectingRegion) {
                        Text(
                            text = stringResource(R.string.cutout_drag_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = shapeMode == CutoutShapeMode.LASSO,
                                onClick = { shapeMode = CutoutShapeMode.LASSO },
                                label = { Text(stringResource(R.string.cutout_shape_lasso)) },
                                leadingIcon = { Icon(Icons.Filled.Gesture, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("cutout_mode_lasso")
                            )
                            FilterChip(
                                selected = shapeMode == CutoutShapeMode.RECTANGLE,
                                onClick = { shapeMode = CutoutShapeMode.RECTANGLE },
                                label = { Text(stringResource(R.string.cutout_shape_rect)) },
                                leadingIcon = { Icon(Icons.Filled.CheckBoxOutlineBlank, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("cutout_mode_rect")
                            )
                            FilterChip(
                                selected = shapeMode == CutoutShapeMode.CIRCLE,
                                onClick = { shapeMode = CutoutShapeMode.CIRCLE },
                                label = { Text(stringResource(R.string.cutout_shape_circle)) },
                                leadingIcon = { Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("cutout_mode_circle")
                            )
                        }
                    } else if (activeLayer != null) {
                        Text(
                            text = stringResource(R.string.cutout_move_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )

                        // Size & Rotation controls for active cutout
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.cutout_size),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Slider(
                                value = activeLayer.scale,
                                onValueChange = { newScale ->
                                    placedLayers = placedLayers.map {
                                        if (it.id == activeLayer.id) it.copy(scale = newScale) else it
                                    }
                                },
                                valueRange = 0.4f..2.5f,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = stringResource(R.string.cutout_rotate),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Slider(
                                value = activeLayer.rotationDegrees,
                                onValueChange = { newRot ->
                                    placedLayers = placedLayers.map {
                                        if (it.id == activeLayer.id) it.copy(rotationDegrees = newRot) else it
                                    }
                                },
                                valueRange = -180f..180f,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Action Buttons: Cut New, Copy, Paste on Other Photo, Duplicate, Delete Layer
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                OutlinedButton(
                                    onClick = { isSelectingRegion = true },
                                    modifier = Modifier.testTag("cutout_new_selection_btn")
                                ) {
                                    Icon(Icons.Filled.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.cutout_select_another))
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = { onCopyCutout(activeLayer.sticker) },
                                    modifier = Modifier.testTag("cutout_copy_btn")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.cutout_copy))
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = { showTargetPhotoPicker = true },
                                    modifier = Modifier.testTag("cutout_paste_other_btn")
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.cutout_paste_on_photo))
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        val dup = activeLayer.copy(
                                            id = java.util.UUID.randomUUID().toString(),
                                            centerXFraction = (activeLayer.centerXFraction + 0.08f).coerceAtMost(0.88f),
                                            centerYFraction = (activeLayer.centerYFraction + 0.08f).coerceAtMost(0.88f)
                                        )
                                        placedLayers = placedLayers + dup
                                        activeLayerId = dup.id
                                    },
                                    modifier = Modifier.testTag("cutout_duplicate_btn")
                                ) {
                                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.cutout_duplicate))
                                }
                            }
                            item {
                                IconButton(
                                    onClick = {
                                        placedLayers = placedLayers.filterNot { it.id == activeLayer.id }
                                        activeLayerId = placedLayers.lastOrNull()?.id
                                        if (placedLayers.isEmpty()) isSelectingRegion = true
                                    },
                                    modifier = Modifier.testTag("cutout_remove_layer_btn")
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = Color(0xFFFF8A8A)
                                    )
                                }
                            }
                        }
                    }

                    // Saved Cutouts Tray (tap any copied cutout to paste it on current photo!)
                    if (cutoutTray.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.cutout_tray_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(cutoutTray, key = { it.id }) { sticker ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.12f),
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val pasted = PlacedCutoutLayer(sticker = sticker)
                                                placedLayers = placedLayers + pasted
                                                activeLayerId = pasted.id
                                                isSelectingRegion = false
                                            }
                                            .testTag("cutout_tray_item_${sticker.id}")
                                    ) {
                                        Image(
                                            bitmap = sticker.bitmap.asImageBitmap(),
                                            contentDescription = stringResource(R.string.cutout_tray_label),
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(4.dp)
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

    // Pick another background photo to paste the cutout onto
    if (showTargetPhotoPicker) {
        ModalBottomSheet(onDismissRequest = { showTargetPhotoPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(R.string.cutout_pick_target_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(320.dp)
                ) {
                    items(allPhotos, key = { it.id }) { target ->
                        AsyncImage(
                            model = target.uriString,
                            contentDescription = target.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    currentTargetPhoto = target
                                    showTargetPhotoPicker = false
                                    isSelectingRegion = false
                                }
                                .testTag("cutout_target_photo_${target.id}")
                        )
                    }
                }
            }
        }
    }
}
