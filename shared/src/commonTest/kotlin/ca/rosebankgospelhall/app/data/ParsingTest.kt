package ca.rosebankgospelhall.app.data

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ParsingTest {
    @Test
    fun findsYouTubeIds() {
        assertEquals("dQw4w9WgXcQ", HtmlParser.youtubeId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", HtmlParser.youtubeId("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", HtmlParser.youtubeId("https://www.youtube.com/embed/dQw4w9WgXcQ?rel=0"))
        assertNull(HtmlParser.youtubeId("https://rosebankgospelhall.ca/"))
    }

    @Test
    fun scansVideosOnce() {
        val html = """
            <iframe src="https://www.youtube.com/embed/dQw4w9WgXcQ"></iframe>
            <a href="https://youtu.be/dQw4w9WgXcQ">Watch</a>
            <p>https:\/\/player.vimeo.com\/video\/123456789</p>
        """.trimIndent()
        val found = MediaScan.scan(html)
        assertEquals(2, found.size)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", found[0].url)
        assertEquals("https://vimeo.com/123456789", found[1].url)
        assertEquals("https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg", MediaScan.thumbFor(html))
    }

    @Test
    fun turnsHtmlIntoBlocks() {
        val html = """
            <h2>The <em>Gospel</em></h2>
            <p>For God so loved the <a href="/what-we-believe/">world</a>.</p>
            <ul><li>First</li><li>Second</li></ul>
            <figure><img src="/wp-content/uploads/a.jpg" alt="Hall"><figcaption>The hall</figcaption></figure>
            <audio src="https://rosebankgospelhall.ca/wp-content/uploads/m.mp3"></audio>
            <a class="wp-block-button__link" href="https://rosebankgospelhall.ca/contact-us/">Contact</a>
            <hr>
        """.trimIndent()
        val blocks = HtmlParser.parse(html, "https://rosebankgospelhall.ca/post/", Color.Red)
        val heading = blocks[0] as Block.Heading
        assertEquals(2, heading.level)
        assertEquals("The Gospel", heading.text.text)
        val para = blocks[1] as Block.Para
        assertEquals("For God so loved the world.", para.text.text)
        val links = para.text.getLinkAnnotations(0, para.text.length)
        assertEquals(1, links.size)
        assertEquals(listOf("•", "•"), blocks.filterIsInstance<Block.Bullet>().map { it.marker })
        val image = blocks.filterIsInstance<Block.Image>().single()
        assertEquals("https://rosebankgospelhall.ca/wp-content/uploads/a.jpg", image.url)
        assertEquals("The hall", blocks.filterIsInstance<Block.Caption>().single().text.text)
        assertEquals(1, blocks.filterIsInstance<Block.Audio>().size)
        assertEquals("Contact", blocks.filterIsInstance<Block.Button>().single().label)
        assertTrue(blocks.last() is Block.Divider)
    }

    @Test
    fun readsDates() {
        assertEquals(1776007800000L, Repository.gmtMillis("2026-04-12T15:30:00"))
        assertEquals(1776007800000L, Repository.rfcMillis("Sun, 12 Apr 2026 15:30:00 +0000"))
        assertEquals(0L, Repository.gmtMillis("not a date"))
        val post = Post(1, "t", "", "", "", 1776007800000L, null, null, emptyList())
        assertEquals("Apr 12, 2026", post.dateText)
    }

    @Test
    fun savedPostsKeepTheirFormat() {
        // Written by an earlier version of the app; must still load.
        val old = """[{"id":42,"title":"Grace","excerpt":"Saved by grace","content":"<p>Hi</p>",
            "link":"https://rosebankgospelhall.ca/grace/","date":1776007800000,"image":"","author":"Brody",
            "terms":[{"id":3,"name":"Audio","slug":"audio","tax":"category"}]}]"""
        val post = postFromJson(parseJson(old).let { it as kotlinx.serialization.json.JsonArray }[0] as kotlinx.serialization.json.JsonObject)
        assertEquals(42, post.id)
        assertNull(post.imageUrl)
        assertEquals("Brody", post.author)
        assertTrue(post.isAudio)
        val again = postFromJson(post.toJson())
        assertEquals(post, again)
    }
}
