package com.photoflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.photoflow.app.ui.PhotoFlowRoot
import com.photoflow.app.ui.theme.PhotoFlowTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // ממשק עברית בלבד (RTL מלא)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                PhotoFlowTheme {
                    PhotoFlowRoot()
                }
            }
        }
    }
}
