package ca.rosebankgospelhall.app.data

import ca.rosebankgospelhall.app.platform.TextFileStore
import ca.rosebankgospelhall.app.platform.createHttpClient
import ca.rosebankgospelhall.app.platform.platformTag
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.parser.Parser
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.toInstant
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

class HttpException(val code: Int) : Exception("HTTP $code")

class Repository(private val files: TextFileStore, private val client: HttpClient = sharedClient) {

    private suspend fun get(url: String): String {
        val r = client.get(url) { header("User-Agent", "RosebankGospelHallApp/1.0 ($platformTag)") }
        if (!r.status.isSuccess()) throw HttpException(r.status.value)
        return r.bodyAsText()
    }

    /** Fetches every post. Uses the WordPress REST API, falling back to the RSS feed. */
    suspend fun fetchPosts(): List<Post> = withContext(Dispatchers.IO) {
        val posts = try { viaRest() } catch (e: Exception) { viaRss() }
        if (posts.isEmpty()) throw Exception("No posts found")
        val sorted = posts.sortedByDescending { it.dateMillis }
        runCatching { files.write(CACHE, JsonArray(sorted.map { it.toJson() }).toString()) }
        sorted
    }

    fun cached(): List<Post> = runCatching {
        val text = files.read(CACHE) ?: return emptyList()
        parseJson(text).jsonArray.map { postFromJson(it.jsonObject) }
    }.getOrDefault(emptyList())

    /** Asks YouTube whether the channel is broadcasting live right now. One request, only when the user opens Live. */
    suspend fun liveStatus(): LiveStatus = withContext(Dispatchers.IO) {
        try {
            val r = client.get(Site.LIVE_URL) {
                header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36")
                header("Accept-Language", "en-US,en;q=0.9")
                header("Cookie", "SOCS=CAI")
            }
            if (!r.status.isSuccess()) return@withContext LiveStatus.Unknown
            val html = r.bodyAsText()
            val live = Regex("\"liveBroadcastDetails\"\\s*:\\s*\\{[^}]*\"isLiveNow\"\\s*:\\s*true").containsMatchIn(html)
            if (live) {
                val id = Regex("<link rel=\"canonical\" href=\"https://www\\.youtube\\.com/watch\\?v=([A-Za-z0-9_-]{11})\"")
                    .find(html)?.groupValues?.get(1)
                    ?: Regex("\"videoDetails\"\\s*:\\s*\\{\\s*\"videoId\"\\s*:\\s*\"([A-Za-z0-9_-]{11})\"")
                        .find(html)?.groupValues?.get(1)
                if (id != null) LiveStatus.Live(id) else LiveStatus.Unknown
            } else if (html.contains("ytInitialData") || html.contains("ytInitialPlayerResponse")) {
                LiveStatus.Offline
            } else {
                LiveStatus.Unknown
            }
        } catch (e: Exception) {
            LiveStatus.Unknown
        }
    }

    /** How long ago the saved post list was written (very large if there is none). */
    fun cacheAgeMs(): Long = files.ageMs(CACHE)

    /** Fetches only the newest post, as a very small request, for the new-post check. */
    suspend fun latestPost(): Post? = withContext(Dispatchers.IO) {
        try {
            val arr = parseJson(
                get("${Site.BASE}/wp-json/wp/v2/posts?per_page=1&orderby=date&order=desc&_fields=id,date_gmt,title,excerpt,link"),
            ).jsonArray
            val o = arr.firstOrNull()?.jsonObject ?: return@withContext null
            Post(
                id = o.reqInt("id"),
                title = text(o.rendered("title")),
                excerpt = text(o.rendered("excerpt")),
                contentHtml = "", link = o.str("link"), dateMillis = gmtMillis(o.str("date_gmt")),
                imageUrl = null, author = null, terms = emptyList(),
            )
        } catch (e: Exception) {
            val item = Ksoup.parse(get("${Site.BASE}/feed/"), parser = Parser.xmlParser(), baseUri = "").select("item").firstOrNull()
                ?: return@withContext null
            val link = item.selectFirst("link")?.text().orEmpty()
            Post(
                id = link.hashCode() and 0x7fffffff,
                title = text(item.selectFirst("title")?.text().orEmpty()),
                excerpt = text(item.selectFirst("description")?.text().orEmpty()),
                contentHtml = "", link = link,
                dateMillis = rfcMillis(item.selectFirst("pubDate")?.text().orEmpty()),
                imageUrl = null, author = null, terms = emptyList(),
            )
        }
    }

