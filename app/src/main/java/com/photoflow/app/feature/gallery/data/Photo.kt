package com.photoflow.app.feature.gallery.data

import android.net.Uri

data class Photo(
    val id: Long,
    val uri: Uri,
    /** זמן הצילום באלפיות שנייה (אם חסר, זמן ההוספה למכשיר). */
    val dateMillis: Long,
    val width: Int,
    val height: Int
)
