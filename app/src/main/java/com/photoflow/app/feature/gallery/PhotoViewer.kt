package com.photoflow.app.feature.gallery

import android.content.Intent
import android.widget.Toast
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.photoflow.app.R
import com.photoflow.app.feature.gallery.data.Photo
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

/**
 * צפייה בתמונה במסך מלא: החלקה בין תמונות, הגדלה בצביטה או בלחיצה כפולה,
 * לחיצה אחת מסתירה ומציגה את הכפתורים, מצגת אוטומטית, ופעולות עריכה, שיתוף ונעילה.
 */
@Composable
fun PhotoViewer(
    photos: List<Photo>,
    startIndex: Int,
    onDismiss: () -> Unit,
    autoPlay: Boolean = false,
    onEdit: ((Photo) -> Unit)? = null,
    onLock: ((Photo) -> Unit)? = null
) {
    if (photos.isEmpty()) return
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = startIndex.coerceIn(0, photos.lastIndex)) { photos.size }
    var zoomed by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(autoPlay) }
    var chrome by remember { mutableStateOf(true) }
    val viewerPrefs = remember { context.getSharedPreferences("viewer", android.content.Context.MODE_PRIVATE) }
    var transitionStyle by remember { mutableIntStateOf(viewerPrefs.getInt("style", 0)) }
    val styleNames = listOf("עמעום", "זום", "היפוך תלת־ממדי", "סיבוב")
    val current = pagerState.currentPage.coerceIn(0, photos.lastIndex)
    val dateText = remember(current, photos) {
        DateFormat.getDateInstance(DateFormat.LONG, Locale("he", "IL"))
            .format(Date(photos[current].dateMillis))
    }

    LaunchedEffect(playing, photos.size) {
        while (playing && photos.size > 1) {
            delay(3000)
            pagerState.animateScrollToPage(
                page = (pagerState.currentPage + 1) % photos.size,
                animationSpec = tween(700)
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !zoomed,
                key = { photos[it].id },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val signed = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            val offset = signed.absoluteValue.coerceIn(0f, 1f)
                            when (transitionStyle) {
                                1 -> {
                                    alpha = 1f - offset
                                    val s = 1f - 0.35f * offset
                                    scaleX = s
                                    scaleY = s
                                }
                                2 -> {
                                    cameraDistance = 14f * density
                                    rotationY = signed.coerceIn(-1f, 1f) * -70f
                                    alpha = 1f - 0.5f * offset
                                }
                                3 -> {
                                    rotationZ = signed.coerceIn(-1f, 1f) * -14f
                                    alpha = 1f - 0.7f * offset
                                    val s = 1f - 0.15f * offset
                                    scaleX = s
                                    scaleY = s
                                }
                                else -> {
                                    alpha = 1f - 0.6f * offset
                                    val s = 1f - 0.08f * offset
                                    scaleX = s
                                    scaleY = s
                                }
                            }
                        }
                ) {
                    ZoomableImage(
                        photo = photos[page],
                        onZoomChanged = { zoomed = it },
                        onTap = { chrome = !chrome }
                    )
                }
            }

            AnimatedVisibility(
                visible = chrome,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.close), tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dateText, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.viewer_counter, current + 1, photos.size),
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (photos.size > 1) {
                        IconButton(onClick = {
                            transitionStyle = (transitionStyle + 1) % styleNames.size
                            viewerPrefs.edit().putInt("style", transitionStyle).apply()
                            Toast.makeText(context, "אפקט מעבר: " + styleNames[transitionStyle], Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "סגנון מעבר", tint = Color.White)
                        }
                        IconButton(onClick = { playing = !playing }) {
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    if (playing) R.string.slideshow_pause else R.string.slideshow_play
                                ),
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            if (onEdit != null || onLock != null) {
                AnimatedVisibility(
                    visible = chrome && !zoomed,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.padding(bottom = 28.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onEdit != null) {
                                ViewerAction(Icons.Rounded.Edit, stringResource(R.string.edit)) {
                                    onEdit(photos[current])
                                }
                            }
                            ViewerAction(Icons.Rounded.Share, stringResource(R.string.share)) {
                                sharePhoto(context, photos[current])
                            }
                            if (onLock != null) {
                                ViewerAction(Icons.Rounded.Lock, stringResource(R.string.lock_action)) {
                                    onLock(photos[current])
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

private fun sharePhoto(context: android.content.Context, photo: Photo) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, photo.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    } catch (_: Exception) {
    }
}

@Composable
private fun ZoomableImage(photo: Photo, onZoomChanged: (Boolean) -> Unit, onTap: () -> Unit) {
    val context = LocalContext.current
    val request = remember(photo.id) {
        ImageRequest.Builder(context).data(photo.uri).size(2048).build()
    }
    ZoomableContent(onZoomChanged = onZoomChanged, onTap = onTap) { imageModifier ->
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = imageModifier
        )
    }
}

/**
 * מעטפת הגדלה והזזה (צביטה, לחיצה כפולה וגרירה). משמשת גם את הגלריה וגם את הכספת.
 * התוכן מקבל Modifier מוכן שכבר כולל את ההגדלה וההזזה.
 */
@Composable
fun ZoomableContent(
    onZoomChanged: (Boolean) -> Unit,
    onTap: () -> Unit = {},
    content: @Composable (Modifier) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val currentOnTap by rememberUpdatedState(onTap)

    fun update(newScale: Float, newOffset: Offset) {
        val s = newScale.coerceIn(1f, 5f)
        val maxX = size.width * (s - 1f) / 2f
        val maxY = size.height * (s - 1f) / 2f
        scale = s
        offset = if (s == 1f) Offset.Zero else Offset(
            newOffset.x.coerceIn(-maxX, maxX),
            newOffset.y.coerceIn(-maxY, maxY)
        )
        onZoomChanged(s > 1f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        // רק בצביטה (שתי אצבעות) או כשכבר הוגדל, כדי לא לחסום החלקה בין תמונות
                        if (event.changes.size > 1 || scale > 1f) {
                            update(scale * event.calculateZoom(), offset + event.calculatePan())
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { currentOnTap() },
                    onDoubleTap = {
                        if (scale > 1f) update(1f, Offset.Zero) else update(2.5f, Offset.Zero)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        content(
            Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
        )
    }
}
