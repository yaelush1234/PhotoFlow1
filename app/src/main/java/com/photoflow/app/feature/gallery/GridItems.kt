package com.photoflow.app.feature.gallery

import com.photoflow.app.feature.gallery.data.Photo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface GridItem {
    val key: String

    data class Header(val title: String) : GridItem {
        override val key: String get() = "h_$title"
    }

    data class Cell(val photo: Photo, val index: Int) : GridItem {
        override val key: String get() = "p_${photo.id}"
    }
}

/** מקבץ תמונות (ממוינות מהחדש לישן) לפי חודש, עם כותרת לכל חודש. */
fun buildGridItems(photos: List<Photo>): List<GridItem> {
    val format = SimpleDateFormat("MMMM yyyy", Locale("he", "IL"))
    val items = ArrayList<GridItem>(photos.size + 64)
    var last = ""
    photos.forEachIndexed { index, photo ->
        val title = format.format(Date(photo.dateMillis))
        if (title != last) {
            items += GridItem.Header(title)
            last = title
        }
        items += GridItem.Cell(photo, index)
    }
    return items
}
