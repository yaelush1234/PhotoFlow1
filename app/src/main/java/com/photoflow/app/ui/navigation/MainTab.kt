package com.photoflow.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import com.photoflow.app.R

/** חמשת היעדים הראשיים בתפריט התחתון. */
enum class MainTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    Gallery("gallery", R.string.tab_gallery, Icons.Rounded.PhotoLibrary),
    Create("create", R.string.tab_create, Icons.Rounded.AutoAwesome),
    Discover("discover", R.string.tab_discover, Icons.Rounded.Explore),
    Boards("boards", R.string.tab_boards, Icons.Rounded.Dashboard),
    Vault("vault", R.string.tab_vault, Icons.Rounded.Lock)
}
