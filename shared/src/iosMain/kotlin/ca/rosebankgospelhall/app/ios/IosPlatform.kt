package ca.rosebankgospelhall.app.ios

import ca.rosebankgospelhall.app.platform.PlatformActions
import io.ktor.http.encodeURLParameter

/** iPhone versions of the phone actions used by the shared screens. */
class IosPlatform(private val host: IosHost) : PlatformActions {
    override val appVersion: String get() = host.appVersion

    override fun openVideo(url: String) = host.openVideo(url)

    override fun openInAppBrowser(url: String) = host.openInAppBrowser(url)

    override fun openExternal(url: String) = host.openExternal(url)

    override fun openMap(address: String) = host.openExternal("https://maps.apple.com/?q=" + address.encodeURLParameter())

    override fun dial(number: String) = host.openExternal("tel:" + number.filter { it.isDigit() || it == '+' })

    override fun email(address: String) = host.openExternal("mailto:$address")

    override fun share(title: String, text: String) = host.share(text)

    override fun requestNotificationPermission(onResult: (Boolean) -> Unit) =
        host.requestNotificationPermission(object : PermissionCallback {
            override fun onResult(granted: Boolean) = onResult(granted)
        })
}
