package com.photoflow.app.feature.editor

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.photoflow.app.R
import com.photoflow.app.core.imaging.CropAspect
import com.photoflow.app.core.imaging.EditFont
import com.photoflow.app.core.imaging.EditRecipe
import com.photoflow.app.core.imaging.OverlayRenderer
import com.photoflow.app.core.imaging.PhotoFilter
import com.photoflow.app.core.imaging.PhotoFrame
import com.photoflow.app.core.imaging.StickerLibrary
import com.photoflow.app.ui.components.RoundIconButton
import com.photoflow.app.ui.components.accentBrush
import com.photoflow.app.ui.theme.InkDark
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix

private val TEXT_COLORS = listOf(
    0xFFFFFFFF.toInt(), 0xFF3A3347.toInt(), 0xFFF8C8DC.toInt(), 0xFFCDB4F6.toInt(),
    0xFFBDE0FE.toInt(), 0xFFB8F2E6.toInt(), 0xFFFFD166.toInt(), 0xFFEF476F.toInt()
)

private fun EditFont.compose(): FontFamily = when (this) {
    EditFont.Sans, EditFont.Round -> FontFamily.SansSerif
    EditFont.Serif -> FontFamily.Serif
    EditFont.Mono -> FontFamily.Monospace
    EditFont.Script -> FontFamily.Cursive
}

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
                Box(modifier = Modifier.aspectRatio(preview.width.toFloat() / preview.height.toFloat())) {
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val w = constraints.maxWidth.toFloat()
                        val h = constraints.maxHeight.toFloat()
                        OverlayLayer(w, h, recipe, state.selected, viewModel)
                    }
                }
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
                Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    when (tab) {
                        0 -> CropPanel(recipe) { viewModel.update(it) }
                        1 -> AdjustPanel(recipe) { viewModel.update(it) }
                        2 -> FilterPanel(recipe, state.thumb) { f -> viewModel.update { it.copy(filter = f) } }
                        3 -> FramePanel(recipe) { f -> viewModel.update { it.copy(frame = f) } }
                        4 -> TextPanel(state, viewModel)
                        else -> StickerPanel(state, viewModel)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TabPill(Icons.Rounded.Crop, stringResource(R.string.editor_tab_crop), tab == 0) { tab = 0 }
                    TabPill(Icons.Rounded.Tune, stringResource(R.string.editor_tab_adjust), tab == 1) { tab = 1 }
                    TabPill(Icons.Rounded.AutoFixHigh, stringResource(R.string.editor_tab_filters), tab == 2) { tab = 2 }
                    TabPill(Icons.Rounded.PhotoSizeSelectLarge, "מסגרות", tab == 3) { tab = 3 }
                    TabPill(Icons.Rounded.TextFields, "טקסט", tab == 4) { tab = 4 }
                    TabPill(Icons.Rounded.EmojiEmotions, "מדבקות", tab == 5) { tab = 5 }
                }
            }
        }
    }
}

/** עמעום פינות, מסגרת, טקסטים ומדבקות מעל התמונה, באותו מראה כמו בשמירה הסופית. */
@Composable
private fun OverlayLayer(w: Float, h: Float, recipe: EditRecipe, selected: Long?, vm: EditorViewModel) {
    val density = LocalDensity.current
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { vm.select(null) } }
    ) {
        if (recipe.vignette > 0f) {
            drawRect(
                brush = Brush.radialGradient(
                    0.5f to Color.Transparent,
                    1f to Color.Black.copy(alpha = recipe.vignette * OverlayRenderer.VIGNETTE_STRENGTH),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = hypot(size.width, size.height) / 2f
                )
            )
        }
        val f = recipe.frame
        if (f != PhotoFrame.None) {
            val m = min(size.width, size.height)
            val s = m * f.side
            val b = m * f.bottom
            val c = Color(f.color)
            drawRect(c, Offset(0f, 0f), Size(size.width, s))
            drawRect(c, Offset(0f, size.height - b), Size(size.width, b))
            drawRect(c, Offset(0f, 0f), Size(s, size.height))
            drawRect(c, Offset(size.width - s, 0f), Size(s, size.height))
        }
    }

    recipe.texts.forEach { t ->
        androidx.compose.runtime.key(t.id) {
            var sz by remember { mutableStateOf(IntSize.Zero) }
            val fontPx = t.size * h
            Text(
                text = t.text,
                color = Color(t.color),
                fontSize = with(density) { fontPx.toSp() },
                fontFamily = t.font.compose(),
                fontWeight = FontWeight.Bold,
                style = TextStyle(shadow = Shadow(Color(0x99000000), Offset(0f, 3f), 6f)),
                modifier = Modifier
                    .offset { IntOffset((t.x * w - sz.width / 2f).roundToInt(), (t.y * h - sz.height / 2f).roundToInt()) }
                    .onSizeChanged { sz = it }
                    .pointerInput(t.id, w, h) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            vm.select(t.id)
                            vm.transformText(t.id, pan.x / w, pan.y / h, zoom)
                        }
                    }
                    .pointerInput(t.id) { detectTapGestures { vm.select(t.id) } }
                    .then(
                        if (selected == t.id) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(8.dp)) else Modifier
                    )
                    .padding(4.dp)
            )
        }
    }

    recipe.stickers.forEach { st ->
        androidx.compose.runtime.key(st.id) {
            var sz by remember { mutableStateOf(IntSize.Zero) }
            val fontPx = 0.2f * min(w, h) * st.scale * st.fontFactor
            Text(
                text = st.emoji,
                color = Color.White,
                fontSize = with(density) { fontPx.toSp() },
                fontWeight = if (st.isLabel) FontWeight.Bold else FontWeight.Normal,
                style = TextStyle(shadow = Shadow(Color(0x77000000), Offset(0f, 2f), 4f)),
                modifier = Modifier
                    .offset { IntOffset((st.x * w - sz.width / 2f).roundToInt(), (st.y * h - sz.height / 2f).roundToInt()) }
                    .onSizeChanged { sz = it }
                    .pointerInput(st.id, w, h) {
                        detectTransformGestures { _, pan, zoom, rotation ->
                            vm.select(st.id)
                            vm.transformSticker(st.id, pan.x / w, pan.y / h, zoom, rotation)
                        }
                    }
                    .pointerInput(st.id) { detectTapGestures { vm.select(st.id) } }
                    .graphicsLayer { rotationZ = st.rotation }
                    .then(
                        if (selected == st.id) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(8.dp)) else Modifier
                    )
            )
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
            contentPadding = PaddingValues(horizontal = 16.dp),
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
        AdjustSlider("עמעום פינות", recipe.vignette, 0f..1f) { v -> onChange { it.copy(vignette = v) } }
    }
}

