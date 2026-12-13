package com.photoflow.app.feature.collage

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.photoflow.app.core.imaging.CollageLayout
import com.photoflow.app.core.imaging.CollageRenderer
import com.photoflow.app.ui.components.GradientPill
import com.photoflow.app.ui.components.MediaPermissionGate
import com.photoflow.app.ui.components.ScreenHeader

@Composable
fun CollageScreen(
    onBack: () -> Unit,
    viewModel: CollageViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pickSlot by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { ok ->
            Toast.makeText(
                context,
                if (ok) "הקולאז' נשמר בתיקיית PhotoFlow" else "השמירה נכשלה",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(title = "קולאז'ים", subtitle = "בחרו עיצוב והוסיפו תמונות", onBack = onBack)
        MediaPermissionGate(onGranted = viewModel::refresh) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val preview = state.preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    if (preview != null) {
                        val image = remember(preview) { preview.asImageBitmap() }
                        Image(
                            bitmap = image,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Text("עיצוב", fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CollageLayout.entries) { layout ->
                        FilterChip(
                            selected = state.layout == layout,
                            onClick = { viewModel.setLayout(layout) },
                            label = { Text(layout.label) }
                        )
                    }
                }

                Text("תמונות (לחצו על תא כדי לבחור)", fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.slots.size) { i ->
                        val photo = state.slots[i]
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                                .clickable { pickSlot = i },
                            contentAlignment = Alignment.Center
                        ) {
                            if (photo != null) {
                                val req = remember(photo.id) {
                                    ImageRequest.Builder(context).data(photo.uri).size(200).build()
                                }
                                AsyncImage(
                                    model = req,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                            }
                        }
                    }
                }

                Text("צבע רקע", fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(CollageRenderer.BG_COLORS.size) { i ->
                        val selected = state.bgIndex == i
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(CollageRenderer.BG_COLORS[i]))
                                .border(
                                    if (selected) 3.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.onSurface else Color.Gray,
                                    CircleShape
                                )
                                .clickable { viewModel.setBg(i) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("רווח בין תמונות", modifier = Modifier.width(120.dp))
                    Slider(
                        value = state.gap,
                        onValueChange = viewModel::setGap,
                        valueRange = 0f..0.06f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("פינות מעוגלות", modifier = Modifier.weight(1f))
                    Switch(checked = state.rounded, onCheckedChange = viewModel::setRounded)
                }

                GradientPill(
                    text = if (state.saving) "שומר..." else "שמירת הקולאז' במכשיר",
                    icon = Icons.Rounded.Check,
                    onClick = { viewModel.save() },
                    enabled = !state.saving && state.slots.any { it != null },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    pickSlot?.let { slot ->
        Dialog(
            onDismissRequest = { pickSlot = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize().padding(12.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("בחרו תמונה", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                        if (state.slots.getOrNull(slot) != null) {
                            TextButton(onClick = { viewModel.clearSlot(slot); pickSlot = null }) { Text("הסרה") }
                        }
                        TextButton(onClick = { pickSlot = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "סגירה")
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(photos, key = { it.id }) { photo ->
                            val req = remember(photo.id) {
                                ImageRequest.Builder(context).data(photo.uri).size(300).build()
                            }
                            AsyncImage(
                                model = req,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        viewModel.setPhoto(slot, photo)
                                        pickSlot = null
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
