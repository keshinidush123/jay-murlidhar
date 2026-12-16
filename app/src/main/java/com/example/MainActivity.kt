package com.example

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.example.data.local.PhotoEntity
import com.example.data.local.VideoEntity
import com.example.media.SoundPlaybackService
import com.example.ui.components.AddToAlbumSheet
import com.example.ui.components.SoundMiniPlayerWidget
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.BackgroundSettingsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.MusicPlayerScreen
import com.example.ui.screens.PageEditorScreen
import com.example.ui.screens.PagesListScreen
import com.example.ui.screens.PdfCreatorScreen
import com.example.ui.screens.PhotoCollageScreen
import com.example.ui.screens.PhotoCutoutScreen
import com.example.ui.screens.PhotoEditorScreen
import com.example.ui.screens.PhotoViewerScreen
import com.example.ui.screens.PhotoWidgetScreen
import com.example.ui.screens.PhotosScreen
import com.example.ui.screens.SecureFolderScreen
import com.example.ui.screens.StoryCreatorScreen
import com.example.ui.screens.StoryPlayerScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.LuminaGalleryTheme
import com.example.ui.viewmodel.GalleryViewModel
import com.example.widget.PhotoWidgetProvider

private const val ROUTE_PHOTOS = "photos"
private const val ROUTE_ALBUMS = "albums"
private const val ROUTE_FAVORITES = "favorites"
private const val ROUTE_SECURE_FOLDER = "secure_folder"
private const val ROUTE_TRASH = "trash"
private const val ROUTE_ALBUM_DETAIL = "album_detail/{albumId}"
private const val ROUTE_VIEWER = "viewer/{source}/{sourceId}/{startIndex}/{autoPlay}"
private const val ROUTE_EDITOR = "editor/{photoId}"
private const val ROUTE_CUTOUT = "cutout/{photoId}"
private const val ROUTE_STORY_CREATOR = "story_creator?photoIds={photoIds}"
private const val ROUTE_STORY_PLAYER = "story_player/{storyId}"
private const val ROUTE_PDF_CREATOR = "pdf_creator?photoIds={photoIds}"
private const val ROUTE_BACKGROUND_SETTINGS = "background_settings"
private const val ROUTE_PAGES_LIST = "pages_list"
private const val ROUTE_PAGE_EDITOR = "page_editor/{pageId}"
private const val ROUTE_VIDEOS = "videos"
private const val ROUTE_VIDEO_PLAYER = "video_player/{videoId}"
private const val ROUTE_MUSIC_PLAYER = "music_player"
private const val ROUTE_PHOTO_WIDGET = "photo_widget?photoId={photoId}"
private const val ROUTE_COLLAGE = "collage?photoIds={photoIds}"

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    private var pendingWidgetRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingWidgetRoute = extractDeepLinkRoute(intent)
        enableEdgeToEdge()
        setContent {
            LuminaGalleryRoot(
                pendingDeepLinkRoute = pendingWidgetRoute,
                onDeepLinkConsumed = { pendingWidgetRoute = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLinkRoute(intent)?.let { route ->
            pendingWidgetRoute = route
        }
    }

    private fun extractDeepLinkRoute(intent: Intent?): String? {
        if (intent?.getBooleanExtra(PhotoWidgetProvider.EXTRA_OPEN_PHOTO_WIDGET, false) == true) {
            return "photo_widget?photoId=0"
        }
        return when (intent?.getStringExtra(SoundPlaybackService.EXTRA_OPEN_ROUTE)) {
            SoundPlaybackService.ROUTE_ARG_MUSIC_PLAYER -> ROUTE_MUSIC_PLAYER
            else -> null
        }
    }
}

@Composable
fun LuminaGalleryRoot(
    viewModel: GalleryViewModel = viewModel(),
    pendingDeepLinkRoute: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val systemDark = isSystemInDarkTheme()
    val darkOverride by viewModel.darkThemeOverride.collectAsStateWithLifecycle()
    val appearanceSettings by viewModel.appearanceSettings.collectAsStateWithLifecycle()
    val isDark = darkOverride ?: systemDark

    LuminaGalleryTheme(
        darkTheme = isDark,
        customBgColorArgb = appearanceSettings.customBgColorArgb,
        hasCustomBgImage = appearanceSettings.bgImageUri.isNotBlank()
    ) {
        LuminaGalleryApp(
            viewModel = viewModel,
            isDark = isDark,
            pendingDeepLinkRoute = pendingDeepLinkRoute,
            onDeepLinkConsumed = onDeepLinkConsumed
        )
    }
}

@Composable
private fun LuminaGalleryApp(
    viewModel: GalleryViewModel,
    isDark: Boolean,
    pendingDeepLinkRoute: String?,
    onDeepLinkConsumed: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val allActivePhotos by viewModel.allActivePhotos.collectAsStateWithLifecycle()
    val filteredPhotos by viewModel.filteredPhotos.collectAsStateWithLifecycle()
    val favoritePhotos by viewModel.favoritePhotos.collectAsStateWithLifecycle()
    val filteredFavoritePhotos by viewModel.filteredFavoritePhotos.collectAsStateWithLifecycle()
    val lockedPhotos by viewModel.lockedPhotos.collectAsStateWithLifecycle()
    val trashedPhotos by viewModel.trashedPhotos.collectAsStateWithLifecycle()
    val albumsWithPhotos by viewModel.albumsWithPhotos.collectAsStateWithLifecycle()
    val filteredAlbumsWithPhotos by viewModel.filteredAlbumsWithPhotos.collectAsStateWithLifecycle()

    val selectedIds by viewModel.selectedPhotoIds.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeFilter by viewModel.activeFilter.collectAsStateWithLifecycle()
    val gridColumns by viewModel.gridColumns.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val hasVaultPin by viewModel.hasVaultPin.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
    val cutoutTray by viewModel.cutoutTray.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val builtInTracks by viewModel.builtInTracks.collectAsStateWithLifecycle()
    val appearanceSettings by viewModel.appearanceSettings.collectAsStateWithLifecycle()
    val notePages by viewModel.notePages.collectAsStateWithLifecycle()
    val videos by viewModel.videos.collectAsStateWithLifecycle()
    val musicTracks by viewModel.musicTracks.collectAsStateWithLifecycle()
    val soundState by viewModel.soundState.collectAsStateWithLifecycle()

    var showBatchAlbumSheet by remember { mutableStateOf(false) }
    var pendingVaultImport by remember { mutableStateOf(false) }
    var isSearchExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(pendingDeepLinkRoute) {
        if (pendingDeepLinkRoute != null) {
            navController.navigate(pendingDeepLinkRoute) {
                launchSingleTop = true
            }
            onDeepLinkConsumed()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.feedback.collect { msg ->
            val text = if (msg.formatArg != null) {
                context.getString(msg.resId, msg.formatArg)
            } else {
                context.getString(msg.resId)
            }
            snackbarHostState.showSnackbar(text)
        }
    }

    // Zero-permission Android Photo Picker (works completely offline)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        val toVault = pendingVaultImport
        pendingVaultImport = false
        if (uris.isNotEmpty()) {
            viewModel.importPickedUris(uris, intoSecureFolder = toVault)
        }
    }

    val launchPhotoPicker: (Boolean) -> Unit = { intoVault ->
        pendingVaultImport = intoVault
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val sharePhoto: (PhotoEntity) -> Unit = { photo ->
        viewModel.prepareShareUri(photo) { shareUri ->
            if (shareUri != null) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    putExtra(Intent.EXTRA_SUBJECT, photo.title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, context.getString(R.string.action_share))
                )
            }
        }
    }

    val shareVideo: (VideoEntity) -> Unit = { video ->
        viewModel.prepareShareVideoUri(video) { shareUri ->
            if (shareUri != null) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "video/*"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    putExtra(Intent.EXTRA_SUBJECT, video.title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, context.getString(R.string.action_share))
                )
            }
        }
    }

    val topDestinations = remember {
        listOf(
            TopLevelDestination(
                route = ROUTE_PHOTOS,
                labelRes = R.string.nav_photos,
                selectedIcon = Icons.Filled.PhotoLibrary,
                unselectedIcon = Icons.Outlined.PhotoLibrary,
                testTag = "nav_tab_photos"
            ),
            TopLevelDestination(
                route = ROUTE_ALBUMS,
                labelRes = R.string.nav_albums,
                selectedIcon = Icons.Filled.Collections,
                unselectedIcon = Icons.Outlined.Collections,
                testTag = "nav_tab_albums"
            ),
            TopLevelDestination(
                route = ROUTE_FAVORITES,
                labelRes = R.string.nav_favorites,
                selectedIcon = Icons.Filled.Favorite,
                unselectedIcon = Icons.Outlined.FavoriteBorder,
                testTag = "nav_tab_favorites"
            )
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in listOf(ROUTE_PHOTOS, ROUTE_ALBUMS, ROUTE_FAVORITES)
    val allowSoundWidgetOnRoute = currentRoute !in listOf(
        ROUTE_MUSIC_PLAYER,
        ROUTE_VIDEO_PLAYER,
        ROUTE_STORY_PLAYER,
        ROUTE_PAGE_EDITOR,
        ROUTE_EDITOR,
        ROUTE_CUTOUT,
        ROUTE_VIEWER
    )
    val showSoundWidget = soundState.currentTrack != null && allowSoundWidgetOnRoute && selectedIds.isEmpty()

    val navigateToTopLevel: (String) -> Unit = { route ->
        viewModel.clearSelection()
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val toggleSearchBar: () -> Unit = {
        val next = !isSearchExpanded
        isSearchExpanded = next
        if (!next) {
            viewModel.updateSearchQuery("")
        }
    }

    val openViewer: (source: String, sourceId: Long, index: Int, autoPlay: Boolean) -> Unit =
        { source, sourceId, index, autoPlay ->
            navController.navigate("viewer/$source/$sourceId/$index/$autoPlay")
        }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (appearanceSettings.bgImageUri.isNotBlank()) {
            AsyncImage(
                model = appearanceSettings.bgImageUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.background.copy(
                            alpha = appearanceSettings.bgOverlayAlpha
                        )
                    )
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !useNavRail && selectedIds.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Transparent)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SoundMiniPlayerWidget(
                            soundState = soundState,
                            visible = showSoundWidget,
                            onOpenPlayer = { navController.navigate(ROUTE_MUSIC_PLAYER) },
                            onTogglePlayPause = { viewModel.toggleMusicPlayPause() },
                            onPrevious = { viewModel.playPreviousTrack() },
                            onNext = { viewModel.playNextTrack() },
                            onDismiss = { viewModel.dismissSoundWidget() }
                        )

                        AnimatedVisibility(
                            visible = isSearchExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            BottomDockedSearchBar(
                                query = searchQuery,
                                onQueryChange = { viewModel.updateSearchQuery(it) },
                                onClose = {
                                    isSearchExpanded = false
                                    viewModel.updateSearchQuery("")
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Four separate rounded bottom buttons: Photo, Album, Favorite + round Search icon button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            topDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                SeparatedNavPillButton(
                                    label = stringResource(dest.labelRes),
                                    icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    selected = selected,
                                    onClick = { navigateToTopLevel(dest.route) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(dest.testTag)
                                )
                            }

                            SeparatedRoundSearchButton(
                                active = isSearchExpanded || searchQuery.isNotEmpty(),
                                onClick = toggleSearchBar,
                                modifier = Modifier.testTag("nav_tab_search")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        NavigationRailItem(
                            selected = isSearchExpanded || searchQuery.isNotEmpty(),
                            onClick = toggleSearchBar,
                            icon = {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSearchExpanded || searchQuery.isNotEmpty()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = stringResource(R.string.action_search),
                                            tint = if (isSearchExpanded || searchQuery.isNotEmpty()) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            },
                            label = { Text(stringResource(R.string.action_search)) },
                            modifier = Modifier.testTag("nav_tab_search")
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_PHOTOS
                        ) {
                            composable(ROUTE_PHOTOS) {
                                PhotosScreen(
                                    photos = filteredPhotos,
                                    allPhotos = allActivePhotos,
                                    stories = stories,
                                    selectedIds = selectedIds,
                                    searchQuery = searchQuery,
                                    activeFilter = activeFilter,
                                    gridColumns = if (useNavRail) (gridColumns + 1).coerceAtMost(5) else gridColumns,
                                    trashCount = trashedPhotos.size,
                                    isProcessing = isProcessing,
                                    onPhotoClick = { index, _ ->
                                        openViewer("filtered", 0L, index, false)
                                    },
                                    onEditPhoto = { photoId ->
                                        navController.navigate("editor/$photoId")
                                    },
                                    onCutoutPhoto = { photoId ->
                                        navController.navigate("cutout/$photoId")
                                    },
                                    onCreateStoryFromSelection = { ids ->
                                        navController.navigate("story_creator?photoIds=${ids.joinToString(",")}")
                                    },
                                    onCreatePdfFromSelection = { ids ->
                                        navController.navigate("pdf_creator?photoIds=${ids.joinToString(",")}")
                                    },
                                    onCreateCollageFromSelection = { ids ->
                                        navController.navigate("collage?photoIds=${ids.joinToString(",")}")
                                    },
                                    onCreateNewStory = {
                                        navController.navigate("story_creator?photoIds=")
                                    },
                                    onOpenPdfCreator = {
                                        navController.navigate("pdf_creator?photoIds=")
                                    },
                                    onOpenCollageStudio = {
                                        navController.navigate("collage?photoIds=")
                                    },
                                    onOpenStory = { storyId ->
                                        navController.navigate("story_player/$storyId")
                                    },
                                    onToggleSelection = { viewModel.toggleSelection(it) },
                                    onSelectAll = { viewModel.selectAll(filteredPhotos.map { it.id }) },
                                    onClearSelection = { viewModel.clearSelection() },
                                    onFilterChange = { viewModel.setFilter(it) },
                                    onCycleGridColumns = { viewModel.cycleGridColumns() },
                                    onImportPhotosClick = { launchPhotoPicker(false) },
                                    onFavoriteSelection = { viewModel.favoriteSelected(true) },
                                    onAddSelectionToAlbum = { showBatchAlbumSheet = true },
                                    onMoveSelectionToSecure = {
                                        viewModel.moveToSecureFolder(selectedIds.toList())
                                    },
                                    onTrashSelection = { viewModel.moveToTrash(selectedIds.toList()) },
                                    onOpenSecureFolder = { navController.navigate(ROUTE_SECURE_FOLDER) },
                                    onOpenTrash = { navController.navigate(ROUTE_TRASH) },
                                    onOpenBackgroundSettings = { navController.navigate(ROUTE_BACKGROUND_SETTINGS) },
                                    onCreateNewPage = { navController.navigate("page_editor/0") },
                                    onOpenPagesList = { navController.navigate(ROUTE_PAGES_LIST) },
                                    onOpenVideos = { navController.navigate(ROUTE_VIDEOS) },
                                    onOpenMusicPlayer = { navController.navigate(ROUTE_MUSIC_PLAYER) },
                                    onOpenPhotoWidget = { navController.navigate("photo_widget?photoId=0") },
                                    onStartSlideshow = {
                                        if (filteredPhotos.isNotEmpty()) {
                                            openViewer("filtered", 0L, 0, true)
                                        }
                                    },
                                    onToggleTheme = { viewModel.toggleDarkTheme(isDark) }
                                )
                            }

                            composable(ROUTE_ALBUMS) {
                                AlbumsScreen(
                                    allPhotos = allActivePhotos,
                                    favoritePhotos = favoritePhotos,
                                    albums = filteredAlbumsWithPhotos,
                                    pagesCount = notePages.size,
                                    videosCount = videos.size,
                                    musicCount = musicTracks.size,
                                    isMusicPlaying = soundState.isPlaying,
                                    onAllPhotosClick = { navigateToTopLevel(ROUTE_PHOTOS) },
                                    onFavoritesClick = { navigateToTopLevel(ROUTE_FAVORITES) },
                                    onSecureFolderClick = { navController.navigate(ROUTE_SECURE_FOLDER) },
                                    onOpenPagesList = { navController.navigate(ROUTE_PAGES_LIST) },
                                    onOpenVideos = { navController.navigate(ROUTE_VIDEOS) },
                                    onOpenMusicPlayer = { navController.navigate(ROUTE_MUSIC_PLAYER) },
                                    onOpenPhotoWidget = { navController.navigate("photo_widget?photoId=0") },
                                    onOpenCollageStudio = { navController.navigate("collage?photoIds=") },
                                    onOpenBackgroundSettings = { navController.navigate(ROUTE_BACKGROUND_SETTINGS) },
                                    onAlbumClick = { albumWithPhotos ->
                                        navController.navigate("album_detail/${albumWithPhotos.album.id}")
                                    },
                                    onCreateAlbum = { name -> viewModel.createAlbum(name) }
                                )
                            }

                            composable(ROUTE_FAVORITES) {
                                FavoritesScreen(
                                    favorites = filteredFavoritePhotos,
                                    onPhotoClick = { index ->
                                        openViewer("favorites", 0L, index, false)
                                    },
                                    onStartSlideshow = {
                                        if (filteredFavoritePhotos.isNotEmpty()) {
                                            openViewer("favorites", 0L, 0, true)
                                        }
                                    }
                                )
                            }

                            composable(ROUTE_SECURE_FOLDER) {
                                val leaveVault = {
                                    viewModel.lockVault()
                                    navController.popBackStack()
                                    Unit
                                }
                                BackHandler(onBack = leaveVault)
                                SecureFolderScreen(
                                    hasPin = hasVaultPin,
                                    isUnlocked = isVaultUnlocked,
                                    lockedPhotos = lockedPhotos,
                                    onBack = leaveVault,
                                    onSetupPin = { viewModel.setupVaultPin(it) },
                                    onVerifyPin = { viewModel.unlockVault(it) },
                                    onChangePin = { viewModel.changeVaultPin(it) },
                                    onLockNow = {
                                        viewModel.lockVault()
                                    },
                                    onPhotoClick = { index ->
                                        openViewer("locked", 0L, index, false)
                                    },
                                    onUnlockPhoto = { id ->
                                        viewModel.removeFromSecureFolder(listOf(id))
                                    },
                                    onTrashPhoto = { id ->
                                        viewModel.moveToTrash(listOf(id))
                                    },
                                    onImportToVault = { launchPhotoPicker(true) }
                                )
                            }

                            composable(ROUTE_TRASH) {
                                TrashScreen(
                                    trashedPhotos = trashedPhotos,
                                    onBack = { navController.popBackStack() },
                                    onRestore = { id -> viewModel.restoreFromTrash(listOf(id)) },
                                    onDeleteForever = { id -> viewModel.deletePermanently(listOf(id)) },
                                    onEmptyTrash = { viewModel.emptyTrash() }
                                )
                            }

                            composable(
                                route = ROUTE_ALBUM_DETAIL,
                                arguments = listOf(navArgument("albumId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val albumId = backStackEntry.arguments?.getLong("albumId") ?: 0L
                                val album by viewModel.observeAlbum(albumId).collectAsStateWithLifecycle(null)
                                val albumPhotos by viewModel.observePhotosInAlbum(albumId)
                                    .collectAsStateWithLifecycle(emptyList())

                                AlbumDetailScreen(
                                    album = album,
                                    photos = albumPhotos,
                                    onBack = { navController.popBackStack() },
                                    onPhotoClick = { index ->
                                        openViewer("album", albumId, index, false)
                                    },
                                    onStartSlideshow = {
                                        if (albumPhotos.isNotEmpty()) {
                                            openViewer("album", albumId, 0, true)
                                        }
                                    },
                                    onRenameAlbum = { newName -> viewModel.renameAlbum(albumId, newName) },
                                    onDeleteAlbum = {
                                        viewModel.deleteAlbum(albumId)
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable(
                                route = ROUTE_VIEWER,
                                arguments = listOf(
                                    navArgument("source") { type = NavType.StringType },
                                    navArgument("sourceId") { type = NavType.LongType },
                                    navArgument("startIndex") { type = NavType.IntType },
                                    navArgument("autoPlay") { type = NavType.BoolType }
                                )
                            ) { backStackEntry ->
                                val source = backStackEntry.arguments?.getString("source") ?: "filtered"
                                val sourceId = backStackEntry.arguments?.getLong("sourceId") ?: 0L
                                val startIndex = backStackEntry.arguments?.getInt("startIndex") ?: 0
                                val autoPlay = backStackEntry.arguments?.getBoolean("autoPlay") ?: false

                                val albumPhotos by viewModel.observePhotosInAlbum(sourceId)
                                    .collectAsStateWithLifecycle(emptyList())

                                val viewerPhotos = when (source) {
                                    "favorites" -> filteredFavoritePhotos
                                    "album" -> albumPhotos
                                    "locked" -> lockedPhotos
                                    else -> filteredPhotos
                                }

                                PhotoViewerScreen(
                                    photos = viewerPhotos,
                                    initialIndex = startIndex,
                                    autoPlaySlideshow = autoPlay,
                                    isSecureMode = source == "locked",
                                    albums = albumsWithPhotos,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onToggleLock = { photo ->
                                        if (source == "locked") {
                                            viewModel.removeFromSecureFolder(listOf(photo.id))
                                        } else {
                                            viewModel.moveToSecureFolder(listOf(photo.id))
                                        }
                                        if (viewerPhotos.size <= 1) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onShare = sharePhoto,
                                    onEdit = { photo -> navController.navigate("editor/${photo.id}") },
                                    onCutout = { photo -> navController.navigate("cutout/${photo.id}") },
                                    onMakePdf = { photo ->
                                        navController.navigate("pdf_creator?photoIds=${photo.id}")
                                    },
                                    onAddToWidget = { photo ->
                                        navController.navigate("photo_widget?photoId=${photo.id}")
                                    },
                                    onTrash = { photo ->
                                        viewModel.moveToTrash(listOf(photo.id))
                                        if (viewerPhotos.size <= 1) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onAddToAlbum = { albumId, albumName, photoId ->
                                        viewModel.addPhotosToAlbum(albumId, albumName, listOf(photoId))
                                    },
                                    onCreateAlbumAndAdd = { albumName, photoId ->
                                        viewModel.createAlbum(albumName, listOf(photoId))
                                    },
                                    onUpdateMetadata = { photoId, title, caption ->
                                        viewModel.updatePhotoMetadata(photoId, title, caption)
                                    }
                                )
                            }

                            composable(
                                route = ROUTE_EDITOR,
                                arguments = listOf(navArgument("photoId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val photoId = backStackEntry.arguments?.getLong("photoId") ?: 0L
                                val photo by viewModel.observePhoto(photoId).collectAsStateWithLifecycle(null)

                                PhotoEditorScreen(
                                    photo = photo,
                                    isSaving = isProcessing,
                                    onCancel = { navController.popBackStack() },
                                    onSaveCopy = { adjustments ->
                                        val target = photo ?: return@PhotoEditorScreen
                                        viewModel.saveEditedCopy(target, adjustments) {
                                            navController.popBackStack()
                                        }
                                    }
                                )
                            }

                            composable(
                                route = ROUTE_CUTOUT,
                                arguments = listOf(navArgument("photoId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val photoId = backStackEntry.arguments?.getLong("photoId") ?: 0L
                                val photo by viewModel.observePhoto(photoId).collectAsStateWithLifecycle(null)

                                PhotoCutoutScreen(
                                    initialPhoto = photo,
                                    allPhotos = allActivePhotos,
                                    cutoutTray = cutoutTray,
                                    isSaving = isProcessing,
                                    loadBitmap = { uri -> viewModel.loadBitmapForCutout(uri) },
                                    onCopyCutout = { sticker ->
                                        viewModel.addCutoutToTray(sticker, copyToSystemClipboard = true)
                                    },
                                    onSaveComposite = { targetPhoto, compositeBitmap ->
                                        viewModel.saveCompositeCutoutPhoto(targetPhoto, compositeBitmap) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onCancel = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = ROUTE_STORY_CREATOR,
                                arguments = listOf(
                                    navArgument("photoIds") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { backStackEntry ->
                                val csv = backStackEntry.arguments?.getString("photoIds").orEmpty()
                                val initialIds = remember(csv) {
                                    csv.split(",").mapNotNull { it.trim().toLongOrNull() }
                                }
                                StoryCreatorScreen(
                                    allPhotos = allActivePhotos,
                                    initialSelectedIds = initialIds,
                                    builtInTracks = builtInTracks,
                                    isSaving = isProcessing,
                                    onImportCustomSong = { uri, onImported ->
                                        viewModel.importCustomSong(uri, onImported)
                                    },
                                    onSaveStory = { title, photoIds, songTitle, songUriString, secondsPerSlide, transitionStyle ->
                                        viewModel.createStory(
                                            title = title,
                                            photoIds = photoIds,
                                            songTitle = songTitle,
                                            songUriString = songUriString,
                                            secondsPerSlide = secondsPerSlide,
                                            transitionStyle = transitionStyle
                                        ) { createdStoryId ->
                                            navController.navigate("story_player/$createdStoryId") {
                                                popUpTo(ROUTE_STORY_CREATOR) { inclusive = true }
                                            }
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = ROUTE_STORY_PLAYER,
                                arguments = listOf(navArgument("storyId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val storyId = backStackEntry.arguments?.getLong("storyId") ?: 0L
                                val story by viewModel.observeStory(storyId).collectAsStateWithLifecycle(null)

                                LaunchedEffect(story?.songUriString) {
                                    if (!story?.songUriString.isNullOrBlank()) {
                                        viewModel.pauseBackgroundSound()
                                    }
                                }

                                StoryPlayerScreen(
                                    story = story,
                                    allPhotos = allActivePhotos,
                                    onDeleteStory = { id -> viewModel.deleteStory(id) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = ROUTE_PDF_CREATOR,
                                arguments = listOf(
                                    navArgument("photoIds") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { backStackEntry ->
                                val csv = backStackEntry.arguments?.getString("photoIds").orEmpty()
                                val initialIds = remember(csv) {
                                    csv.split(",").mapNotNull { it.trim().toLongOrNull() }
                                }
                                PdfCreatorScreen(
                                    allPhotos = allActivePhotos,
                                    initialSelectedIds = initialIds,
                                    isProcessing = isProcessing,
                                    onGeneratePdf = { uris, fileName, pageSize, orientation, margin, onResult ->
                                        viewModel.generatePdf(
                                            photoUris = uris,
                                            fileName = fileName,
                                            pageSize = pageSize,
                                            orientation = orientation,
                                            margin = margin,
                                            onGenerated = onResult
                                        )
                                    },
                                    onExportPdfToUri = { file, destUri ->
                                        viewModel.exportPdfToDeviceUri(file, destUri)
                                    },
                                    onSharePdf = { file ->
                                        viewModel.prepareSharePdfUri(file) { shareUri ->
                                            if (shareUri != null) {
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "application/pdf"
                                                    putExtra(Intent.EXTRA_STREAM, shareUri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(
                                                    Intent.createChooser(intent, context.getString(R.string.action_share))
                                                )
                                            }
                                        }
                                    },
                                    onOpenPdf = { file ->
                                        viewModel.prepareSharePdfUri(file) { viewUri ->
                                            if (viewUri != null) {
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(viewUri, "application/pdf")
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                try {
                                                    context.startActivity(intent)
                                                } catch (_: ActivityNotFoundException) {
                                                    Toast.makeText(
                                                        context,
                                                        context.getString(R.string.msg_pdf_no_viewer),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(ROUTE_BACKGROUND_SETTINGS) {
                                BackgroundSettingsScreen(
                                    settings = appearanceSettings,
                                    allPhotos = allActivePhotos,
                                    isProcessing = isProcessing,
                                    onSetThemeOverride = { viewModel.setThemeOverride(it) },
                                    onSetBgColor = { viewModel.setCustomBackgroundColor(it) },
                                    onSelectGalleryBgImage = { viewModel.setBackgroundImageFromGallery(it) },
                                    onImportDeviceBgImage = { viewModel.importBackgroundWallpaper(it) },
                                    onClearBgImage = { viewModel.clearBackgroundImage() },
                                    onSetOverlayAlpha = { viewModel.setBackgroundOverlayAlpha(it) },
                                    onResetAll = { viewModel.resetAppearance() },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(ROUTE_PAGES_LIST) {
                                PagesListScreen(
                                    pages = notePages,
                                    onCreateNewPage = { navController.navigate("page_editor/0") },
                                    onOpenPage = { pageId -> navController.navigate("page_editor/$pageId") },
                                    onDeletePage = { pageId -> viewModel.deleteNotePage(pageId) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = ROUTE_PAGE_EDITOR,
                                arguments = listOf(navArgument("pageId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val pageId = backStackEntry.arguments?.getLong("pageId") ?: 0L
                                val existingPage by viewModel.observeNotePage(pageId)
                                    .collectAsStateWithLifecycle(null)

                                PageEditorScreen(
                                    existingPage = existingPage,
                                    initialPageId = pageId,
                                    onSavePage = { existingId, title, content, paperColor, createdAt, showToast, onSaved ->
                                        viewModel.saveNotePage(
                                            existingId = existingId,
                                            title = title,
                                            content = content,
                                            paperColorArgb = paperColor,
                                            createdAt = createdAt,
                                            showSavedToast = showToast,
                                            onSaved = onSaved
                                        )
                                    },
                                    onShareText = { title, content ->
                                        val shareBody = buildString {
                                            if (title.isNotBlank()) {
                                                append(title.trim())
                                                append("\n\n")
                                            }
                                            append(content)
                                        }.trim()
                                        if (shareBody.isNotBlank()) {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareBody)
                                                if (title.isNotBlank()) {
                                                    putExtra(Intent.EXTRA_SUBJECT, title.trim())
                                                }
                                            }
                                            context.startActivity(
                                                Intent.createChooser(sendIntent, context.getString(R.string.action_share))
                                            )
                                        }
                                    },
                                    onDeletePage = { id -> viewModel.deleteNotePage(id) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(ROUTE_VIDEOS) {
                                VideosScreen(
                                    videos = videos,
                                    isProcessing = isProcessing,
                                    onImportVideos = { uris -> viewModel.importVideos(uris) },
                                    onOpenVideo = { videoId -> navController.navigate("video_player/$videoId") },
                                    onShareVideo = shareVideo,
                                    onDeleteVideo = { id -> viewModel.deleteVideo(id) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = ROUTE_VIDEO_PLAYER,
                                arguments = listOf(navArgument("videoId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val videoId = backStackEntry.arguments?.getLong("videoId") ?: 0L
                                VideoPlayerScreen(
                                    initialVideoId = videoId,
                                    videos = videos,
                                    onPauseBackgroundSound = { viewModel.pauseBackgroundSound() },
                                    onShareVideo = shareVideo,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(ROUTE_MUSIC_PLAYER) {
                                MusicPlayerScreen(
                                    tracks = musicTracks,
                                    soundState = soundState,
                                    isProcessing = isProcessing,
                                    onImportTracks = { uris -> viewModel.importMusicTracks(uris) },
                                    onPlayTrack = { track -> viewModel.playMusicTrack(track) },
                                    onTogglePlayPause = { viewModel.toggleMusicPlayPause() },
                                    onPrevious = { viewModel.playPreviousTrack() },
                                    onNext = { viewModel.playNextTrack() },
                                    onSeekTo = { pos -> viewModel.seekMusicTo(pos) },
                                    onToggleShuffle = { viewModel.toggleMusicShuffle() },
                                    onCycleRepeat = { viewModel.cycleMusicRepeat() },
                                    onToggleMute = { viewModel.toggleMusicMute() },
                                    onDeleteTrack = { id -> viewModel.deleteMusicTrack(id) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = ROUTE_PHOTO_WIDGET,
                                arguments = listOf(
                                    navArgument("photoId") {
                                        type = NavType.LongType
                                        defaultValue = 0L
                                    }
                                )
                            ) { backStackEntry ->
                                val photoId = backStackEntry.arguments?.getLong("photoId") ?: 0L
                                PhotoWidgetScreen(
                                    allPhotos = allActivePhotos,
                                    favoritePhotos = favoritePhotos,
                                    initialPhotoId = photoId,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = ROUTE_COLLAGE,
                                arguments = listOf(
                                    navArgument("photoIds") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { backStackEntry ->
                                val csv = backStackEntry.arguments?.getString("photoIds").orEmpty()
                                val initialIds = remember(csv) {
                                    csv.split(",").mapNotNull { it.trim().toLongOrNull() }
                                }
                                PhotoCollageScreen(
                                    allPhotos = allActivePhotos,
                                    initialSelectedIds = initialIds,
                                    isSaving = isProcessing,
                                    onSaveCollage = { config, title ->
                                        viewModel.saveCollagePhoto(config, title) { savedId ->
                                            if (savedId != null) {
                                                navController.popBackStack()
                                            }
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }

                    if ((!showTopLevelNav || useNavRail) && showSoundWidget) {
                        SoundMiniPlayerWidget(
                            soundState = soundState,
                            visible = true,
                            onOpenPlayer = { navController.navigate(ROUTE_MUSIC_PLAYER) },
                            onTogglePlayPause = { viewModel.toggleMusicPlayPause() },
                            onPrevious = { viewModel.playPreviousTrack() },
                            onNext = { viewModel.playNextTrack() },
                            onDismiss = { viewModel.dismissSoundWidget() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (!isSearchExpanded || !showTopLevelNav || !useNavRail) {
                                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    if (showTopLevelNav && useNavRail && isSearchExpanded && selectedIds.isEmpty()) {
                        BottomDockedSearchBar(
                            query = searchQuery,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onClose = {
                                isSearchExpanded = false
                                viewModel.updateSearchQuery("")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
        }
    }

    if (showBatchAlbumSheet && selectedIds.isNotEmpty()) {
        AddToAlbumSheet(
            albums = albumsWithPhotos,
            onSelectAlbum = { album ->
                showBatchAlbumSheet = false
                viewModel.addPhotosToAlbum(album.album.id, album.album.name, selectedIds.toList())
            },
            onCreateNewAlbum = { name ->
                showBatchAlbumSheet = false
                viewModel.createAlbum(name, selectedIds.toList())
            },
            onDismiss = { showBatchAlbumSheet = false }
        )
    }
}

@Composable
private fun SeparatedNavPillButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        tonalElevation = if (selected) 3.dp else 1.dp,
        shadowElevation = if (selected) 4.dp else 2.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(58.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SeparatedRoundSearchButton(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
    }
    val iconColor = if (active) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        tonalElevation = if (active) 4.dp else 2.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(58.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = CircleShape,
                color = if (active) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
                },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (active) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = stringResource(R.string.action_search),
                        tint = iconColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomDockedSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = stringResource(R.string.search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1
            )
        },
        leadingIcon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(R.string.action_search),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        trailingIcon = {
            IconButton(
                onClick = {
                    if (query.isNotEmpty()) onQueryChange("") else onClose()
                },
                modifier = Modifier.testTag("bottom_search_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_close_selection),
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .focusRequester(focusRequester)
            .testTag("bottom_search_input")
    )
}
