package tv.own.owntv.core.sync

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.Request
import org.json.JSONObject
import tv.own.owntv.BuildConfig
import tv.own.owntv.core.content.HttpClientProvider
import java.io.File
import java.security.MessageDigest

data class ReleaseInfo(
    val versionName: String,
    val versionCode: Int,
    val changelog: String,
    val apkUrl: String,
    val apkFileName: String,
    val sizeBytes: Long,
    val expectedSha256: String,
    val isUpdateAvailable: Boolean,
    val sourceLabel: String
)

sealed class UpdateDownloadState {
    data object Idle : UpdateDownloadState()
    data class Downloading(val percent: Int, val downloadedMb: Float, val totalMb: Float) : UpdateDownloadState()
    data class ReadyToInstall(val apkFile: File, val sha256: String, val checksumVerified: Boolean) : UpdateDownloadState()
    data class Failed(val message: String) : UpdateDownloadState()
}

class UpdateManager(private val context: Context) {
    private val client = HttpClientProvider.client

    fun parseVersionToCode(version: String): Int {
        val cleaned = version.trim().removePrefix("v")
        val parts = cleaned.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        if (parts.isEmpty()) return 0
        val major = parts.getOrElse(0) { 0 }
        val minor = parts.getOrElse(1) { 0 }
        val patch = parts.getOrElse(2) { 0 }
        return major * 10000 + minor * 100 + patch.coerceAtMost(99)
    }

    fun isNewerVersion(remoteVersion: String, remoteCode: Int): Boolean {
        return remoteCode > BuildConfig.VERSION_CODE
    }

    suspend fun checkForUpdate(
        githubRepo: String,
        customManifestUrl: String = ""
    ): Result<ReleaseInfo> = runCatching {
        if (customManifestUrl.isNotBlank()) {
            fetchFromManifest(customManifestUrl.trim())
        } else {
            fetchFromGitHubReleases(githubRepo.trim().ifBlank { "Hertha-Tv/hometv-v3" })
        }
    }

