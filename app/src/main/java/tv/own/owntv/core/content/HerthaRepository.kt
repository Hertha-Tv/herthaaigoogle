package tv.own.owntv.core.content

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class HerthaMatch(
    val competition: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeGoals: Int?,
    val awayTeamGoals: Int?,
    val dateTimeIso: String,
    val isLive: Boolean,
    val isFinished: Boolean,
    val suggestedBroadcastHint: String = ""
) {
    // Convenience alias used by older call sites.
    val awayGoals: Int? get() = awayTeamGoals
}

data class HerthaMatchcenterData(
    val matches: List<HerthaMatch>,
    val displayName: String = "Hertha BSC"
)

/** Minimal OpenLigaDB client for Hertha BSC fixtures (no API key). */
class HerthaRepository {
    private val client = HttpClientProvider.client

    suspend fun fetchMatchcenter(): HerthaMatchcenterData? = withContext(Dispatchers.IO) {
        runCatching {
            val teamsUrl = "https://api.openligadb.de/get-teamgroupbyteamname/bl1/2024/Hertha%20BSC"
            // Fallback: current bl2/bl1 season endpoints may rotate; try a couple of known routes.
            val urls = listOf(
                "https://api.openligadb.de/getmatchdata/bl1/2024",
                "https://api.openligadb.de/getmatchdata/bl2/2024",
                "https://api.openligadb.de/getmatchdata/bl1/2025",
                "https://api.openligadb.de/getmatchdata/bl2/2025"
            )
            var matches: List<HerthaMatch> = emptyList()
            for (url in urls) {
                val req = Request.Builder().url(url).build()
                val text = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null else resp.body?.string()
                } ?: continue
                val parsed = parseMatches(text)
                if (parsed.isNotEmpty()) {
                    matches = parsed
                    break
                }
            }
            if (matches.isEmpty()) null else HerthaMatchcenterData(matches)
        }.getOrNull()
    }

    private fun parseMatches(text: String): List<HerthaMatch> {
        val arr = JSONArray(text)
        val out = mutableListOf<HerthaMatch>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val home = obj.optJSONObject("team1")?.optString("teamName").orEmpty()
            val away = obj.optJSONObject("team2")?.optString("teamName").orEmpty()
            if (!(home.contains("Hertha", true) || away.contains("Hertha", true))) continue
            val result = obj.optJSONObject("matchResults")
            val homeGoals = if (result != null && !result.isNull("pointsTeam1")) result.optInt("pointsTeam1") else null
            val awayGoals = if (result != null && !result.isNull("pointsTeam2")) result.optInt("pointsTeam2") else null
            val finished = obj.optBoolean("matchIsFinished", false)
            val live = obj.optBoolean("matchIsLive", false)
            out += HerthaMatch(
                competition = obj.optJSONObject("leagueShortName")?.optString("leagueName").orEmpty().ifBlank { "Bundesliga" },
                homeTeam = home,
                awayTeam = away,
                homeGoals = homeGoals,
                awayTeamGoals = awayGoals,
                dateTimeIso = obj.optString("matchDateTime"),
                isLive = live,
                isFinished = finished,
                suggestedBroadcastHint = "Sky / DAZN / Livestream deines Anbieters"
            )
        }
        return out
    }
}
