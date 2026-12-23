package ca.rosebankgospelhall.app.data

import ca.rosebankgospelhall.app.NewPostCheck
import ca.rosebankgospelhall.app.platform.MemoryStore
import ca.rosebankgospelhall.app.platform.TextFileStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class MemoryFiles : TextFileStore {
    val files = HashMap<String, String>()
    override fun read(name: String) = files[name]
    override fun write(name: String, text: String) { files[name] = text }
    override fun ageMs(name: String) = if (name in files) 0L else Long.MAX_VALUE
}

class RepositoryTest {
    private val postsJson = """[
      {"id":101,"date_gmt":"2026-12-06T15:00:00","link":"https://rosebankgospelhall.ca/two-men/",
       "title":{"rendered":"Two Men &amp; Two Prayers"},"excerpt":{"rendered":"<p>Luke 18 [&hellip;]</p>"},
       "content":{"rendered":"<p>Text</p><iframe src=\"https://www.youtube.com/embed/dQw4w9WgXcQ\"></iframe>"},
       "_embedded":{"wp:term":[[{"id":5,"name":"Videos","slug":"videos","taxonomy":"category"}]],
                    "author":[{"name":"Brody"}]}},
      {"id":100,"date_gmt":"2026-11-29T15:00:00","link":"https://rosebankgospelhall.ca/grace/",
       "title":{"rendered":"Grace"},"excerpt":{"rendered":"<p>Saved</p>"},"content":{"rendered":"<p>Hi</p>"},
       "_embedded":{"wp:featuredmedia":[{"source_url":"https://rosebankgospelhall.ca/a.jpg"}]}}
    ]"""

    private val latestJson = """[{"id":101,"date_gmt":"2026-12-06T15:00:00","link":"https://rosebankgospelhall.ca/two-men/",
       "title":{"rendered":"Two Men &amp; Two Prayers"},"excerpt":{"rendered":"<p>Luke 18</p>"}}]"""

    private fun client() = HttpClient(MockEngine { request ->
        val url = request.url.toString()
        val body = when {
            "per_page=1&" in url -> latestJson
            "/wp-json/wp/v2/posts" in url -> postsJson
            else -> "[]"
        }
        respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
    })

    @Test
    fun fetchesAndSavesPosts() = runTest {
        val files = MemoryFiles()
        val repo = Repository(files, client())
        val posts = repo.fetchPosts()
        assertEquals(listOf(101, 100), posts.map { it.id })
        val first = posts[0]
        assertEquals("Two Men & Two Prayers", first.title)
        assertEquals("Luke 18…", first.excerpt)
        assertEquals("Brody", first.author)
        assertEquals(true, first.isVideo)
        assertEquals("https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg", first.imageUrl)
        assertEquals("https://rosebankgospelhall.ca/a.jpg", posts[1].imageUrl)
        assertNotNull(files.files["posts_cache.json"])
        assertEquals(posts, repo.cached())
    }

    @Test
    fun announcesOnlyNewerPosts() = runTest {
        val repo = Repository(MemoryFiles(), client())
        val prefs = Prefs(MemoryStore())
        prefs.notify = true
        // First check only remembers the newest date.
        assertNull(NewPostCheck.run(repo, prefs))
        assertEquals(Repository.gmtMillis("2026-12-06T15:00:00"), prefs.lastSeenMillis)
        // A later check with an older remembered date announces the post.
        prefs.lastSeenMillis = Repository.gmtMillis("2026-12-01T00:00:00")
        assertEquals(101, NewPostCheck.run(repo, prefs)?.id)
        // Alerts off: nothing is checked.
        prefs.notify = false
        prefs.lastSeenMillis = 1L
        assertNull(NewPostCheck.run(repo, prefs))
    }
}
