package ca.rosebankgospelhall.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import ca.rosebankgospelhall.app.data.Prefs
import ca.rosebankgospelhall.app.data.Repository
import ca.rosebankgospelhall.app.platform.AndroidKeyValueStore
import ca.rosebankgospelhall.app.platform.AndroidTextFileStore
import ca.rosebankgospelhall.app.platform.NewPostScheduler
import ca.rosebankgospelhall.app.ui.RosebankApp

class MainActivity : ComponentActivity() {
    private val startPost = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val platform = AndroidPlatform(this)
        startPost.value = intent.getIntExtra("postId", -1).takeIf { it > 0 }
        setContent {
            val vm: AppViewModel = viewModel {
                val app = applicationContext
                AppViewModel(
                    repo = Repository(AndroidTextFileStore(app)),
                    prefs = Prefs(AndroidKeyValueStore(app)),
                    audio = AudioController(app),
                    scheduler = NewPostScheduler { on -> if (on) NewPostWorker.schedule(app) else NewPostWorker.cancel(app) },
                )
            }
            RosebankApp(
                vm = vm,
                platform = platform,
                startPostId = startPost.value,
                onStartConsumed = { startPost.value = null },
                onTheme = { _, dark ->
                    val style = if (dark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        startPost.value = intent.getIntExtra("postId", -1).takeIf { it > 0 }
    }
}
