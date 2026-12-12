package com.photoflow.app.feature.editor

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.photoflow.app.R
import com.photoflow.app.core.imaging.CropAspect
import com.photoflow.app.core.imaging.EditRecipe
import com.photoflow.app.core.imaging.PhotoFilter
import com.photoflow.app.ui.components.RoundIconButton
import com.photoflow.app.ui.components.accentBrush
import com.photoflow.app.ui.theme.InkDark
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix

@Composable
fun EditorScreen(
    onBack: () -> Unit,
    viewModel: EditorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val recipe = state.recipe

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                EditorEvent.Saved -> {
                    Toast.makeText(context, context.getString(R.string.editor_saved), Toast.LENGTH_SHORT).show()
                    onBack()
                }
                EditorEvent.Failed -> {
                    Toast.makeText(context, context.getString(R.string.editor_failed), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val colorFilter = remember(recipe.filter, recipe.brightness, recipe.contrast, recipe.saturation, recipe.warmth) {
        recipe.colorMatrix()?.let { ColorFilter.colorMatrix(ComposeColorMatrix(it)) }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), onBack)
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.editor_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            RoundIconButton(Icons.Rounded.Refresh, stringResource(R.string.editor_reset)) { viewModel.reset() }
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentBrush())
                    .clickable(enabled = !state.saving && state.preview != null) { viewModel.save() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.saving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = InkDark)
                } else {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = InkDark, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.editor_save), color = InkDark, fontWeight = FontWeight.SemiBold)
            }
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val preview = state.preview
            if (preview != null) {
                val image = remember(preview) { preview.asImageBitmap() }
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (state.loading) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(top = 14.dp, bottom = 10.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                    when (tab) {
                        0 -> CropPanel(recipe) { viewModel.update(it) }
                        1 -> AdjustPanel(recipe) { viewModel.update(it) }
                        else -> FilterPanel(recipe, state.thumb) { f -> viewModel.update { it.copy(filter = f) } }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TabPill(Icons.Rounded.Crop, stringResource(R.string.editor_tab_crop), tab == 0) { tab = 0 }
                    TabPill(Icons.Rounded.Tune, stringResource(R.string.editor_tab_adjust), tab == 1) { tab = 1 }
                    TabPill(Icons.Rounded.AutoFixHigh, stringResource(R.string.editor_tab_filters), tab == 2) { tab = 2 }
                }
            }
        }
    }
}

@Composable
private fun TabPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .then(if (selected) Modifier.background(accentBrush()) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (selected) InkDark else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) InkDark else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun CropPanel(recipe: EditRecipe, onChange: ((EditRecipe) -> EditRecipe) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ToolButton(Icons.Rounded.RotateLeft) { onChange { it.copy(rotation = (it.rotation + 270) % 360) } }
            ToolButton(Icons.Rounded.RotateRight) { onChange { it.copy(rotation = (it.rotation + 90) % 360) } }
            ToolButton(Icons.Rounded.Flip) { onChange { it.copy(flipH = !it.flipH) } }
            ToolButton(Icons.Rounded.Flip, iconRotation = 90f) { onChange { it.copy(flipV = !it.flipV) } }
        }
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(CropAspect.entries) { aspect ->
                FilterChip(
                    selected = recipe.aspect == aspect,
                    onClick = { onChange { it.copy(aspect = aspect) } },
                    label = { Text(aspect.label) }
                )
            }
        }
    }
}

@Composable
private fun ToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconRotation: Float = 0f,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.rotate(iconRotation))
        }
    }
}

@Composable
private fun AdjustPanel(recipe: EditRecipe, onChange: ((EditRecipe) -> EditRecipe) -> Unit) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        AdjustSlider(stringResource(R.string.adj_brightness), recipe.brightness) { v -> onChange { it.copy(brightness = v) } }
        AdjustSlider(stringResource(R.string.adj_contrast), recipe.contrast) { v -> onChange { it.copy(contrast = v) } }
        AdjustSlider(stringResource(R.string.adj_saturation), recipe.saturation) { v -> onChange { it.copy(saturation = v) } }
        AdjustSlider(stringResource(R.string.adj_warmth), recipe.warmth) { v -> onChange { it.copy(warmth = v) } }
    }
}

@Composable
private fun AdjustSlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(90.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = -1f..1f,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FilterPanel(recipe: EditRecipe, thumb: android.graphics.Bitmap?, onSelect: (PhotoFilter) -> Unit) {
    val thumbImage = remember(thumb) { thumb?.asImageBitmap() }
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(PhotoFilter.entries) { filter ->
            val selected = recipe.filter == filter
            val filterColor = remember(filter) {
                filter.matrix?.let { ColorFilter.colorMatrix(ComposeColorMatrix(it)) }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onSelect(filter) }
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .then(
                            if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(18.dp))
                            else Modifier
                        )
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    if (thumbImage != null) {
                        Image(
                            bitmap = thumbImage,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = filterColor,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    filter.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}
