package com.photoflow.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.photoflow.app.feature.settings.SettingsViewModel
import com.photoflow.app.feature.vault.data.VaultSession
import com.photoflow.app.ui.PhotoFlowRoot
import com.photoflow.app.ui.theme.PhotoFlowTheme
import com.photoflow.app.ui.theme.isDark
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels()

    @Inject lateinit var vaultSession: VaultSession

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val dark = settings.isDark()
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { dark }
                )
                onDispose { }
            }
            // ממשק עברית בלבד (RTL מלא)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                PhotoFlowTheme(settings) {
                    PhotoFlowRoot()
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // יציאה מהאפליקציה (ולא סתם סיבוב מסך) נועלת את האלבום הפרטי
        if (!isChangingConfigurations) vaultSession.lock()
    }
}
