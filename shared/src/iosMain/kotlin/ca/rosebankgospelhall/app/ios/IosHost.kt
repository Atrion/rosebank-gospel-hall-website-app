package ca.rosebankgospelhall.app.ios

/**
 * Implemented in Swift (iosApp/iosApp/IosHostImpl.swift). These are the iPhone pieces that
 * use Apple's own screens: the video player, Safari view, share sheet, notifications and
 * background refresh.
 */
interface IosHost {
    val appVersion: String
    val audioEngine: AudioEngine
    fun openVideo(url: String)
    fun openInAppBrowser(url: String)
    fun openExternal(url: String)
    fun share(text: String)
    fun requestNotificationPermission(callback: PermissionCallback)
    fun setNewPostChecks(enabled: Boolean)

    /** 0 follows the phone's setting, 1 light, 2 dark. */
    fun applyTheme(mode: Int)
}

interface PermissionCallback {
    fun onResult(granted: Boolean)
}

/** The system audio player, implemented in Swift with AVPlayer (iosApp/iosApp/AudioEngineImpl.swift). */
interface AudioEngine {
    fun load(url: String, title: String, artist: String, artworkUrl: String?, rate: Float)
    fun play()
    fun pause()
    fun stop()
    fun seek(seconds: Double)
    fun setRate(rate: Float)

    /** True while playing or waiting to play. */
    fun isPlaying(): Boolean
    fun positionSeconds(): Double
    fun durationSeconds(): Double
    fun setListener(listener: AudioEngineListener?)
}

interface AudioEngineListener {
    /** Called when playback starts, pauses or ends, including from the lock screen. */
    fun onStateChanged()
}

/** A new post found by the background check, for the notification. */
data class NewPostInfo(val postId: Int, val title: String, val text: String)
