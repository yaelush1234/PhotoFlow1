package com.photoflow.app.feature.gallery

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.photoflow.app.R
import com.photoflow.app.feature.gallery.data.Photo
import com.photoflow.app.ui.components.GradientPill
import com.photoflow.app.ui.components.MediaPermissionGate
import com.photoflow.app.ui.components.PhotoThumb
import com.photoflow.app.ui.components.ScreenHeader
import com.photoflow.app.ui.components.SelectionBar
import com.photoflow.app.ui.components.SettingsButton
import com.photoflow.app.ui.components.cornerSize
import com.photoflow.app.ui.components.rememberThumbPx
import com.photoflow.app.ui.theme.LocalAppSettings

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen(
    onOpenSettings: () -> Unit,
    onEditPhoto: (Long) -> Unit,
    viewModel: GalleryViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val settings = LocalAppSettings.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    var viewerIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var pendingLock by remember { mutableStateOf<List<Photo>?>(null) }
    val selectionMode = selectedIds.isNotEmpty()
    val thumbPx = rememberThumbPx(settings.gridSize.minCellDp)
    val corner = cornerSize(settings.roundedCorners)

    // חלון האישור של המערכת למחיקת התמונות המקוריות אחרי הנעילה
    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDeleteResult(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is GalleryEvent.ConfirmDelete ->
                    deleteLauncher.launch(IntentSenderRequest.Builder(event.request).build())

                is GalleryEvent.Locked -> {
                    val message = when {
                        event.locked < event.total ->
                            context.getString(R.string.lock_partial, event.locked, event.total)
                        event.originalsRemoved ->
                            context.getString(R.string.lock_done, event.locked)
                        else -> context.getString(R.string.lock_original_kept)
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }

                GalleryEvent.LockFailed ->
                    Toast.makeText(context, context.getString(R.string.lock_failed), Toast.LENGTH_LONG).show()
            }
        }
    }

    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }

    fun toggle(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Crossfade(targetState = selectionMode, label = "galleryHeader") { selecting ->
                if (selecting) {
                    SelectionBar(count = selectedIds.size, onClose = { selectedIds = emptySet() }) {
                        GradientPill(
                            text = stringResource(R.string.lock_action),
                            icon = Icons.Rounded.Lock,
                            onClick = {
                                pendingLock = state.photos.filter { it.id in selectedIds }
                            }
                        )
                    }
                } else {
                    ScreenHeader(
                        title = "PhotoFlow",
                        subtitle = if (state.photos.isNotEmpty()) stringResource(R.string.gallery_count, state.photos.size) else null,
                        trailing = { SettingsButton(onOpenSettings) }
                    )
                }
            }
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
                                    selectionMode = selectionMode,
                                    selected = item.photo.id in selectedIds,
                                    modifier = Modifier.combinedClickable(
                                        onClick = {
                                            if (selectionMode) toggle(item.photo.id) else viewerIndex = item.index
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            toggle(item.photo.id)
                                        }
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // בזמן הצפנה חוסמים מגע ומראים התקדמות
        if (busy) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(enabled = true, indication = null, interactionSource = remember { MutableInteractionSource() }) {},
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = Color.White)
                    Text(stringResource(R.string.lock_working), color = Color.White)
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
            },
            onLock = { photo -> pendingLock = listOf(photo) }
        )
    }

    pendingLock?.let { photos ->
        AlertDialog(
            onDismissRequest = { pendingLock = null },
            title = { Text(stringResource(R.string.lock_confirm_title)) },
            text = { Text(stringResource(R.string.lock_confirm_body, photos.size)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingLock = null
                    selectedIds = emptySet()
                    viewerIndex = null
                    viewModel.lockPhotos(photos)
                }) { Text(stringResource(R.string.lock_action)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingLock = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
