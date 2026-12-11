package tv.own.owntv.core.nav

import kotlinx.serialization.Serializable

@Serializable
sealed interface OwnRoute {
    @Serializable data object Home : OwnRoute
    @Serializable data object LiveTv : OwnRoute
    @Serializable data object HerthaMatchcenter : OwnRoute
    @Serializable data object MediaLibrary : OwnRoute
    @Serializable data object Movies : OwnRoute
    @Serializable data object Series : OwnRoute
    @Serializable data object Search : OwnRoute
    @Serializable data object RecordingsMultiview : OwnRoute
    @Serializable data object Settings : OwnRoute

    @Serializable
    data class Player(
        val channelId: Long = -1L,
        val directUrl: String = "",
        val title: String = ""
    ) : OwnRoute

    @Serializable
    data class YouTubePlayer(
        val videoId: String,
        val title: String,
        val channelName: String
    ) : OwnRoute
}
