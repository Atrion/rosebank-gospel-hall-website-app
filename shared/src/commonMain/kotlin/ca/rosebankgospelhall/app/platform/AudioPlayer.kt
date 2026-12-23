package ca.rosebankgospelhall.app.platform

/**
 * The audio message player. The values are Compose state, so screens update when they change.
 * Android plays through a background media service; iPhone through the system audio player.
 */
interface AudioPlayer {
    val currentUrl: String?
    val title: String
    val postId: Int?
    val isPlaying: Boolean
    val positionMs: Long
    val durationMs: Long
    val speed: Float

    fun play(url: String, title: String, art: String?, postId: Int?)
    fun toggle()
    fun seekTo(ms: Long)
    fun skip(deltaMs: Long)
    fun cycleSpeed()
    fun stop()

    /** Reads the current position and length from the player. */
    fun tick()
    fun release()
}

/** The next playback speed after [current]: 1, 1.25, 1.5, 2, then back to 1. */
fun nextSpeed(current: Float): Float = when (current) {
    1f -> 1.25f
    1.25f -> 1.5f
    1.5f -> 2f
    else -> 1f
}
