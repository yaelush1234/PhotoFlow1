package com.photoflow.app.feature.gallery

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.photoflow.app.R
import com.photoflow.app.ui.components.MediaPermissionGate
import com.photoflow.app.ui.components.PhotoThumb
import com.photoflow.app.ui.components.ScreenHeader
import com.photoflow.app.ui.components.SettingsButton
import com.photoflow.app.ui.components.cornerSize
import com.photoflow.app.ui.components.rememberThumbPx
import com.photoflow.app.ui.theme.LocalAppSettings

@Composable
fun GalleryScreen(
    onOpenSettings: () -> Unit,
    onEditPhoto: (Long) -> Unit,
    viewModel: GalleryViewModel = hiltViewModel()
) {
    val settings = LocalAppSettings.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var viewerIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    val thumbPx = rememberThumbPx(settings.gridSize.minCellDp)
    val corner = cornerSize(settings.roundedCorners)

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(
            title = "PhotoFlow",
            subtitle = if (state.photos.isNotEmpty()) stringResource(R.string.gallery_count, state.photos.size) else null,
            trailing = { SettingsButton(onOpenSettings) }
        )
        MediaPermissionGate(onGranted = viewModel::refresh) {
            when {
                state.isLoading && state.photos.isEmpty() -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) }

                state.photos.isEmpty() -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { Text(stringResource(R.string.gallery_empty)) }

                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(settings.gridSize.minCellDp.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = state.items,
                        key = { it.key },
                        span = { item ->
                            if (item is GridItem.Header) GridItemSpan(maxLineSpan) else GridItemSpan(1)
                        },
                        contentType = { it::class }
                    ) { item ->
                        when (item) {
                            is GridItem.Header -> Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp)
                            )
                            is GridItem.Cell -> PhotoThumb(
                                photo = item.photo,
                                thumbPx = thumbPx,
                                corner = corner,
                                modifier = Modifier.clickable { viewerIndex = item.index }
                            )
                        }
                    }
                }
            }
        }
    }

    viewerIndex?.let { index ->
        PhotoViewer(
            photos = state.photos,
            startIndex = index,
            onDismiss = { viewerIndex = null },
            onEdit = { photo ->
                viewerIndex = null
                onEditPhoto(photo.id)
            }
        )
    }
}
