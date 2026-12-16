package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PhotoEntity
import com.example.ui.components.EmptyGalleryState
import com.example.ui.components.PhotoGridItem
import com.example.ui.theme.LocalCustomBgImageActive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    favorites: List<PhotoEntity>,
    onPhotoClick: (index: Int) -> Unit,
    onStartSlideshow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.nav_favorites),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            actions = {
                if (favorites.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = onStartSlideshow,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("favorites_slideshow_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Slideshow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.menu_slideshow))
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(
                    alpha = if (LocalCustomBgImageActive.current) 0.42f else 1f
                )
            )
        )

        if (favorites.isEmpty()) {
            EmptyGalleryState(
                icon = Icons.Filled.FavoriteBorder,
                title = stringResource(R.string.empty_favorites_title),
                subtitle = stringResource(R.string.empty_favorites_subtitle)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(favorites, key = { _, p -> p.id }) { index, photo ->
                    PhotoGridItem(
                        photo = photo,
                        isSelectionMode = false,
                        isSelected = false,
                        onClick = { onPhotoClick(index) },
                        onLongClick = {}
                    )
                }
            }
        }
    }
}
