package com.photoflow.app.feature.gallery

import com.photoflow.app.feature.gallery.data.Photo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface GridItem {
    val key: String

    data class Header(val title: String) : GridItem {
        override val key: String = "h_$title"
    }

    data class Cell(val photo: Photo, val index: Int) : GridItem {
        override val key: String = "p_${photo.id}"
    }
}

/**
 * מקבץ תמונות (ממוינות מהחדש לישן) לפי חודש, עם כותרת לכל חודש.
 * משווים רק שנה וחודש כמספרים, ומעצבים טקסט רק כשהחודש מתחלף, כדי שהבנייה תהיה מהירה גם עם אלפי תמונות.
 */
fun buildGridItems(photos: List<Photo>): List<GridItem> {
    val format = SimpleDateFormat("MMMM yyyy", Locale("he", "IL"))
    val calendar = Calendar.getInstance()
    val items = ArrayList<GridItem>(photos.size + 64)
    var lastMonthKey = Int.MIN_VALUE
    photos.forEachIndexed { index, photo ->
        calendar.timeInMillis = photo.dateMillis
        val monthKey = calendar.get(Calendar.YEAR) * 12 + calendar.get(Calendar.MONTH)
        if (monthKey != lastMonthKey) {
            items += GridItem.Header(format.format(Date(photo.dateMillis)))
            lastMonthKey = monthKey
        }
        items += GridItem.Cell(photo, index)
    }
    return items
}
