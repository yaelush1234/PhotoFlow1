package com.photoflow.app.feature.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.photoflow.app.R
import com.photoflow.app.feature.gallery.GalleryViewModel
import com.photoflow.app.ui.components.MediaPermissionGate
import com.photoflow.app.ui.components.PhotoThumb
import com.photoflow.app.ui.components.ScreenHeader
import com.photoflow.app.ui.components.cornerSize
import com.photoflow.app.ui.components.rememberThumbPx
import com.photoflow.app.ui.theme.LocalAppSettings

@Composable
fun PhotoPickerScreen(
    onBack: () -> Unit,
    onPick: (Long) -> Unit,
    viewModel: GalleryViewModel = hiltViewModel()
) {
    val settings = LocalAppSettings.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val thumbPx = rememberThumbPx(settings.gridSize.minCellDp)
    val corner = cornerSize(settings.roundedCorners)

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(title = stringResource(R.string.picker_title), onBack = onBack)
        MediaPermissionGate(onGranted = viewModel::refresh) {
            if (state.photos.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(settings.gridSize.minCellDp.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.photos, key = { it.id }) { photo ->
                        PhotoThumb(
                            photo = photo,
                            thumbPx = thumbPx,
                            corner = corner,
                            modifier = Modifier.clickable { onPick(photo.id) }
                        )
                    }
                }
            }
        }
    }
}
