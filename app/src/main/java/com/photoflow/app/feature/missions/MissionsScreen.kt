package com.photoflow.app.feature.missions

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.photoflow.app.feature.missions.data.MissionLevel
import com.photoflow.app.feature.missions.data.MissionBank
import com.photoflow.app.feature.missions.data.buildAchievements
import com.photoflow.app.ui.components.GradientPill
import com.photoflow.app.ui.components.MediaPermissionGate
import com.photoflow.app.ui.components.ScreenHeader
import com.photoflow.app.ui.components.SoftPill
import com.photoflow.app.ui.theme.InkDark

@Composable
fun MissionsScreen(
    onBack: () -> Unit,
    viewModel: MissionsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = pendingUri
        if (ok && u != null) {
            viewModel.complete(u.toString())
            Toast.makeText(context, "כל הכבוד! המשימה הושלמה", Toast.LENGTH_SHORT).show()
        } else if (u != null) {
            try { context.contentResolver.delete(u, null, null) } catch (_: Exception) {}
        }
        pendingUri = null
    }

    fun shoot() {
        val uri = createCaptureUri(context)
        if (uri == null) {
            Toast.makeText(context, "לא ניתן לפתוח את המצלמה", Toast.LENGTH_LONG).show()
            return
        }
        pendingUri = uri
        try {
            launcher.launch(uri)
        } catch (e: Exception) {
            try { context.contentResolver.delete(uri, null, null) } catch (_: Exception) {}
            pendingUri = null
            Toast.makeText(context, "לא נמצאה אפליקציית מצלמה", Toast.LENGTH_LONG).show()
        }
    }

    val cs = MaterialTheme.colorScheme
    val achievements = buildAchievements(state.stats, state.streak)

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(title = "משימות צילום", subtitle = "צלמו, צברו נקודות ופתחו הישגים", onBack = onBack)
        MediaPermissionGate(onGranted = viewModel::refresh) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // כרטיס נקודות
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(Brush.linearGradient(listOf(cs.primary, cs.secondary)))
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        BigStat("⭐", state.stats.points.toString(), "נקודות")
                        BigStat("🔥", state.streak.toString(), "ימים ברצף")
                        BigStat("✅", state.stats.completed.toString(), "משימות")
                    }
                }

                // סינון רמות
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.level == null,
                                onClick = { viewModel.setLevel(null) },
                                label = { Text("כל הרמות") }
                            )
                        }
                        items(MissionLevel.entries) { lvl ->
                            FilterChip(
                                selected = state.level == lvl,
                                onClick = { viewModel.setLevel(lvl) },
                                label = { Text("${lvl.label} · ${lvl.points} נק׳") }
                            )
                        }
                    }
                }

                // כרטיס המשימה
                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = cs.surface,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (state.isDaily) "משימת היום" else "משימה אקראית",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${state.mission.level.label} · ${state.mission.level.points} נק׳",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = InkDark,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(cs.primary)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            AnimatedContent(
                                targetState = state.mission,
                                transitionSpec = {
                                    (fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 4 })
                                        .togetherWith(fadeOut(tween(150)))
                                },
                                label = "mission"
                            ) { mission ->
                                Text(
                                    mission.text,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            GradientPill(
                                text = "צלמו עכשיו",
                                icon = Icons.Rounded.CameraAlt,
                                onClick = { shoot() },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SoftPill("משימה אקראית", Icons.Rounded.Shuffle, { viewModel.randomMission() })
                                if (!state.isDaily) {
                                    SoftPill("משימת היום", Icons.Rounded.Today, { viewModel.dailyMission() })
                                }
                            }
                        }
                    }
                }

                // הישגים
                item {
                    Text(
                        "הישגים · ${achievements.count { it.unlocked }}/${achievements.size}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                items(achievements) { a ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (a.unlocked) cs.primaryContainer else cs.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row {
                                Text(a.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(
                                    if (a.unlocked) "נפתח ✓" else "${a.value.coerceAtMost(a.goal)}/${a.goal}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Text(a.desc, style = MaterialTheme.typography.bodySmall, color = cs.onSurface.copy(alpha = 0.7f))
                            LinearProgressIndicator(
                                progress = { (a.value.toFloat() / a.goal).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // סטטיסטיקות
                item {
                    Text("הסטטיסטיקות שלי", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("🖼️", state.galleryCount, "תמונות בגלריה", Modifier.weight(1f))
                            StatTile("📷", state.stats.completed, "צולמו במשימות", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("✂️", state.stats.edited, "תמונות שנערכו", Modifier.weight(1f))
                            StatTile("🧩", state.stats.collages, "קולאז'ים", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("🏅", achievements.count { it.unlocked }, "הישגים שנפתחו", Modifier.weight(1f))
                            StatTile("🏔️", state.stats.hard, "משימות מאתגרות", Modifier.weight(1f))
                        }
                    }
                }

                // גלריית משימות שהושלמו
                item {
                    Text("גלריית המשימות שלי", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                }
                if (state.stats.log.isEmpty()) {
                    item {
                        Text(
                            "עוד אין תמונות. השלימו משימה ראשונה והיא תופיע כאן!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface.copy(alpha = 0.7f)
                        )
                    }
                } else {
                    items(state.stats.log.chunked(3)) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { entry ->
                                val req = ImageRequest.Builder(context).data(Uri.parse(entry.uri)).size(400).build()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cs.primaryContainer)
                                ) {
                                    AsyncImage(
                                        model = req,
                                        contentDescription = MissionBank.byId(entry.missionId)?.text,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BigStat(emoji: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, style = MaterialTheme.typography.headlineSmall)
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = InkDark)
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkDark.copy(alpha = 0.8f))
    }
}

@Composable
private fun StatTile(emoji: String, value: Int, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(emoji, style = MaterialTheme.typography.titleLarge)
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}
