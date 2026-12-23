package ca.rosebankgospelhall.app.ios

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ca.rosebankgospelhall.app.platform.AudioPlayer
import ca.rosebankgospelhall.app.platform.nextSpeed

/** Compose-friendly wrapper around the Swift audio engine, matching the Android player. */
class IosAudioPlayer(private val engine: AudioEngine) : AudioPlayer {
    override var currentUrl by mutableStateOf<String?>(null); private set
    override var title by mutableStateOf(""); private set
    override var postId by mutableStateOf<Int?>(null); private set
    override var isPlaying by mutableStateOf(false); private set
    override var positionMs by mutableLongStateOf(0L); private set
    override var durationMs by mutableLongStateOf(0L); private set
    override var speed by mutableFloatStateOf(1f); private set

    init {
        engine.setListener(object : AudioEngineListener {
            override fun onStateChanged() {
                isPlaying = engine.isPlaying()
                tick()
            }
        })
    }

    override fun play(url: String, title: String, art: String?, postId: Int?) {
        if (currentUrl == url) { toggle(); return }
        engine.load(url, title, "Rosebank Gospel Hall", art, speed)
        currentUrl = url
        this.title = title
        this.postId = postId
        positionMs = 0L
        durationMs = 0L
        isPlaying = true
    }

    override fun toggle() {
        if (currentUrl == null) return
        if (engine.isPlaying()) engine.pause() else engine.play()
        isPlaying = engine.isPlaying()
    }

    override fun seekTo(ms: Long) {
        engine.seek(ms / 1000.0)
        positionMs = ms
    }

    override fun skip(deltaMs: Long) {
        if (currentUrl == null) return
        val max = if (durationMs > 0) durationMs else Long.MAX_VALUE
        seekTo(((engine.positionSeconds() * 1000).toLong() + deltaMs).coerceIn(0L, max))
    }

    override fun cycleSpeed() {
        speed = nextSpeed(speed)
        engine.setRate(speed)
    }

    override fun stop() {
        engine.stop()
        currentUrl = null
        isPlaying = false
        positionMs = 0L
        durationMs = 0L
    }

    override fun tick() {
        if (currentUrl == null) return
        positionMs = (engine.positionSeconds() * 1000).toLong().coerceAtLeast(0L)
        val d = engine.durationSeconds()
        if (d.isFinite() && d > 0) durationMs = (d * 1000).toLong()
    }

    override fun release() {
        engine.setListener(null)
        engine.stop()
    }
}
