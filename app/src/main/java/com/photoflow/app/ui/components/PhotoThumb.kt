package com.photoflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.photoflow.app.feature.gallery.data.Photo

@Composable
fun rememberThumbPx(minCellDp: Int): Int {
    val density = LocalDensity.current
    return remember(minCellDp, density) { (minCellDp * density.density * 1.3f).toInt() }
}

/** תמונה ממוזערת קטנה וקלה. טוענת רק את הגודל הנדרש, ולכן מהירה. */
@Composable
fun PhotoThumb(
    photo: Photo,
    thumbPx: Int,
    corner: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val request = remember(photo.id, thumbPx) {
        ImageRequest.Builder(context)
            .data(photo.uri)
            .size(thumbPx)
            .crossfade(120)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surface)
            .then(modifier)
    )
}

@Composable
fun cornerSize(rounded: Boolean): Dp = if (rounded) 16.dp else 2.dp
