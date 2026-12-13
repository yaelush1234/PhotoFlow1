package com.photoflow.app.feature.create

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.photoflow.app.R
import com.photoflow.app.feature.gallery.PhotoViewer
import com.photoflow.app.ui.components.MediaPermissionGate
import com.photoflow.app.ui.components.ScreenHeader
import com.photoflow.app.ui.components.accentBrush
import com.photoflow.app.ui.theme.InkDark

@Composable
fun CreateScreen(
    onOpenEditor: () -> Unit,
    onOpenCollage: () -> Unit,
    viewModel: CreateViewModel = hiltViewModel()
) {
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    var slideshow by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(title = stringResource(R.string.create_title))
        MediaPermissionGate(onGranted = viewModel::refresh) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    FeatureCard(
                        icon = Icons.Rounded.AutoFixHigh,
                        title = stringResource(R.string.create_editor),
                        description = stringResource(R.string.create_editor_desc),
                        enabled = true,
                        onClick = onOpenEditor
                    )
                }
                item {
                    FeatureCard(
                        icon = Icons.Rounded.Slideshow,
                        title = stringResource(R.string.create_slideshow),
                        description = stringResource(R.string.create_slideshow_desc),
                        enabled = photos.isNotEmpty(),
                        onClick = { slideshow = true }
                    )
                }
                item {
                    FeatureCard(
                        icon = Icons.Rounded.Collections,
                        title = stringResource(R.string.create_collage),
                        description = stringResource(R.string.create_collage_desc),
                        enabled = true,
                        onClick = onOpenCollage
                    )
                }
                item {
                    FeatureCard(
                        icon = Icons.Rounded.TextFields,
                        title = stringResource(R.string.create_text),
                        description = stringResource(R.string.create_text_desc),
                        enabled = true,
                        onClick = onOpenEditor
                    )
                }
            }
        }
    }

    if (slideshow) {
        PhotoViewer(
            photos = photos,
            startIndex = 0,
            onDismiss = { slideshow = false },
            autoPlay = true
        )
    }
}

@Composable
private fun FeatureCard(
    icon: ImageVector,
    title: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.6f)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(accentBrush()),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = InkDark)
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            if (!enabled) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.coming_soon),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkDark,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}
