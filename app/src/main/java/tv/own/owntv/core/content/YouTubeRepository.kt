package tv.own.owntv.core.content

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class YouTubeVideoItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val durationOrDate: String,
    val category: String
)

data class YouTubeHistoryItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String
)

/**
 * YouTube search via the public web InnerTube endpoint (no API key).
 * Parsing walks the response JSON tree looking for videoRenderer nodes.
 */
class YouTubeRepository {
    private val client = HttpClientProvider.client

    suspend fun searchOrRecommend(
        query: String,
        category: String,
        recentSearches: List<String> = emptyList()
    ): List<YouTubeVideoItem> = withContext(Dispatchers.IO) {
        if (query.isNotBlank()) {
            return@withContext searchVideos(query.trim(), category)
        }
        if (category == "Empfohlen" && recentSearches.isNotEmpty()) {
            val combined = LinkedHashMap<String, YouTubeVideoItem>()
            for (term in recentSearches.take(2)) {
                searchVideos(term, "Empfohlen").forEach { combined.putIfAbsent(it.videoId, it) }
            }
            searchVideos("Top Videos Highlights Technik Musik Doku Deutsch", "Empfohlen")
                .forEach { combined.putIfAbsent(it.videoId, it) }
            if (combined.isNotEmpty()) return@withContext combined.values.take(18)
        }
        searchVideos("", category)
    }

    suspend fun searchVideos(query: String, category: String): List<YouTubeVideoItem> =
        withContext(Dispatchers.IO) {
            val effectiveQuery = when {
                query.isNotBlank() -> query.trim()
                category == "Empfohlen" -> "Beliebte Videos Technik Musik Kino Doku Deutsch"
                category == "Trends" -> "YouTube Trends Deutschland 2026"
                category == "Musik" -> "Musik Live Session Charts 4K"
                category == "Sport" -> "Sport Highlights Fußball Tennis Motorsport"
                category == "Gaming" -> "Gaming Highlights Deutsch"
                category == "Nachrichten" -> "Nachrichten heute Deutschland"
                category == "Doku" -> "Dokumentation Deutsch"
                else -> "YouTube Deutsch"
            }
            runCatching {
                val payload = JSONObject().apply {
                    put("context", JSONObject().apply {
                        put("client", JSONObject().apply {
                            put("clientName", "WEB")
                            put("clientVersion", "2.20250101.00.00")
                            put("hl", "de")
                            put("gl", "DE")
                        })
                    })
                    put("query", effectiveQuery)
                }
                val request = Request.Builder()
                    .url("https://www.youtube.com/youtubei/v1/search?key=AIzaSyAO_FJ2SlqU8Q4STEHLGCilw_Y9_11qcW8")
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 11; AFTMM) AppleWebKit/537.36 Chrome/126.0.0.0 Safari/537.36")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val out = mutableListOf<YouTubeVideoItem>()
                    collectVideos(json, category, out)
                    out.distinctBy { it.videoId }.take(24)
                }
            }.getOrDefault(emptyList())
        }

    private fun collectVideos(node: Any?, category: String, out: MutableList<YouTubeVideoItem>) {
        when (node) {
            is JSONObject -> {
                val renderer = node.optJSONObject("videoRenderer")
                if (node.has("videoRenderer") && renderer != null) {
                    val videoId = renderer.optString("videoId")
                    if (videoId.isNotBlank() && out.none { it.videoId == videoId }) {
                        val title = extractRunsText(renderer.optJSONObject("title"))
                        val channel = extractRunsText(renderer.optJSONObject("shortBylineText"))
                            .ifBlank { extractRunsText(renderer.optJSONObject("longBylineText")) }
                        val thumb = renderer.optJSONObject("thumbnail")
                            ?.optJSONArray("thumbnails")
                            ?.let { arr -> (0 until arr.length()).map { arr.optJSONObject(it)?.optString("url").orEmpty() }.lastOrNull { it.isNotBlank() } }
                            .orEmpty()
                        val lengthText = renderer.optString("lengthText").ifBlank {
                            renderer.optJSONObject("lengthText")?.optString("simpleText").orEmpty()
                        }
                        val published = renderer.optJSONObject("publishedTimeText")?.optString("simpleText").orEmpty()
                        out += YouTubeVideoItem(
                            videoId = videoId,
                            title = title.ifBlank { "Video" },
                            channelName = channel,
                            thumbnailUrl = thumb.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
                            durationOrDate = lengthText.ifBlank { published },
                            category = category
                        )
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    collectVideos(node.opt(keys.next()), category, out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectVideos(node.opt(i), category, out)
            }
        }
    }

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        return sb.toString().trim()
    }
}
