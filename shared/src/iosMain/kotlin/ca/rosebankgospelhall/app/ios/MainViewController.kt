package ca.rosebankgospelhall.app.ios

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.ComposeUIViewController
import ca.rosebankgospelhall.app.AppViewModel
import ca.rosebankgospelhall.app.NewPostCheck
import ca.rosebankgospelhall.app.data.Prefs
import ca.rosebankgospelhall.app.data.Repository
import ca.rosebankgospelhall.app.platform.NewPostScheduler
import ca.rosebankgospelhall.app.ui.RosebankApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.UIKit.UIViewController

/** Called from Swift to show the app. */
fun MainViewController(host: IosHost): UIViewController {
    val vm = IosApp.viewModel(host)
    val platform = IosPlatform(host)
    return ComposeUIViewController {
        val startPost by IosApp.startPost.collectAsState()
        RosebankApp(
            vm = vm,
            platform = platform,
            startPostId = startPost,
            onStartConsumed = { IosApp.startPost.value = null },
            onTheme = { mode, _ -> host.applyTheme(mode) },
        )
    }
}

/** App-wide pieces that Swift talks to (notification taps and the background check). */
object IosApp {
    internal val startPost = MutableStateFlow<Int?>(null)
    private var vm: AppViewModel? = null
    private val scope = MainScope()

    internal fun viewModel(host: IosHost): AppViewModel = vm ?: AppViewModel(
        repo = Repository(IosTextFileStore()),
        prefs = Prefs(IosKeyValueStore()),
        audio = IosAudioPlayer(host.audioEngine),
        scheduler = NewPostScheduler { on -> host.setNewPostChecks(on) },
    ).also { vm = it }

    /** Opens a post, for example after the user taps a new-post notification. */
    fun openPost(id: Int) {
        if (id > 0) startPost.value = id
    }

    /** Runs the new-post check and reports a post to announce, or null. Called by the background refresh task. */
    fun checkForNewPost(onDone: (NewPostInfo?) -> Unit) {
        scope.launch {
            val post = withContext(Dispatchers.Default) {
                NewPostCheck.run(Repository(IosTextFileStore()), Prefs(IosKeyValueStore()))
            }
            onDone(post?.let { NewPostInfo(it.id, it.title, it.excerpt.ifBlank { "A new post is available." }) })
        }
    }
}