    private fun textLength(html: String) = Ksoup.parse(html).text().length

    /**
     * Loads a site page. Tries the WordPress API first; if that returns little or nothing
     * (page builders often do), reads the live page and keeps only its main content.
     * The last good copy is kept on the phone for offline use.
     */
    suspend fun fetchPage(slug: String): PageData = withContext(Dispatchers.IO) {
        val saved = "page_$slug.json"
        val rest = runCatching {
            val o = parseJson(get("${Site.BASE}/wp-json/wp/v2/pages?slug=$slug&_fields=title,content,link"))
                .jsonArray[0].jsonObject
            PageData(text(o.rendered("title")), o.rendered("content"))
        }.getOrNull()
        var result = rest?.takeIf { textLength(it.html) >= 60 }
        if (result == null) {
            result = runCatching { scrapePage(slug) }.getOrNull()?.takeIf { textLength(it.html) >= 20 }
        }
        if (result == null) result = rest?.takeIf { textLength(it.html) >= 20 }
        val good = result
        if (good != null) {
            runCatching {
                files.write(saved, buildJsonObject { put("t", good.title); put("h", good.html); put("s", good.scraped) }.toString())
            }
            return@withContext good
        }
        runCatching {
            val o = parseJson(files.read(saved)!!).jsonObject
            PageData(o.str("t"), o.str("h"), o.bool("s"))
        }.getOrElse { throw Exception("Page unavailable") }
    }

    private suspend fun scrapePage(slug: String): PageData {
        val url = "${Site.BASE}/$slug/"
        val doc = Ksoup.parse(get(url), url)
        val title = doc.title().substringBefore(" - ")
        // Prefer the page's own content area; links and lists inside it are kept.
        val specific = doc.selectFirst(".wp-block-post-content")
            ?: doc.selectFirst(".entry-content")
            ?: doc.selectFirst("[class*=post-content]")
            ?: doc.selectFirst("main")
        val el = if (specific != null) {
            specific.select("script,style,noscript,form,svg,[class*=footer],[id*=footer]").remove()
            specific
        } else {
            doc.select(
                "header,footer,nav,aside,script,style,noscript,form,svg,[role=navigation]," +
                    "[class*=navigation],[class*=menu],[class*=footer],[id*=footer],[class*=header],[id*=header]",
            ).remove()
            doc.selectFirst(".wp-site-blocks") ?: doc.body()
        }
        return PageData(title, el.html(), scraped = true)
    }

    /** Reads the live post page and returns any videos on it (used when the API content has none). */
    suspend fun liveMedia(url: String): List<Block.Video> = withContext(Dispatchers.IO) {
        val doc = Ksoup.parse(get(url), url)
        doc.select("header,footer,nav,aside").remove()
        val main = doc.selectFirst("main") ?: doc.body()
        MediaScan.scan(main.outerHtml()).take(3)
    }

    // ---- WordPress REST ----

    private suspend fun viaRest(): List<Post> {
        val out = mutableListOf<Post>()
        for (page in 1..6) {
            val body = try {
                get("${Site.BASE}/wp-json/wp/v2/posts?per_page=50&page=$page&_embed=wp:term,wp:featuredmedia,author")
            } catch (e: HttpException) {
                if (page > 1 && e.code == 400) break else throw e
            }
            val arr = parseJson(body).jsonArray
            for (el in arr) out += parseWp(el.jsonObject)
            if (arr.size < 50) break
        }
        return out
    }

