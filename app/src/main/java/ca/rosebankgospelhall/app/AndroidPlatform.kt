package ca.rosebankgospelhall.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.ContextCompat
import ca.rosebankgospelhall.app.platform.PlatformActions

/** Android versions of the phone actions used by the shared screens. Create it in onCreate. */
class AndroidPlatform(private val activity: ComponentActivity) : PlatformActions {
    private var pendingPermission: ((Boolean) -> Unit)? = null
    private val permissionLauncher =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            pendingPermission?.invoke(granted)
            pendingPermission = null
        }

    override val appVersion: String by lazy {
        runCatching { activity.packageManager.getPackageInfo(activity.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    private fun safeStart(intent: Intent) {
        try { activity.startActivity(intent) } catch (_: Exception) {}
    }

    override fun openVideo(url: String) {
        safeStart(Intent(activity, VideoActivity::class.java).putExtra(VideoActivity.EXTRA_URL, url))
    }

    override fun openInAppBrowser(url: String) {
        val scheme = Uri.parse(url).scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return
        try {
            CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(activity, Uri.parse(url))
        } catch (_: Exception) {
            safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    override fun openExternal(url: String) = safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    override fun openMap(address: String) =
        safeStart(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(address))))

    override fun dial(number: String) =
        safeStart(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number.filter { it.isDigit() || it == '+' })))

    override fun email(address: String) = safeStart(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")))

    override fun share(title: String, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        safeStart(Intent.createChooser(send, null))
    }

    override fun requestNotificationPermission(onResult: (Boolean) -> Unit) {
        val needsPermission = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingPermission = onResult
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onResult(true)
        }
    }
}
