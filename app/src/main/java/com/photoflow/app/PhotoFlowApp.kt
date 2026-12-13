package com.photoflow.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import coil.request.CachePolicy
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PhotoFlowApp : Application(), ImageLoaderFactory {

    /**
     * מנוע טעינת התמונות של האפליקציה, מכוון לגלריה מקומית:
     * - מטמון זיכרון גדול (כרבע מהזיכרון הפנוי) כדי שגלילה חזרה תהיה מיידית
     * - בלי מטמון דיסק, כי התמונות כבר קבועות על המכשיר ואין טעם לשכפל אותן
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCachePolicy(CachePolicy.DISABLED)
            .respectCacheHeaders(false)
            .build()
}