    private fun parseWp(o: JsonObject): Post {
        val emb = o.obj("_embedded")
        val terms = mutableListOf<Term>()
        val groups = emb?.arr("wp:term")
        if (groups != null) {
            for (g in groups) {
                val list = g as? JsonArray ?: continue
                for (item in list) {
                    val t = item as? JsonObject ?: continue
                    terms += Term(t.int("id"), text(t.str("name")), t.str("slug"), t.str("taxonomy"))
                }
            }
        }
        val content = o.rendered("content")
        val featured = (emb?.arr("wp:featuredmedia")?.firstOrNull() as? JsonObject)?.str("source_url").orEmpty()
        val image = featured
            .ifBlank { Ksoup.parse(content).selectFirst("img")?.attr("src").orEmpty() }
            .ifBlank { MediaScan.thumbFor(content).orEmpty() }
            .ifBlank { null }
        val author = (emb?.arr("author")?.firstOrNull() as? JsonObject)?.str("name")?.ifBlank { null }
        val excerpt = text(o.rendered("excerpt")).replace(Regex("\\s*\\[…\\]\\s*$"), "…")
        return Post(
            id = o.reqInt("id"),
            title = text(o.rendered("title")),
            excerpt = excerpt,
            contentHtml = content,
            link = o.str("link"),
            dateMillis = gmtMillis(o.str("date_gmt")),
            imageUrl = image,
            author = author,
            terms = terms,
        )
    }

    // ---- RSS fallback ----

    private suspend fun viaRss(): List<Post> {
        val out = mutableListOf<Post>()
        for (page in 1..3) {
            val xml = try {
                get("${Site.BASE}/feed/?paged=$page")
            } catch (e: HttpException) {
                if (page > 1) break else throw e
            }
            val items = Ksoup.parse(xml, parser = Parser.xmlParser(), baseUri = "").select("item")
            if (items.isEmpty()) break
            for (item in items) {
                val link = item.selectFirst("link")?.text().orEmpty()
                val summary = item.selectFirst("description")?.text().orEmpty()
                val content = item.selectFirst("content|encoded")?.text() ?: summary
                out += Post(
                    id = link.hashCode() and 0x7fffffff,
                    title = text(item.selectFirst("title")?.text().orEmpty()),
                    excerpt = text(summary).replace(Regex("\\s*\\[…\\]\\s*$"), "…"),
                    contentHtml = content,
                    link = link,
                    dateMillis = rfcMillis(item.selectFirst("pubDate")?.text().orEmpty()),
                    imageUrl = Ksoup.parse(content).selectFirst("img")?.attr("src")?.ifBlank { null } ?: MediaScan.thumbFor(content),
                    author = item.selectFirst("dc|creator")?.text()?.ifBlank { null },
                    terms = item.select("category").map {
                        Term(0, it.text(), it.text().lowercase().replace(' ', '-'), "category")
                    },
                )
            }
            if (items.size < 10) break
        }
        return out
    }

    companion object {
        private const val CACHE = "posts_cache.json"

        /** One HTTP client for the whole app. */
        val sharedClient: HttpClient by lazy { createHttpClient() }

        /** Plain text of an HTML snippet. */
        internal fun text(html: String): String = Ksoup.parse(html).text()

        /** WordPress date_gmt (for example 2026-04-12T15:30:00) as milliseconds. */
        internal fun gmtMillis(gmt: String): Long =
            runCatching { LocalDateTime.parse(gmt).toInstant(TimeZone.UTC).toEpochMilliseconds() }.getOrDefault(0L)

        /** RSS pubDate (for example Sun, 12 Apr 2026 15:30:00 +0000) as milliseconds. */
        internal fun rfcMillis(date: String): Long =
            runCatching {
                DateTimeComponents.Formats.RFC_1123.parse(date.trim()).toInstantUsingOffset().toEpochMilliseconds()
            }.getOrDefault(0L)
    }
}
