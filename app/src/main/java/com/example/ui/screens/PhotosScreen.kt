package com.example.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PhotoEntity
import com.example.data.local.StoryEntity
import com.example.ui.components.EmptyGalleryState
import com.example.ui.components.PhotoGridItem
import com.example.ui.theme.LocalCustomBgImageActive
import com.example.ui.viewmodel.PhotoFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotosScreen(
    photos: List<PhotoEntity>,
    allPhotos: List<PhotoEntity>,
    stories: List<StoryEntity>,
    selectedIds: Set<Long>,
    searchQuery: String,
    activeFilter: PhotoFilter,
    gridColumns: Int,
    trashCount: Int,
    isProcessing: Boolean,
    onPhotoClick: (index: Int, photo: PhotoEntity) -> Unit,
    onEditPhoto: (photoId: Long) -> Unit,
    onCutoutPhoto: (photoId: Long) -> Unit,
    onCreateStoryFromSelection: (List<Long>) -> Unit,
    onCreatePdfFromSelection: (List<Long>) -> Unit,
    onCreateCollageFromSelection: (List<Long>) -> Unit,
    onCreateNewStory: () -> Unit,
    onOpenPdfCreator: () -> Unit,
    onOpenCollageStudio: () -> Unit,
    onOpenStory: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onFilterChange: (PhotoFilter) -> Unit,
    onCycleGridColumns: () -> Unit,
    onImportPhotosClick: () -> Unit,
    onFavoriteSelection: () -> Unit,
    onAddSelectionToAlbum: () -> Unit,
    onMoveSelectionToSecure: () -> Unit,
    onTrashSelection: () -> Unit,
    onOpenSecureFolder: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenBackgroundSettings: () -> Unit,
    onCreateNewPage: () -> Unit,
    onOpenPagesList: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onOpenPhotoWidget: () -> Unit,
    onStartSlideshow: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSelectionMode = selectedIds.isNotEmpty()
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showEditPickerSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isSelectionMode) {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.selected_count, selectedIds.size),
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onClearSelection,
                            modifier = Modifier.testTag("clear_selection_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close_selection))
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onSelectAll,
                            modifier = Modifier.testTag("select_all_button")
                        ) {
                            Icon(Icons.Filled.SelectAll, contentDescription = stringResource(R.string.action_select_all))
                        }
                        IconButton(
                            onClick = onFavoriteSelection,
                            modifier = Modifier.testTag("selection_favorite_button")
                        ) {
                            Icon(Icons.Filled.FavoriteBorder, contentDescription = stringResource(R.string.action_favorite))
                        }
                        IconButton(
                            onClick = onAddSelectionToAlbum,
                            modifier = Modifier.testTag("selection_add_album_button")
                        ) {
                            Icon(Icons.Filled.CreateNewFolder, contentDescription = stringResource(R.string.action_add_to_album))
                        }
                        IconButton(
                            onClick = onMoveSelectionToSecure,
                            modifier = Modifier.testTag("selection_secure_button")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.action_move_to_secure))
                        }
                        IconButton(
                            onClick = onTrashSelection,
                            modifier = Modifier.testTag("selection_trash_button")
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            } else {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.brand_title),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (photos.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${photos.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        if (photos.isNotEmpty()) {
                            IconButton(
                                onClick = onOpenPdfCreator,
                                modifier = Modifier.testTag("photos_quick_pdf_button")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = stringResource(R.string.pdf_creator_title))
                            }
                            IconButton(
                                onClick = { showEditPickerSheet = true },
                                modifier = Modifier.testTag("photos_quick_edit_button")
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = stringResource(R.string.editor_title))
                            }
                        }
                        IconButton(
                            onClick = onOpenSecureFolder,
                            modifier = Modifier.testTag("photos_secure_folder_button")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.secure_folder_title))
                        }
                        IconButton(
                            onClick = onCycleGridColumns,
                            modifier = Modifier.testTag("toggle_grid_button")
                        ) {
                            Icon(Icons.Filled.GridView, contentDescription = stringResource(R.string.action_grid_columns))
                        }
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("photos_overflow_button")
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more_options))
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                if (photos.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.collage_studio_title)) },
                                        leadingIcon = { Icon(Icons.Filled.AutoAwesomeMosaic, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onOpenCollageStudio()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.pdf_creator_title)) },
                                        leadingIcon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onOpenPdfCreator()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.story_create_action)) },
                                        leadingIcon = { Icon(Icons.Filled.AutoStories, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onCreateNewStory()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.editor_title)) },
                                        leadingIcon = { Icon(Icons.Filled.AutoFixHigh, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showEditPickerSheet = true
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.secure_folder_title)) },
                                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenSecureFolder()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_slideshow)) },
                                    leadingIcon = { Icon(Icons.Filled.Slideshow, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onStartSlideshow()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(stringResource(R.string.menu_trash))
                                            if (trashCount > 0) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Badge { Text("$trashCount") }
                                            }
                                        }
                                    },
                                    leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenTrash()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.video_player_title)) },
                                    leadingIcon = { Icon(Icons.Filled.VideoLibrary, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenVideos()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.music_player_title)) },
                                    leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenMusicPlayer()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.photo_widget_studio_title)) },
                                    leadingIcon = { Icon(Icons.Filled.Widgets, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenPhotoWidget()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.page_create_new)) },
                                    leadingIcon = { Icon(Icons.Filled.NoteAdd, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onCreateNewPage()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.pages_list_title)) },
                                    leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenPagesList()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_customize_background)) },
                                    leadingIcon = { Icon(Icons.Filled.Palette, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenBackgroundSettings()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_toggle_theme)) },
                                    leadingIcon = { Icon(Icons.Filled.DarkMode, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onToggleTheme()
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(
                            alpha = if (LocalCustomBgImageActive.current) 0.42f else 1f
                        )
                    )
                )
            }

            if (isProcessing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("photos_quick_chips_row")
            ) {
                val filterItems = listOf(
                    PhotoFilter.ALL to R.string.filter_all,
                    PhotoFilter.FAVORITES to R.string.filter_favorites,
                    PhotoFilter.IMPORTED to R.string.filter_imported
                )
                items(filterItems, key = { it.first.name }) { (filter, labelRes) ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(stringResource(labelRes)) },
                        leadingIcon = if (filter == PhotoFilter.FAVORITES && activeFilter == filter) {
                            { Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                    )
                }
                item(key = "collage_chip") {
                    AssistChip(
                        onClick = onOpenCollageStudio,
                        label = { Text(stringResource(R.string.label_collage_short)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesomeMosaic,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("photos_collage_chip")
                    )
                }
                item(key = "videos_chip") {
                    AssistChip(
                        onClick = onOpenVideos,
                        label = { Text(stringResource(R.string.video_chip_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.VideoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("photos_videos_chip")
                    )
                }
                item(key = "music_chip") {
                    AssistChip(
                        onClick = onOpenMusicPlayer,
                        label = { Text(stringResource(R.string.music_chip_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("photos_music_chip")
                    )
                }
                item(key = "photo_widget_chip") {
                    AssistChip(
                        onClick = onOpenPhotoWidget,
                        label = { Text(stringResource(R.string.label_widget_short)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Widgets,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("photos_widget_chip")
                    )
                }
                item(key = "new_page_chip") {
                    AssistChip(
                        onClick = onCreateNewPage,
                        label = { Text(stringResource(R.string.page_create_new)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.NoteAdd,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("photos_new_page_chip")
                    )
                }
                item(key = "pages_list_chip") {
                    AssistChip(
                        onClick = onOpenPagesList,
                        label = { Text(stringResource(R.string.pages_list_title)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("photos_pages_chip")
                    )
                }
                item(key = "bg_customize_chip") {
                    AssistChip(
                        onClick = onOpenBackgroundSettings,
                        label = { Text(stringResource(R.string.bg_chip_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("photos_bg_chip")
                    )
                }
            }

            if (!isSelectionMode && (allPhotos.isNotEmpty() || stories.isNotEmpty())) {
                val photoById = remember(allPhotos) { allPhotos.associateBy { it.id } }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "new_story") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(66.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onCreateNewStory)
                                .padding(vertical = 2.dp)
                                .testTag("photos_new_story_button")
                        ) {
                            Box(modifier = Modifier.size(56.dp)) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoStories,
                                            contentDescription = stringResource(R.string.story_new_button),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(20.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.story_new_button),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    items(stories, key = { it.id }) { story ->
                        val coverUri = story.photoIds.firstNotNullOfOrNull { photoById[it]?.uriString }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(66.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenStory(story.id) }
                                .padding(vertical = 2.dp)
                                .testTag("story_bubble_${story.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .border(
                                        width = 2.2.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.tertiary
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                                    .padding(3.5.dp)
                            ) {
                                if (coverUri != null) {
                                    AsyncImage(
                                        model = coverUri,
                                        contentDescription = story.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoStories,
                                            contentDescription = story.title,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                if (story.songTitle.isNotBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.MusicNote,
                                                contentDescription = story.songTitle,
                                                tint = MaterialTheme.colorScheme.onTertiary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = story.title,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (photos.isEmpty()) {
                val isFiltered = searchQuery.isNotBlank() || activeFilter != PhotoFilter.ALL
                EmptyGalleryState(
                    icon = Icons.Outlined.PhotoLibrary,
                    title = stringResource(
                        if (isFiltered) R.string.empty_search_title else R.string.empty_photos_title
                    ),
                    subtitle = stringResource(
                        if (isFiltered) R.string.empty_search_subtitle else R.string.empty_photos_subtitle
                    ),
                    actionLabel = if (isFiltered) null else stringResource(R.string.action_import_photos),
                    onActionClick = if (isFiltered) null else onImportPhotosClick
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 6.dp,
                        bottom = 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = photos,
                        key = { _, item -> item.id }
                    ) { index, photo ->
                        PhotoGridItem(
                            photo = photo,
                            isSelectionMode = isSelectionMode,
                            isSelected = photo.id in selectedIds,
                            onClick = {
                                if (isSelectionMode) {
                                    onToggleSelection(photo.id)
                                } else {
                                    onPhotoClick(index, photo)
                                }
                            },
                            onLongClick = { onToggleSelection(photo.id) }
                        )
                    }
                }
            }
        }

        if (!isSelectionMode) {
            FloatingActionButton(
                onClick = onImportPhotosClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("import_photos_fab")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = stringResource(R.string.action_import_photos)
                )
            }
        } else {
            val orderedSelected = remember(photos, selectedIds) {
                photos.filter { it.id in selectedIds }.map { it.id }
            }
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectionDockAction(
                        icon = Icons.Filled.AutoAwesomeMosaic,
                        label = stringResource(R.string.label_collage_short),
                        onClick = {
                            onClearSelection()
                            onCreateCollageFromSelection(orderedSelected)
                        },
                        modifier = Modifier.testTag("selection_collage_button")
                    )
                    SelectionDockAction(
                        icon = Icons.Filled.PictureAsPdf,
                        label = stringResource(R.string.label_pdf_short),
                        onClick = {
                            onClearSelection()
                            onCreatePdfFromSelection(orderedSelected)
                        },
                        modifier = Modifier.testTag("selection_pdf_button")
                    )
                    SelectionDockAction(
                        icon = Icons.Filled.AutoStories,
                        label = stringResource(R.string.label_story_short),
                        onClick = {
                            onClearSelection()
                            onCreateStoryFromSelection(orderedSelected)
                        },
                        modifier = Modifier.testTag("selection_create_story_button")
                    )
                    if (selectedIds.size == 1) {
                        SelectionDockAction(
                            icon = Icons.Filled.ContentCut,
                            label = stringResource(R.string.label_cutout_short),
                            onClick = {
                                val targetId = selectedIds.first()
                                onClearSelection()
                                onCutoutPhoto(targetId)
                            },
                            modifier = Modifier.testTag("selection_cutout_button")
                        )
                        SelectionDockAction(
                            icon = Icons.Filled.Edit,
                            label = stringResource(R.string.action_edit),
                            onClick = {
                                val targetId = selectedIds.first()
                                onClearSelection()
                                onEditPhoto(targetId)
                            },
                            modifier = Modifier.testTag("selection_edit_button")
                        )
                    }
                }
            }
        }
    }

    if (showEditPickerSheet) {
        ModalBottomSheet(onDismissRequest = { showEditPickerSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_pick_photo_to_edit),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(320.dp)
                ) {
                    items(photos, key = { it.id }) { photo ->
                        AsyncImage(
                            model = photo.uriString,
                            contentDescription = photo.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showEditPickerSheet = false
                                    onEditPhoto(photo.id)
                                }
                                .testTag("edit_picker_item_${photo.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionDockAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
