package ca.rosebankgospelhall.app.platform

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Things each phone does in its own way: opening the video player, the browser, the dialer,
 * maps and mail, the share sheet and the notification permission question.
 * Android and iPhone each supply their own version.
 */
interface PlatformActions {
    /** The app version shown in Settings, for example 1.7.2. */
    val appVersion: String

    /** Opens the full-screen in-app video player. */
    fun openVideo(url: String)

    /** Opens a web page inside the app (Custom Tab on Android, Safari view on iPhone). */
    fun openInAppBrowser(url: String)

    /** Hands a link to the phone, for example a YouTube link to the YouTube app. */
    fun openExternal(url: String)

    fun openMap(address: String)
    fun dial(number: String)
    fun email(address: String)
    fun share(title: String, text: String)

    /** Asks for permission to show notifications. Calls back with true when allowed. */
    fun requestNotificationPermission(onResult: (Boolean) -> Unit)
}

val LocalPlatform = staticCompositionLocalOf<PlatformActions> { error("No platform actions provided") }

/** Turns the periodic new-post check on or off (WorkManager on Android, background refresh on iPhone). */
fun interface NewPostScheduler {
    fun setEnabled(enabled: Boolean)
}
