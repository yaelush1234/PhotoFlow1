package com.photoflow.app.feature.gallery.data

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GalleryRepository @Inject constructor(
    private val dataSource: MediaStoreDataSource
) {
    suspend fun loadPhotos(): List<Photo> = dataSource.loadImages()
}
