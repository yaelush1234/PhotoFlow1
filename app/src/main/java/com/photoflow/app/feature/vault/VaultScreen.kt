package com.photoflow.app.feature.vault

import android.graphics.Bitmap
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.photoflow.app.R
import com.photoflow.app.feature.vault.data.VaultItem
import com.photoflow.app.ui.components.BitmapThumb
import com.photoflow.app.ui.components.GradientPill
import com.photoflow.app.ui.components.RoundIconButton
import com.photoflow.app.ui.components.ScreenHeader
import com.photoflow.app.ui.components.SelectionBar
import com.photoflow.app.ui.components.accentBrush
import com.photoflow.app.ui.components.cornerSize
import com.photoflow.app.ui.components.findActivity
import com.photoflow.app.ui.theme.InkDark
import com.photoflow.app.ui.theme.LocalAppSettings

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VaultScreen(viewModel: VaultViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val settings = LocalAppSettings.current
    val activity = context.findActivity() as? FragmentActivity
    val unlocked by viewModel.unlocked.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()

    var authenticating by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf<Set<String>?>(null) }
    val selectionMode = selectedIds.isNotEmpty()
    val corner = cornerSize(settings.roundedCorners)

    // הכספת מוגנת מצילום מסך ומתצוגה ברשימת האפליקציות האחרונות
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    fun requestUnlock() {
        val a = activity ?: return
        if (authenticating) return
        authenticating = true
        errorRes = null
        VaultAuth.authenticate(
            activity = a,
            title = context.getString(R.string.vault_auth_title),
            subtitle = context.getString(R.string.vault_auth_subtitle)
        ) { result ->
            authenticating = false
            when (result) {
                AuthResult.Success -> viewModel.onAuthenticated()
                AuthResult.NotAvailable -> errorRes = R.string.vault_no_lock
                AuthResult.Cancelled -> Unit
            }
        }
    }

    // מנסים לפתוח אוטומטית כשנכנסים ללשונית
    LaunchedEffect(Unit) {
        if (!viewModel.unlocked.value) requestUnlock()
    }

    // כשהכספת ננעלת מנקים בחירה ותצוגה פתוחה
    LaunchedEffect(unlocked) {
        if (!unlocked) {
            selectedIds = emptySet()
            viewerIndex = null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is VaultEvent.Restored ->
                    if (event.failed == 0) context.getString(R.string.vault_restored, event.ok)
                    else context.getString(R.string.vault_restore_failed, event.failed)
                is VaultEvent.Deleted -> context.getString(R.string.vault_deleted, event.count)
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }

    fun toggle(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        if (!unlocked) {
            ScreenHeader(title = stringResource(R.string.tab_vault))
            LockedContent(
                authenticating = authenticating,
                errorRes = errorRes,
                onUnlock = { requestUnlock() }
            )
        } else {
            if (selectionMode) {
                SelectionBar(count = selectedIds.size, onClose = { selectedIds = emptySet() }) {
                    RoundIconButton(Icons.Rounded.DeleteForever, stringResource(R.string.vault_delete)) {
                        confirmDelete = selectedIds
                    }
                    Spacer(Modifier.width(8.dp))
                    GradientPill(
                        text = stringResource(R.string.vault_restore),
                        icon = Icons.Rounded.LockOpen,
                        onClick = {
                            viewModel.restore(items.filter { it.id in selectedIds })
                            selectedIds = emptySet()
                        }
                    )
                }
            } else {
                ScreenHeader(
                    title = stringResource(R.string.tab_vault),
                    subtitle = if (items.isNotEmpty()) stringResource(R.string.vault_count, items.size) else null,
                    trailing = {
                        RoundIconButton(Icons.Rounded.Lock, stringResource(R.string.vault_lock_now)) {
                            viewModel.lockNow()
                        }
                    }
                )
            }

            if (items.isEmpty()) {
                EmptyVault()
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(settings.gridSize.minCellDp.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "info", span = { GridItemSpan(maxLineSpan) }) { InfoBanner() }
                    items(items, key = { it.id }) { item ->
                        VaultGridThumb(
                            item = item,
                            viewModel = viewModel,
                            corner = corner,
                            selectionMode = selectionMode,
                            selected = item.id in selectedIds,
                            modifier = Modifier.combinedClickable(
                                onClick = {
                                    if (selectionMode) toggle(item.id)
                                    else viewerIndex = items.indexOfFirst { it.id == item.id }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    toggle(item.id)
                                }
                            )
                        )
                    }
                }
            }
        }
    }

    if (unlocked) {
        viewerIndex?.let { index ->
            VaultViewer(
                items = items,
                startIndex = index,
                viewModel = viewModel,
                onDismiss = { viewerIndex = null },
                onRestore = { item ->
                    viewerIndex = null
                    viewModel.restore(listOf(item))
                },
                onDelete = { item ->
                    viewerIndex = null
                    viewModel.delete(setOf(item.id))
                }
            )
        }
    }

    confirmDelete?.let { ids ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(stringResource(R.string.vault_delete_title)) },
            text = { Text(stringResource(R.string.vault_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = null
                    selectedIds = emptySet()
                    viewModel.delete(ids)
                }) { Text(stringResource(R.string.vault_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun VaultGridThumb(
    item: VaultItem,
    viewModel: VaultViewModel,
    corner: androidx.compose.ui.unit.Dp,
    selectionMode: Boolean,
    selected: Boolean,
    modifier: Modifier
) {
    val bitmap by produceState<Bitmap?>(null, item.id) { value = viewModel.thumb(item) }
    BitmapThumb(
        bitmap = bitmap,
        corner = corner,
        selectionMode = selectionMode,
        selected = selected,
        modifier = modifier
    )
}

@Composable
private fun LockedContent(authenticating: Boolean, errorRes: Int?, onUnlock: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(128.dp).clip(CircleShape).background(accentBrush()),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(60.dp), tint = InkDark)
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.vault_locked_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.vault_locked_body),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        if (errorRes != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(errorRes),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(24.dp))
        GradientPill(
            text = stringResource(R.string.vault_unlock),
            icon = Icons.Rounded.Fingerprint,
            onClick = onUnlock,
            enabled = !authenticating
        )
    }
}

@Composable
private fun EmptyVault() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Rounded.LockOpen,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.vault_empty_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.vault_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun InfoBanner() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.vault_info),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
            )
        }
    }
}
