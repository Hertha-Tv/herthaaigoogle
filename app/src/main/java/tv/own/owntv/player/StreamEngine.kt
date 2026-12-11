package tv.own.owntv.player

/** Playback engine selection, mirroring the reference app's player layer. */
enum class StreamEngineMode {
    EXO,
    MPV
}

object StreamEngineSelector {
    fun modeFor(preference: String): StreamEngineMode =
        if (preference == "MPV") StreamEngineMode.MPV else StreamEngineMode.EXO
}
