package ca.rosebankgospelhall.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ca.rosebankgospelhall.app.AppViewModel
import ca.rosebankgospelhall.app.data.Repository
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import ca.rosebankgospelhall.app.platform.LocalPlatform
import ca.rosebankgospelhall.app.platform.PlatformActions

/**
 * The whole app, shared by Android and iPhone.
 * [onTheme] lets each phone match its status bar to the chosen theme (mode 0 system, 1 light, 2 dark).
 */
@Composable
fun RosebankApp(
    vm: AppViewModel,
    platform: PlatformActions,
    startPostId: Int?,
    onStartConsumed: () -> Unit,
    onTheme: (mode: Int, dark: Boolean) -> Unit = { _, _ -> },
) {
    // Pictures load through the app's own HTTP client on both phones.
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context)
            .components { add(KtorNetworkFetcherFactory(httpClient = Repository.sharedClient)) }
            .build()
    }
    val mode by vm.themeMode.collectAsState()
    val scale by vm.textScale.collectAsState()
    val dark = when (mode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    SideEffect { onTheme(mode, dark) }
    RosebankTheme(dark) {
        CompositionLocalProvider(LocalReadScale provides scale, LocalPlatform provides platform) {
            AppRoot(vm, startPostId, onStartConsumed)
        }
    }
}
