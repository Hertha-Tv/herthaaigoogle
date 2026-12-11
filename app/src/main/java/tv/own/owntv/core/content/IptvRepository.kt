package tv.own.owntv.core.content

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import tv.own.owntv.core.database.GermanDao
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.model.ContentType
import tv.own.owntv.core.model.IptvProviderEntity
import tv.own.owntv.core.model.ProviderType

class IptvRepository(
    private val context: Context,
    private val dao: GermanDao
) {
    private val client = HttpClientProvider.client

    suspend fun importM3uFromUrl(
        name: String,
        url: String,
        epgUrl: String = ""
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = url.trim()
            require(trimmed.startsWith("http://") || trimmed.startsWith("https://")) { "Ungültige M3U-URL" }
            val provider = IptvProviderEntity(
                name = name.ifBlank { "M3U Playlist" },
                type = ProviderType.M3U,
                url = trimmed,
                epgUrl = epgUrl.trim()
            )
            val providerId = dao.insertProvider(provider)
            val parsed = try {
                val request = Request.Builder().url(trimmed).build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val stream = resp.body?.byteStream() ?: error("Leere Antwort")
                    IptvParser.parseM3u(stream, providerId)
                }
            } catch (e: Exception) {
                dao.deleteProvider(providerId)
                throw e
            }
            if (parsed.isEmpty()) {
                dao.deleteProvider(providerId)
                error("Keine Sender in der Playlist gefunden")
            }
            dao.insertChannels(parsed)
            updateProviderCounts(providerId, parsed)
            if (epgUrl.isNotBlank()) {
                runCatching { importXmlTvFromUrl(epgUrl.trim()) }
            }
            parsed.size
        }
    }

    suspend fun importM3uFromUri(name: String, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val provider = IptvProviderEntity(
                name = name.ifBlank { "Lokale M3U" },
                type = ProviderType.M3U,
                url = uri.toString()
            )
            val providerId = dao.insertProvider(provider)
            val parsed = try {
                val stream = context.contentResolver.openInputStream(uri) ?: error("Datei nicht lesbar")
                stream.use { IptvParser.parseM3u(it, providerId) }
            } catch (e: Exception) {
                dao.deleteProvider(providerId)
                throw e
            }
            if (parsed.isEmpty()) {
                dao.deleteProvider(providerId)
                error("Keine Sender in der Datei gefunden")
            }
            dao.insertChannels(parsed)
            updateProviderCounts(providerId, parsed)
            parsed.size
        }
    }

    suspend fun importXtreamAccount(
        name: String,
        server: String,
        user: String,
        pass: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val base = server.trim().trimEnd('/')
            require(base.startsWith("http://") || base.startsWith("https://")) { "Ungültige Server-URL" }
            val apiBase = "$base/player_api.php?username=$user&password=$pass"

            fun categoryMap(json: String?, fallbackName: String): Map<String, String> {
                if (json.isNullOrBlank()) return emptyMap()
                return runCatching {
                    val arr = JSONArray(json)
                    val map = mutableMapOf<String, String>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val id = obj.optString("category_id")
                        val catName = obj.optString("category_name").ifBlank { fallbackName }
                        if (id.isNotBlank()) map[id] = StreamingWorlds.normalizeCategory(catName)
                    }
                    map
                }.getOrDefault(emptyMap())
            }

            val provider = IptvProviderEntity(
                name = name.ifBlank { "Xtream Account" },
                type = ProviderType.XTREAM,
                url = base,
                username = user.trim(),
                password = pass.trim()
            )
            val providerId = dao.insertProvider(provider)
            val allChannels = mutableListOf<ChannelEntity>()
            try {
                // Live categories + streams
                val liveCatMap = categoryMap(fetchJsonString("$apiBase&action=get_live_categories"), "Live TV")
                val liveJson = fetchJsonString("$apiBase&action=get_live_streams")
                if (liveJson != null && liveJson.startsWith("[")) {
                    val arr = JSONArray(liveJson)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val streamId = obj.optString("stream_id")
                        if (streamId.isBlank()) continue
                        val catId = obj.optString("category_id")
                        val group = liveCatMap[catId] ?: "Live TV"
                        val channelName = obj.optString("name", "Sender $streamId")
                        allChannels.add(
                            ChannelEntity(
                                providerId = providerId,
                                streamId = streamId,
                                name = channelName,
                                groupTitle = StreamingWorlds.normalizeCategory(group),
                                logoUrl = obj.optString("stream_icon"),
                                streamUrl = "$base/live/$user/$pass/$streamId.ts",
                                epgChannelId = obj.optString("epg_channel_id"),
                                contentType = ContentType.LIVE,
                                isAdultLocked = StreamingWorlds.isAdultContent(group, channelName)
                            )
                        )
                    }
                }

                // VOD movies
                val vodCatMap = categoryMap(fetchJsonString("$apiBase&action=get_vod_categories"), "Filme")
                val vodJson = fetchJsonString("$apiBase&action=get_vod_streams")
                if (vodJson != null && vodJson.startsWith("[")) {
                    val arr = JSONArray(vodJson)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val streamId = obj.optString("stream_id")
                        if (streamId.isBlank()) continue
                        val ext = obj.optString("container_extension", "mp4").ifBlank { "mp4" }
                        val catId = obj.optString("category_id")
                        val movieName = obj.optString("name", "Film $streamId")
                        val group = vodCatMap[catId] ?: "Filme"
                        allChannels.add(
                            ChannelEntity(
                                providerId = providerId,
                                streamId = streamId,
                                name = movieName,
                                groupTitle = StreamingWorlds.normalizeCategory(group),
                                logoUrl = obj.optString("stream_icon"),
                                streamUrl = "$base/movie/$user/$pass/$streamId.$ext",
                                contentType = ContentType.MOVIE,
                                rating = obj.optString("rating"),
                                releaseYear = obj.optString("year"),
                                isAdultLocked = StreamingWorlds.isAdultContent(group, movieName)
                            )
                        )
                    }
                }

                // Series (first episode per series, like a compact catalog entry)
                val seriesCatMap = categoryMap(fetchJsonString("$apiBase&action=get_series_categories"), "Serien")
                val seriesJson = fetchJsonString("$apiBase&action=get_series")
                if (seriesJson != null && seriesJson.startsWith("[")) {
                    val arr = JSONArray(seriesJson)
                    val limit = minOf(arr.length(), 300)
                    for (i in 0 until limit) {
                        val obj = arr.getJSONObject(i)
                        val seriesId = obj.optString("series_id")
                        if (seriesId.isBlank()) continue
                        val catId = obj.optString("category_id")
                        val seriesTitle = obj.optString("name", "Serie $seriesId")
                        val group = seriesCatMap[catId] ?: "Serien"
                        allChannels.add(
                            ChannelEntity(
                                providerId = providerId,
                                streamId = seriesId,
                                name = "$seriesTitle S01E01",
                                groupTitle = StreamingWorlds.normalizeCategory(group),
                                logoUrl = obj.optString("cover"),
                                streamUrl = "$base/series/$user/$pass/$seriesId.mp4",
                                contentType = ContentType.SERIES,
                                seriesName = seriesTitle,
                                seasonNumber = 1,
                                episodeNumber = 1,
                                plot = obj.optString("plot"),
                                rating = obj.optString("rating"),
                                releaseYear = obj.optString("releaseDate").take(4),
                                isAdultLocked = StreamingWorlds.isAdultContent(group, seriesTitle)
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                dao.deleteProvider(providerId)
                throw e
            }

            if (allChannels.isEmpty()) {
                dao.deleteProvider(providerId)
                error("Xtream-Zugang ergab keine Streams. Zugangsdaten prüfen.")
            }
            dao.insertChannels(allChannels)
            updateProviderCounts(providerId, allChannels)
            runCatching { importXmlTvFromUrl("$base/xmltv.php?username=$user&password=$pass") }
            allChannels.size
        }
    }

    suspend fun importStalkerPortal(name: String, portalUrl: String, mac: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val base = portalUrl.trim().trimEnd('/')
            require(base.isNotBlank()) { "Ungültiges Portal" }
            val provider = IptvProviderEntity(
                name = name.ifBlank { "Stalker Portal" },
                type = ProviderType.STALKER,
                url = base,
                macAddress = mac.trim()
            )
            val providerId = dao.insertProvider(provider)
            val parsed = try {
                // Minimal Stalker handshake + channel list (best effort; portals differ).
                val headers = mapOf("User-Agent" to "Mozilla/5.0", "X-User-Agent" to "Model: MAG250; Link: Ethernet")
                val handshakeUrl = "$base/portal.php?type=stb&action=handshake&token=1&JsHttpRequest=1-xml"
                val handshakeReq = Request.Builder().url(handshakeUrl).apply { headers.forEach { (k, v) -> header(k, v) } }.build()
                val token = client.newCall(handshakeReq).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    JSONObject(text).optJSONObject("js")?.optString("token").orEmpty()
                }
                val channelsUrl = "$base/portal.php?type=itv&action=get_all_channels&JsHttpRequest=1-xml" +
                    if (token.isNotBlank()) "&token=$token" else ""
                val channelsReq = Request.Builder().url(channelsUrl).apply {
                    headers.forEach { (k, v) -> header(k, v) }
                    if (token.isNotBlank()) header("Authorization", "Bearer $token")
                }.build()
                client.newCall(channelsReq).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    val dataArr = JSONObject(text).optJSONObject("js")?.optJSONArray("data") ?: JSONArray()
                    val list = mutableListOf<ChannelEntity>()
                    for (i in 0 until dataArr.length()) {
                        val obj = dataArr.getJSONObject(i)
                        val cmd = obj.optString("cmd").removePrefix("ffmpeg ").trim()
                        if (cmd.isBlank()) continue
                        val chName = obj.optString("name", "Stalker TV")
                        val group = obj.optString("tv_genre_id", "Stalker TV")
                        list.add(
                            ChannelEntity(
                                providerId = providerId,
                                streamId = obj.optString("id"),
                                name = chName,
                                groupTitle = StreamingWorlds.normalizeCategory(group),
                                logoUrl = obj.optString("logo"),
                                streamUrl = cmd,
                                contentType = ContentType.LIVE,
                                isAdultLocked = StreamingWorlds.isAdultContent(group, chName)
                            )
                        )
                    }
                    list
                }
            } catch (e: Exception) {
                dao.deleteProvider(providerId)
                throw e
            }
            if (parsed.isEmpty()) {
                dao.deleteProvider(providerId)
                error("Keine Sender vom Stalker-Portal erhalten.")
            }
            dao.insertChannels(parsed)
            updateProviderCounts(providerId, parsed)
            parsed.size
        }
    }

    suspend fun importXmlTvFromUrl(epgUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(epgUrl.trim()).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("XMLTV HTTP ${resp.code}")
                val stream = resp.body?.byteStream() ?: error("Leere EPG-Antwort")
                val programs = IptvParser.parseXmlTvStream(stream)
                if (programs.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    dao.deleteOldEpg(now - 86_400_000L)
                    dao.deleteFutureEpg(now + 2 * 86_400_000L)
                    dao.insertEpgPrograms(programs)
                }
                programs.size
            }
        }
    }

    suspend fun refreshProvider(provider: IptvProviderEntity): Result<Int> {
        dao.deleteChannelsByProvider(provider.id)
        dao.deleteProvider(provider.id)
        return when (provider.type) {
            ProviderType.M3U -> importM3uFromUrl(provider.name, provider.url, provider.epgUrl)
            ProviderType.XTREAM -> importXtreamAccount(provider.name, provider.url, provider.username, provider.password)
            ProviderType.STALKER -> importStalkerPortal(provider.name, provider.url, provider.macAddress)
            ProviderType.STARTER -> {
                val id = dao.insertProvider(provider.copy(id = 0, lastSyncMillis = System.currentTimeMillis()))
                val starter = IptvParser.starterPublicChannels(id)
                dao.insertChannels(starter)
                dao.insertEpgPrograms(IptvParser.starterEpgPrograms())
                Result.success(starter.size)
            }
        }
    }

    suspend fun deleteProvider(providerId: Long) = withContext(Dispatchers.IO) {
        dao.deleteChannelsByProvider(providerId)
        dao.deleteProvider(providerId)
    }

    suspend fun enrichMissingMetadata(items: List<ChannelEntity>) = withContext(Dispatchers.IO) {
        // Posters/plots prefer the provider's own tvg-logo/cover; nothing to enrich offline.
    }

    private suspend fun updateProviderCounts(providerId: Long, channels: List<ChannelEntity>) {
        val providers = dao.getProvidersOnce()
        val p = providers.firstOrNull { it.id == providerId } ?: return
        dao.updateProvider(
            p.copy(
                lastSyncMillis = System.currentTimeMillis(),
                channelCount = channels.count { it.contentType == ContentType.LIVE },
                vodCount = channels.count { it.contentType == ContentType.MOVIE },
                seriesCount = channels.count { it.contentType == ContentType.SERIES }
            )
        )
    }

    private fun fetchJsonString(url: String): String? {
        return runCatching {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()?.trim()
            }
        }.getOrNull()
    }
}
