package com.example

import android.app.Application
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache

/**
 * Application entry point (mirrors the reference app's OwnTVApp):
 * global image-loader setup with small caches for Fire TV sticks.
 */
class OwnTVApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val memoryCache = MemoryCache.Builder(this).maxSizePercent(0.12).build()
        val diskCache = DiskCache.Builder()
            .directory(cacheDir.resolve("image_cache"))
            .maxSizeBytes(40L * 1024 * 1024)
            .build()
        Coil.setImageLoader(
            ImageLoader.Builder(this)
                .memoryCache(memoryCache)
                .diskCache(diskCache)
                .crossfade(false)
                .build()
        )
    }
}
