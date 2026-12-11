package tv.own.owntv

import android.app.Application
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache

/**
 * Application entry point. Deliberately tiny for fast cold start on Fire TV sticks:
 * the heaviest work (database, network, players) is created lazily by the
 * screens/ViewModels that actually need it.
 */
class OwnTVApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Carry over settings from the previous HomeTV version (same app identity,
        // new preferences file name in v3).
        runCatching {
            val dsDir = java.io.File(filesDir, "datastore").apply { mkdirs() }
            val target = java.io.File(dsDir, "german4k_prefs.preferences_pb")
            val legacy = java.io.File(dsDir, "hertha_one_prefs.preferences_pb")
            if (!target.exists() && legacy.exists()) {
                legacy.copyTo(target)
            }
        }
        // Small caches: sticks have little RAM and storage.
        val memoryCache = MemoryCache.Builder(this).maxSizePercent(0.12).build()
        val diskCache = DiskCache.Builder()
            .directory(cacheDir.resolve("image_cache"))
            .maxSizeBytes(40L * 1024 * 1024)
            .build()
        coil.Coil.setImageLoader(
            ImageLoader.Builder(this)
                .memoryCache(memoryCache)
                .diskCache(diskCache)
                .crossfade(false)
                .build()
        )
    }
}
