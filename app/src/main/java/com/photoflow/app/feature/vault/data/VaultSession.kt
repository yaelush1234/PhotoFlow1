package com.photoflow.app.feature.vault.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * מצב הנעילה של הכספת. הכספת נפתחת רק אחרי אימות (טביעת אצבע, פנים או קוד המכשיר),
 * ונסגרת שוב ביציאה מהאפליקציה או מהלשונית. המצב נשמר בזיכרון בלבד, ולכן אחרי הפעלה מחדש תמיד נעול.
 */
@Singleton
class VaultSession @Inject constructor(
    private val repository: VaultRepository
) {
    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    fun unlock() { _unlocked.value = true }

    fun lock() {
        if (!_unlocked.value) return
        _unlocked.value = false
        repository.clearCache()
    }
}
