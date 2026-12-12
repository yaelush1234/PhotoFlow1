package com.photoflow.app.feature.timetravel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.photoflow.app.R
import com.photoflow.app.feature.gallery.GridItem
import com.photoflow.app.feature.gallery.PhotoViewer
import com.photoflow.app.feature.gallery.data.Photo
import com.photoflow.app.ui.components.PhotoThumb
import com.photoflow.app.ui.components.ScreenHeader
import com.photoflow.app.ui.components.cornerSize
import com.photoflow.app.ui.components.rememberThumbPx
import com.photoflow.app.ui.theme.LocalAppSettings
import java.util.Calendar

private data class ViewerRequest(val photos: List<Photo>, val index: Int)

private fun yearOf(millis: Long): Int =
    Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.YEAR)

@Composable
fun TimeTravelScreen(
    onBack: () -> Unit,
    viewModel: TimeTravelViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current
    val thumbPx = rememberThumbPx(settings.gridSize.minCellDp)
    val corner = cornerSize(settings.roundedCorners)
    var viewer by remember { mutableStateOf<ViewerRequest?>(null) }

    LaunchedEffect(Unit) { viewModel.refresh() }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(title = stringResource(R.string.timetravel_title), onBack = onBack)

        if (state.years.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.timetravel_empty))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(settings.gridSize.minCellDp.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.onThisDay.isNotEmpty()) {
                    item(key = "otd", span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                stringResource(R.string.timetravel_on_this_day),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.onThisDay, key = { it.id }) { photo ->
                                    Box(modifier = Modifier.size(120.dp)) {
                                        PhotoThumb(
                                            photo = photo,
                                            thumbPx = thumbPx,
                                            corner = corner,
                                            modifier = Modifier.clickable {
                                                viewer = ViewerRequest(
                                                    state.onThisDay,
                                                    state.onThisDay.indexOf(photo).coerceAtLeast(0)
                                                )
                                            }
                                        )
                                        Text(
                                            text = yearOf(photo.dateMillis).toString(),
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.Black.copy(alpha = 0.45f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "years", span = { GridItemSpan(maxLineSpan) }) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        items(state.years, key = { it.year }) { y ->
                            FilterChip(
                                selected = y.year == state.selectedYear,
                                onClick = { viewModel.selectYear(y.year) },
                                label = { Text("${y.year} (${y.count})") }
                            )
                        }
                    }
                }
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
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                        )
                        is GridItem.Cell -> PhotoThumb(
                            photo = item.photo,
                            thumbPx = thumbPx,
                            corner = corner,
                            modifier = Modifier.clickable {
                                viewer = ViewerRequest(state.yearPhotos, item.index)
                            }
                        )
                    }
                }
            }
        }
    }

    viewer?.let { v ->
        PhotoViewer(photos = v.photos, startIndex = v.index, onDismiss = { viewer = null })
    }
}
