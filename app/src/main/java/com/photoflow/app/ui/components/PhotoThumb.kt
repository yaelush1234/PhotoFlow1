package com.photoflow.app.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.photoflow.app.feature.gallery.data.Photo
import com.photoflow.app.ui.theme.InkDark

@Composable
fun rememberThumbPx(minCellDp: Int): Int {
    val density = LocalDensity.current
    return remember(minCellDp, density) { (minCellDp * density.density * 1.3f).toInt() }
}

/**
 * תמונה ממוזערת קטנה וקלה. טוענת רק את הגודל הנדרש, ולכן מהירה.
 * במצב בחירה מוצג עיגול סימון, והתמונה הנבחרת מתכווצת מעט עם אנימציה.
 */
@Composable
fun PhotoThumb(
    photo: Photo,
    thumbPx: Int,
    corner: Dp,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    selected: Boolean = false
) {
    val context = LocalContext.current
    val request = remember(photo.id, thumbPx) {
        ImageRequest.Builder(context)
            .data(photo.uri)
            .size(thumbPx)
            // דיוק חלקי: אם כבר יש במטמון גרסה גדולה מספיק, משתמשים בה במקום לפענח מחדש
            .precision(Precision.INEXACT)
            .crossfade(100)
            .build()
    }
    val scale by animateFloatAsState(if (selected) 0.86f else 1f, label = "thumbScale")
    val shape = RoundedCornerShape(corner)

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .then(modifier)
    ) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(if (selected) RoundedCornerShape(corner + 6.dp) else shape)
        )
        if (selectionMode) SelectionBadge(selected, Modifier.align(Alignment.TopStart).padding(6.dp))
    }
}

/** עיגול הסימון שמופיע על תמונה במצב בחירה. */
@Composable
fun SelectionBadge(selected: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.28f),
        border = BorderStroke(1.5.dp, Color.White),
        modifier = modifier.size(22.dp)
    ) {
        if (selected) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = InkDark, modifier = Modifier.size(15.dp))
            }
        }
    }
}

/** תמונה ממוזערת מוצפנת מהכספת. משתמשת בביטמאפ שכבר פוענח. */
@Composable
fun BitmapThumb(
    bitmap: Bitmap?,
    corner: Dp,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    selected: Boolean = false
) {
    val image = remember(bitmap) { bitmap?.asImageBitmap() }
    val scale by animateFloatAsState(if (selected) 0.86f else 1f, label = "vaultThumbScale")
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .then(modifier)
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(if (selected) RoundedCornerShape(corner + 6.dp) else shape)
            )
        }
        if (selectionMode) SelectionBadge(selected, Modifier.align(Alignment.TopStart).padding(6.dp))
    }
}

@Composable
fun cornerSize(rounded: Boolean): Dp = if (rounded) 16.dp else 2.dp
