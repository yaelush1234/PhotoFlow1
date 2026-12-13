package com.photoflow.app.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/** מוצא את ה-Activity שעוטף הקשר (Context) של קומפוזבל. */
fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
