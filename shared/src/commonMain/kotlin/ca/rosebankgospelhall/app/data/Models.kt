package ca.rosebankgospelhall.app.data

import androidx.compose.ui.text.AnnotatedString
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Instant

object Site {
    const val BASE = "https://rosebankgospelhall.ca"
    const val ADDRESS = "39049 Western Rd, Rosebank, PEI"
    const val PHONE1 = "+1 902 206 1453"
    const val PHONE2 = "+1 902 859 2485"
    const val EMAIL = "bwthib@gmail.com"
    const val REPO_URL = "https://github.com/Atrion/rosebank-gospel-hall-website-app"
    const val PRIVACY_URL = "https://fromgravelhill.ca/rosebank-gospel-hall-app/privacy/"
    const val LIVE_URL = "https://www.youtube.com/@brodyt983/live"
    const val DEVELOPER = "From Gravel Hill Enterprises"
    const val DEVELOPER_URL = "https://fromgravelhill.ca/"
    const val YOUTUBE = "https://www.youtube.com/@brodyt983/"
    const val LOGO = "https://i0.wp.com/rosebankgospelhall.ca/wp-content/uploads/2026/04/Rosebank_logo_trans-1.png?fit=270%2C270&ssl=1"
}

sealed interface LiveStatus {
    data class Live(val videoId: String) : LiveStatus
    data object Offline : LiveStatus
    data object Unknown : LiveStatus
}

data class Term(val id: Int, val name: String, val slug: String, val taxonomy: String)

data class Post(
    val id: Int,
    val title: String,
    val excerpt: String,
    val contentHtml: String,
    val link: String,
    val dateMillis: Long,
    val imageUrl: String?,
    val author: String?,
    val terms: List<Term>,
) {
    fun has(slug: String) = terms.any { it.slug.equals(slug, ignoreCase = true) }
    val isAudio get() = has("audio")
    val isVideo get() = has("videos") || has("video")
    fun matches(slug: String) = when {
        slug.isBlank() -> true
        slug == "videos" -> isVideo
        else -> has(slug)
    }
    val label: String?
        get() = terms.firstOrNull { it.taxonomy == "category" && !it.slug.equals("uncategorized", true) }?.name
            ?: terms.firstOrNull { !it.slug.equals("uncategorized", true) }?.name
    val dateText: String
        get() = DATE_FMT.format(
            Instant.fromEpochMilliseconds(dateMillis).toLocalDateTime(TimeZone.of("America/Halifax")).date,
        )
}

// Shown as, for example, "Dec 7, 2026".
private val DATE_FMT = LocalDate.Format {
    monthName(MonthNames.ENGLISH_ABBREVIATED)
    char(' ')
    day(padding = Padding.NONE)
    chars(", ")
    year()
}

data class PageData(val title: String, val html: String, val scraped: Boolean = false)

sealed interface Block {
    data class Para(val text: AnnotatedString) : Block
    data class Heading(val level: Int, val text: AnnotatedString) : Block
    data class Quote(val text: AnnotatedString) : Block
    data class Bullet(val marker: String, val text: AnnotatedString) : Block
    data class Caption(val text: AnnotatedString) : Block
    data class Image(val url: String, val alt: String?) : Block
    data class Audio(val url: String, val title: String?) : Block
    data class Video(val url: String, val thumb: String?, val label: String) : Block
    data class Button(val label: String, val url: String) : Block
    data object Divider : Block
}

// Saved post list format (unchanged from earlier versions, so saved posts carry over).
fun Post.toJson(): JsonObject = buildJsonObject {
    put("id", id); put("title", title); put("excerpt", excerpt); put("content", contentHtml)
    put("link", link); put("date", dateMillis); put("image", imageUrl ?: ""); put("author", author ?: "")
    put(
        "terms",
        buildJsonArray {
            terms.forEach {
                add(buildJsonObject { put("id", it.id); put("name", it.name); put("slug", it.slug); put("tax", it.taxonomy) })
            }
        },
    )
}

fun postFromJson(o: JsonObject): Post {
    val ta = o.arr("terms") ?: JsonArray(emptyList())
    val terms = ta.mapNotNull { it as? JsonObject }.map { t ->
        Term(t.int("id"), t.str("name"), t.str("slug"), t.str("tax"))
    }
    return Post(
        id = o.reqInt("id"), title = o.str("title"), excerpt = o.str("excerpt"),
        contentHtml = o.str("content"), link = o.str("link"), dateMillis = o.long("date"),
        imageUrl = o.str("image").ifBlank { null }, author = o.str("author").ifBlank { null },
        terms = terms,
    )
}