    private fun fetchFromManifest(manifestUrl: String): ReleaseInfo {
        val request = Request.Builder().url(manifestUrl).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("Manifest-Abfrage fehlgeschlagen (HTTP ${resp.code})")
            val json = JSONObject(resp.body?.string().orEmpty())
            val versionName = json.optString("versionName", json.optString("version", "1.0.0"))
            val apkUrl = json.optString("apkUrl", json.optString("url"))
            if (apkUrl.isBlank()) error("Manifest ohne APK-URL")
            val code = json.optInt("versionCode", parseVersionToCode(versionName))
            return ReleaseInfo(
                versionName = versionName,
                versionCode = code,
                changelog = json.optString("changelog", json.optString("notes", "Neue Version verfügbar.")),
                apkUrl = apkUrl,
                apkFileName = apkUrl.substringAfterLast("/", "German4K-$versionName.apk"),
                sizeBytes = json.optLong("sizeBytes", 0L),
                expectedSha256 = json.optString("sha256", ""),
                isUpdateAvailable = isNewerVersion(versionName, code),
                sourceLabel = "Manifest"
            )
        }
    }

    /**
     * Fallback for GitHub API rate limits (HTTP 403/429): resolve the latest
     * release tag via the regular web redirect and read the asset list from
     * the expanded_assets HTML fragment. No API quota involved.
     */
    private fun fetchFromReleasePage(cleanRepo: String): ReleaseInfo {
        val ownerRepo = cleanRepo.removePrefix("https://github.com/").trimEnd('/')
        val latestRequest = Request.Builder()
            .url("https://github.com/$ownerRepo/releases/latest")
            .header("User-Agent", "HomeTV-Updater")
            .build()
        val rawTag = client.newCall(latestRequest).execute().use { resp ->
            if (!resp.isSuccessful) error("Release-Seite nicht erreichbar (HTTP ${resp.code})")
            resp.request.url.encodedPath.substringAfterLast('/')
        }
        val tag = rawTag.removePrefix("v").trim()
        if (tag.isBlank() || tag == "releases") error("Kein Release gefunden (Fallback).")

        val assetsRequest = Request.Builder()
            .url("https://github.com/$ownerRepo/releases/expanded_assets/v$tag")
            .header("User-Agent", "HomeTV-Updater")
            .build()
        val html = client.newCall(assetsRequest).execute().use { resp ->
            if (!resp.isSuccessful) error("Release-Assets nicht ladbar (HTTP ${resp.code})")
            resp.body?.string().orEmpty()
        }
        val links = Regex("""href="([^"]+\.apk)"""").findAll(html).map { it.groupValues[1] }.toList()
        if (links.isEmpty()) error("Keine APK im Release gefunden (Fallback).")

        val abis = Build.SUPPORTED_ABIS.toList()
        fun fileNameOf(href: String): String = href.substringAfterLast('/')
        val chosen = links.firstOrNull { href ->
                abis.contains("arm64-v8a") && fileNameOf(href).contains("arm64", ignoreCase = true)
            } ?: links.firstOrNull { href ->
                abis.contains("armeabi-v7a") && fileNameOf(href).contains("armeabi", ignoreCase = true)
            } ?: links.first()
        val apkUrl = if (chosen.startsWith("http")) chosen else "https://github.com$chosen"

        return ReleaseInfo(
            versionName = tag,
            versionCode = parseVersionToCode(tag),
            changelog = "Automatisch über die Release-Seite geprüft.",
            apkUrl = apkUrl,
            apkFileName = fileNameOf(chosen),
            sizeBytes = 0L,
            expectedSha256 = "",
            isUpdateAvailable = isNewerVersion(tag, parseVersionToCode(tag)),
            sourceLabel = "GitHub Releases (Web-Fallback, $cleanRepo)"
        )
    }

    private fun fetchFromGitHubReleases(cleanRepo: String): ReleaseInfo {
        val ownerRepo = cleanRepo.removePrefix("https://github.com/").trimEnd('/')
        val request = Request.Builder()
            .url("https://api.github.com/repos/$ownerRepo/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                if (resp.code == 403 || resp.code == 429) {
                    return fetchFromReleasePage(cleanRepo)
                }
                error("GitHub-Release-Abfrage fehlgeschlagen (HTTP ${resp.code}). Repository öffentlich & Release vorhanden?")
            }
            val json = JSONObject(resp.body?.string().orEmpty())
            val tag = json.optString("tag_name", "").removePrefix("v").trim()
            val title = json.optString("name", tag)
            val body = json.optString("body", "Neue HomeTV-Version verfügbar.")
            val assets = json.optJSONArray("assets") ?: org.json.JSONArray()

            val abis = Build.SUPPORTED_ABIS.toList()
            var chosenUrl = ""
            var chosenName = "German4K.apk"
            var chosenSize = 0L

            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name")
                if (!name.endsWith(".apk", ignoreCase = true)) continue
                val url = asset.optString("browser_download_url")
                val size = asset.optLong("size", 0L)

                val matchesArm64 = abis.contains("arm64-v8a") && name.contains("arm64", ignoreCase = true)
                val matchesArm32 = abis.contains("armeabi-v7a") &&
                    (name.contains("armeabi", ignoreCase = true) || name.contains("arm32", ignoreCase = true))

                if (matchesArm64 || matchesArm32 || chosenUrl.isBlank()) {
                    chosenUrl = url
                    chosenName = name
                    chosenSize = size
                    if (matchesArm64 || matchesArm32) break
                }
            }

            if (chosenUrl.isBlank()) {
                error("Release $title enthält keine .apk-Datei in den GitHub-Assets.")
            }

            val remoteVersion = tag.ifBlank { title }
            // Per-ABI releases list two checksums; pick the one for the chosen APK.
            val shaRegex = Regex("""([a-fA-F0-9]{64})""")
            fun shaAfter(marker: String): String {
                val idx = body.indexOf(marker, ignoreCase = true)
                return if (idx >= 0) {
                    shaRegex.find(body, idx)?.groupValues?.getOrNull(1).orEmpty()
                } else {
                    shaRegex.find(body)?.groupValues?.getOrNull(1).orEmpty()
                }
            }
            val shaMatch = when {
                chosenName.contains("armeabi", ignoreCase = true) -> shaAfter("armeabi")
                chosenName.contains("arm64", ignoreCase = true) -> shaAfter("arm64")
                else -> shaRegex.find(body)?.groupValues?.getOrNull(1).orEmpty()
            }
            return ReleaseInfo(
                versionName = remoteVersion,
                versionCode = parseVersionToCode(remoteVersion),
                changelog = body,
                apkUrl = chosenUrl,
                apkFileName = chosenName,
                sizeBytes = chosenSize,
                expectedSha256 = shaMatch,
                isUpdateAvailable = isNewerVersion(remoteVersion, parseVersionToCode(remoteVersion)),
                sourceLabel = "GitHub Releases ($cleanRepo)"
            )
        }
    }

    fun downloadApk(release: ReleaseInfo): Flow<UpdateDownloadState> = flow {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeFileName = release.apkFileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .takeIf { it.endsWith(".apk", ignoreCase = true) && it != ".apk" }
            ?: "german4k-update.apk"
        val targetFile = File(updatesDir, safeFileName)

        val request = Request.Builder().url(release.apkUrl).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                emit(UpdateDownloadState.Failed("APK-Download fehlgeschlagen (HTTP ${resp.code})"))
                return@use
            }
            val body = resp.body
            if (body == null) {
                emit(UpdateDownloadState.Failed("Leere Download-Antwort"))
                return@use
            }
            val total = body.contentLength().takeIf { it > 0 } ?: release.sizeBytes.takeIf { it > 0 } ?: 0L
            val digest = MessageDigest.getInstance("SHA-256")
            body.byteStream().use { input ->
                targetFile.outputStream().use { out ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    var downloaded = 0L
                    var lastEmit = 0L
                    while (input.read(buffer).also { read = it } != -1) {
                        out.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastEmit > 500_000L || downloaded == total) {
                            lastEmit = downloaded
                            val percent = if (total > 0) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
                            emit(
                                UpdateDownloadState.Downloading(
                                    percent = percent,
                                    downloadedMb = downloaded / 1024f / 1024f,
                                    totalMb = if (total > 0) total / 1024f / 1024f else 0f
                                )
                            )
                        }
                    }
                }
            }
            val computedSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (release.expectedSha256.isNotBlank() && !computedSha.equals(release.expectedSha256, ignoreCase = true)) {
                emit(UpdateDownloadState.Failed("SHA-256-Prüfsumme stimmt nicht überein!"))
                targetFile.delete()
                return@use
            }
            emit(UpdateDownloadState.ReadyToInstall(targetFile, computedSha, release.expectedSha256.isNotBlank()))
        }
    }.flowOn(Dispatchers.IO)

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else true
    }

    fun openInstallPermissionSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = android.net.Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
