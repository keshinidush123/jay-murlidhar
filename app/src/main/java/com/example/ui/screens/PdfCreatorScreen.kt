package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.ui.util.PdfGenerationResult
import com.example.ui.util.PdfGeneratorUtils
import com.example.ui.util.PdfMargin
import com.example.ui.util.PdfOrientation
import com.example.ui.util.PdfPageSize
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfCreatorScreen(
    allPhotos: List<PhotoEntity>,
    initialSelectedIds: List<Long>,
    isProcessing: Boolean,
    onGeneratePdf: (
        photoUris: List<String>,
        fileName: String,
        pageSize: PdfPageSize,
        orientation: PdfOrientation,
        margin: PdfMargin,
        onResult: (PdfGenerationResult?) -> Unit
    ) -> Unit,
    onExportPdfToUri: (File, Uri) -> Unit,
    onSharePdf: (File) -> Unit,
    onOpenPdf: (File) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var fileName by remember { mutableStateOf("") }
    val selectedOrder = remember(initialSelectedIds) {
        mutableStateListOf<Long>().apply {
            val validIds = allPhotos.map { it.id }.toSet()
            initialSelectedIds.filter { it in validIds }.distinct().forEach { add(it) }
        }
    }
    var pageSize by remember { mutableStateOf(PdfPageSize.A4) }
    var orientation by remember { mutableStateOf(PdfOrientation.AUTO) }
    var margin by remember { mutableStateOf(PdfMargin.SMALL) }

    var generatedResult by remember { mutableStateOf<PdfGenerationResult?>(null) }
    var previewPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isRenderingPreview by remember { mutableStateOf(false) }

    LaunchedEffect(generatedResult?.file?.absolutePath) {
        val file = generatedResult?.file
        if (file != null) {
            isRenderingPreview = true
            previewPages = PdfGeneratorUtils.renderPdfPreviewPages(file, maxPages = 12)
            isRenderingPreview = false
        } else {
            previewPages = emptyList()
        }
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        val file = generatedResult?.file
        if (destUri != null && file != null) {
            onExportPdfToUri(file, destUri)
        }
    }

    BackHandler {
        if (generatedResult != null) {
            generatedResult = null
        } else {
            onBack()
        }
    }

    val photoById = remember(allPhotos) { allPhotos.associateBy { it.id } }
    val selectedPhotoEntities = remember(selectedOrder.toList(), photoById) {
        selectedOrder.mapNotNull { photoById[it] }
    }
    val photoRows = remember(allPhotos) { allPhotos.chunked(3) }

    val defaultFileName = stringResource(R.string.pdf_default_filename)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (generatedResult == null) R.string.pdf_creator_title else R.string.pdf_preview_title
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (generatedResult != null) {
                                generatedResult = null
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("pdf_creator_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (generatedResult != null) {
                        TextButton(
                            onClick = { generatedResult = null },
                            modifier = Modifier.testTag("pdf_edit_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.pdf_edit_options))
                        }
                    } else if (allPhotos.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                if (selectedOrder.size == allPhotos.size) {
                                    selectedOrder.clear()
                                } else {
                                    selectedOrder.clear()
                                    selectedOrder.addAll(allPhotos.map { it.id })
                                }
                            },
                            modifier = Modifier.testTag("pdf_toggle_select_all_button")
                        ) {
                            Text(
                                text = stringResource(
                                    if (selectedOrder.size == allPhotos.size) R.string.action_close_selection
                                    else R.string.action_select_all
                                )
                            )
                        }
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
                val activeResult = generatedResult
                if (activeResult == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = {
                                val uris = selectedPhotoEntities.map { it.uriString }
                                val chosenName = fileName.trim().ifBlank { defaultFileName }
                                onGeneratePdf(uris, chosenName, pageSize, orientation, margin) { res ->
                                    if (res != null) {
                                        generatedResult = res
                                    }
                                }
                            },
                            enabled = selectedPhotoEntities.isNotEmpty() && !isProcessing,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("pdf_generate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.pdf_generate_action,
                                    selectedPhotoEntities.size
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val suggested = (fileName.trim().ifBlank { defaultFileName })
                                    .removeSuffix(".pdf") + ".pdf"
                                createDocLauncher.launch(suggested)
                            },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pdf_save_device_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.pdf_save_to_device))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSharePdf(activeResult.file) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("pdf_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_share))
                            }

                            OutlinedButton(
                                onClick = { onOpenPdf(activeResult.file) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("pdf_open_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.pdf_open_external))
                            }
                        }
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
            if (isProcessing || isRenderingPreview) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            val activeResult = generatedResult
            if (activeResult == null) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // 1. PDF File Name
                    item {
                        OutlinedTextField(
                            value = fileName,
                            onValueChange = { fileName = it },
                            label = { Text(stringResource(R.string.pdf_filename_label)) },
                            placeholder = { Text(defaultFileName) },
                            suffix = { Text(".pdf") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_filename_input")
                        )
                    }

                    // 2. Selected Page Sequence Preview
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (selectedPhotoEntities.isNotEmpty()) {
                                    stringResource(R.string.pdf_selected_pages_hint, selectedPhotoEntities.size)
                                } else {
                                    stringResource(R.string.pdf_pick_photos_hint)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedPhotoEntities.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

                    // 3. Page Size, Orientation & Margin Options
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.pdf_page_size_label),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val sizes = listOf(
                                    PdfPageSize.A4 to R.string.pdf_size_a4,
                                    PdfPageSize.LETTER to R.string.pdf_size_letter,
                                    PdfPageSize.FIT_IMAGE to R.string.pdf_size_fit
                                )
                                sizes.forEach { (sz, resId) ->
                                    FilterChip(
                                        selected = pageSize == sz,
                                        onClick = { pageSize = sz },
                                        label = { Text(stringResource(resId)) },
                                        modifier = Modifier.testTag("pdf_size_${sz.name.lowercase()}")
                                    )
                                }
                            }

                            if (pageSize != PdfPageSize.FIT_IMAGE) {
                                Text(
                                    text = stringResource(R.string.pdf_orientation_label),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val orientations = listOf(
                                        PdfOrientation.AUTO to R.string.pdf_orient_auto,
                                        PdfOrientation.PORTRAIT to R.string.pdf_orient_portrait,
                                        PdfOrientation.LANDSCAPE to R.string.pdf_orient_landscape
                                    )
                                    orientations.forEach { (ori, resId) ->
                                        FilterChip(
                                            selected = orientation == ori,
                                            onClick = { orientation = ori },
                                            label = { Text(stringResource(resId)) },
                                            modifier = Modifier.testTag("pdf_orient_${ori.name.lowercase()}")
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.pdf_margin_label),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val margins = listOf(
                                        PdfMargin.NONE to R.string.pdf_margin_none,
                                        PdfMargin.SMALL to R.string.pdf_margin_small,
                                        PdfMargin.MEDIUM to R.string.pdf_margin_medium
                                    )
                                    margins.forEach { (m, resId) ->
                                        FilterChip(
                                            selected = margin == m,
                                            onClick = { margin = m },
                                            label = { Text(stringResource(resId)) },
                                            modifier = Modifier.testTag("pdf_margin_${m.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Photo Picker Grid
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
                                            .testTag("pdf_photo_pick_${photo.id}")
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
            } else {
                // In-app PDF Preview mode
                val formattedSize = remember(activeResult.sizeBytes) {
                    Formatter.formatShortFileSize(context, activeResult.sizeBytes)
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = (fileName.trim().ifBlank { defaultFileName }) + ".pdf",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.pdf_summary_stats,
                                            activeResult.pageCount,
                                            formattedSize
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(previewPages) { idx, pageBitmap ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                shadowElevation = 4.dp,
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Image(
                                    bitmap = pageBitmap.asImageBitmap(),
                                    contentDescription = stringResource(
                                        R.string.pdf_page_label,
                                        idx + 1,
                                        activeResult.pageCount
                                    ),
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.pdf_page_label,
                                    idx + 1,
                                    activeResult.pageCount
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
