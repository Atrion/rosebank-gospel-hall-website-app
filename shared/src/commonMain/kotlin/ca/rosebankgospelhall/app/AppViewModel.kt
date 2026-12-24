package ca.rosebankgospelhall.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.rosebankgospelhall.app.data.PageData
import ca.rosebankgospelhall.app.data.Post
import ca.rosebankgospelhall.app.data.Prefs
import ca.rosebankgospelhall.app.data.Repository
import ca.rosebankgospelhall.app.platform.AudioPlayer
import ca.rosebankgospelhall.app.platform.NewPostScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(
    private val repo: Repository,
    private val prefs: Prefs,
    val audio: AudioPlayer,
    private val scheduler: NewPostScheduler,
) : ViewModel() {
    private val pages = HashMap<String, PageData>()

    val posts = MutableStateFlow<List<Post>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val bookmarks = MutableStateFlow(prefs.bookmarks)
    val themeMode = MutableStateFlow(prefs.themeMode)
    val textScale = MutableStateFlow(prefs.textScale)
    val notify = MutableStateFlow(prefs.notify)
    val promptDismissed = MutableStateFlow(prefs.promptDismissed)
    // Stays on the Home screen until the user closes it.
    val showWelcome = MutableStateFlow(!prefs.welcomeDismissed)

    init {
        if (prefs.notify) scheduler.setEnabled(true)
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { repo.cached() }
            if (posts.value.isEmpty()) posts.value = cached
            // Skip the full download if the saved list is only a few minutes old (pull down to refresh any time).
            val age = withContext(Dispatchers.IO) { repo.cacheAgeMs() }
            if (cached.isEmpty() || age > 10 * 60 * 1000L) refresh()
        }
    }

    fun refresh() {
        if (loading.value) return
        viewModelScope.launch {
            loading.value = true
            try {
                val fresh = repo.fetchPosts()
                posts.value = fresh
                error.value = null
                val newest = fresh.maxOfOrNull { it.dateMillis } ?: 0L
                if (newest > prefs.lastSeenMillis) prefs.lastSeenMillis = newest
            } catch (e: Exception) {
                error.value = if (posts.value.isEmpty()) {
                    "Couldn't load posts. Check your connection and try again."
                } else {
                    "You're offline. Showing posts saved on this device."
                }
            } finally {
                loading.value = false
            }
        }
    }

    suspend fun loadPage(slug: String): PageData =
        pages[slug] ?: repo.fetchPage(slug).also { pages[slug] = it }

    suspend fun liveMedia(url: String) = repo.liveMedia(url)

    suspend fun liveStatus() = repo.liveStatus()

    fun toggleBookmark(id: Int) {
        val next = if (id in bookmarks.value) bookmarks.value - id else bookmarks.value + id
        prefs.bookmarks = next
        bookmarks.value = next
    }

    fun setTheme(mode: Int) { prefs.themeMode = mode; themeMode.value = mode }
    fun setTextScale(v: Float) { prefs.textScale = v; textScale.value = v }
    fun dismissWelcome() { prefs.welcomeDismissed = true; showWelcome.value = false }
    fun dismissPrompt() { prefs.promptDismissed = true; promptDismissed.value = true }

    fun setNotify(on: Boolean) {
        prefs.notify = on
        notify.value = on
        scheduler.setEnabled(on)
    }

    override fun onCleared() {
        audio.release()
        super.onCleared()
    }
}
