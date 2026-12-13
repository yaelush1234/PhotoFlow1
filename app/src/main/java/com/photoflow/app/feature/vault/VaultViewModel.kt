package com.photoflow.app.feature.vault

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photoflow.app.feature.gallery.data.GalleryRepository
import com.photoflow.app.feature.vault.data.VaultItem
import com.photoflow.app.feature.vault.data.VaultRepository
import com.photoflow.app.feature.vault.data.VaultSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface VaultEvent {
    data class Restored(val ok: Int, val failed: Int) : VaultEvent
    data class Deleted(val count: Int) : VaultEvent
}

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val vault: VaultRepository,
    private val session: VaultSession,
    private val gallery: GalleryRepository
) : ViewModel() {

    val items: StateFlow<List<VaultItem>> = vault.items
    val unlocked: StateFlow<Boolean> = session.unlocked

    private val _events = Channel<VaultEvent>(Channel.BUFFERED)
    val events: Flow<VaultEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch { vault.ensureLoaded() }
    }

    fun onAuthenticated() = session.unlock()

    fun lockNow() = session.lock()

    suspend fun thumb(item: VaultItem): Bitmap? = vault.thumb(item)

    suspend fun full(item: VaultItem): Bitmap? = vault.full(item)

    fun restore(selected: List<VaultItem>) {
        viewModelScope.launch {
            var ok = 0
            for (item in selected) {
                if (vault.restore(item)) ok++
            }
            gallery.refresh(force = true)
            _events.send(VaultEvent.Restored(ok, selected.size - ok))
        }
    }

    fun delete(ids: Set<String>) {
        viewModelScope.launch {
            vault.delete(ids)
            _events.send(VaultEvent.Deleted(ids.size))
        }
    }
}
