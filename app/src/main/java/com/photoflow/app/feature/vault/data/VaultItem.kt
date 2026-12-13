package com.photoflow.app.feature.vault.data

/** תמונה שנעולה בכספת. הקבצים עצמם מוצפנים ושמורים רק בתוך האפליקציה. */
data class VaultItem(
    val id: String,
    val mime: String,
    /** זמן הצילום המקורי באלפיות שנייה, כדי לשמור על סדר כרונולוגי. */
    val dateMillis: Long,
    val width: Int,
    val height: Int
)