@Composable
private fun AdjustSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float> = -1f..1f,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(90.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FilterPanel(recipe: EditRecipe, thumb: android.graphics.Bitmap?, onSelect: (PhotoFilter) -> Unit) {
    val thumbImage = remember(thumb) { thumb?.asImageBitmap() }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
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

@Composable
private fun FramePanel(recipe: EditRecipe, onSelect: (PhotoFrame) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(PhotoFrame.entries) { frame ->
            val selected = recipe.frame == frame
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onSelect(frame) }
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .then(
                            if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(18.dp))
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (frame != PhotoFrame.None) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(Color(frame.color))
                                .padding(
                                    start = (frame.side * 130).dp, end = (frame.side * 130).dp,
                                    top = (frame.side * 130).dp, bottom = (frame.bottom * 130).dp
                                )
                                .background(Color(0xFFBDBDBD))
                        )
                    } else {
                        Text("ללא", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    frame.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun TextPanel(state: EditorUiState, vm: EditorViewModel) {
    var draft by remember { mutableStateOf("") }
    var color by remember { mutableIntStateOf(0xFFFFFFFF.toInt()) }
    var font by remember { mutableStateOf(EditFont.Sans) }
    val selectedText = state.recipe.texts.firstOrNull { it.id == state.selected }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                label = { Text("כתבו טקסט") },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(onClick = {
                vm.addText(draft, color, font)
                draft = ""
            }) { Text("הוספה") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(TEXT_COLORS) { c ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(
                            if (c == color) 3.dp else 1.dp,
                            if (c == color) MaterialTheme.colorScheme.onSurface else Color.Gray,
                            CircleShape
                        )
                        .clickable {
                            color = c
                            vm.styleSelectedText(color = c)
                        }
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EditFont.entries) { f ->
                FilterChip(
                    selected = font == f,
                    onClick = {
                        font = f
                        vm.styleSelectedText(font = f)
                    },
                    label = { Text(f.label) }
                )
            }
        }
        if (selectedText != null) {
            AdjustSlider("גודל", selectedText.size, 0.02f..0.3f) { vm.styleSelectedText(size = it) }
            TextButton(onClick = { vm.deleteSelected() }) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("מחיקת הטקסט")
            }
        }
    }
}

@Composable
private fun StickerPanel(state: EditorUiState, vm: EditorViewModel) {
    var category by remember { mutableIntStateOf(0) }
    val emojis = StickerLibrary.categories[category].second
    val selectedSticker = state.recipe.stickers.any { it.id == state.selected }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(StickerLibrary.categories.size) { i ->
                    FilterChip(
                        selected = category == i,
                        onClick = { category = i },
                        label = { Text(StickerLibrary.categories[i].first) }
                    )
                }
            }
            if (selectedSticker) {
                TextButton(onClick = { vm.deleteSelected() }) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("מחיקה")
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(if (category == StickerLibrary.categories.lastIndex) 84.dp else 52.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(emojis) { emoji ->
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { vm.addSticker(emoji) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        emoji,
                        style = if (category == StickerLibrary.categories.lastIndex)
                            MaterialTheme.typography.titleSmall else MaterialTheme.typography.headlineMedium
                    )
                }
            }
        }
    }
}
