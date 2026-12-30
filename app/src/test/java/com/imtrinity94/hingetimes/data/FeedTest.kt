package com.imtrinity94.hingetimes.data
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FeedTest {
    private fun get(u: String) = OkHttpClient().newCall(Request.Builder().url(u).header("User-Agent", "Mozilla/5.0 (feed reader)").build()).execute().use { it.body!!.string() }

    @Test fun nested() {
        val rss = FeedParser.parse("<rss><channel><title>C</title><item><title>One</title><description>Sum</description><link>https://a/1</link><og><title>One</title><description>Sum</description></og><author><name>N</name><title>VP</title></author></item></channel></rss>")
        assertEquals("One|Sum|https://a/1", rss.items[0].let { "${it.title}|${it.description}|${it.link}" }); assertEquals("C", rss.title)
        val atom = FeedParser.parse("<feed><title>F</title><entry><title type='html'>Two &amp;amp; <![CDATA[more]]></title><id>i</id><link href='https://a/2'/><updated>2026-01-01T00:00:00Z</updated><content type='html'>Body</content><source><title>Other</title><id>x</id></source></entry></feed>")
        assertEquals("Two & more|i|https://a/2|Body", atom.items[0].let { "${it.title}|${it.guid}|${it.link}|${it.content}" })
    }

    @Test fun real() {
        for (u in listOf("https://blog.google/rss/", "https://android-developers.googleblog.com/feeds/posts/default", "https://www.theverge.com/rss/index.xml", "https://github.blog/feed/", "https://feeds.bbci.co.uk/news/rss.xml")) {
            val r = runCatching {
                val x = get(u); val o = OldFeedParser.parse(x).items; val n = FeedParser.parse(x).items
                println("FEED $u items ${o.size}/${n.size} titles changed ${o.zip(n).count { (a, b) -> a.title != b.title }} descriptions changed ${o.zip(n).count { (a, b) -> a.description != b.description }} content changed ${o.zip(n).count { (a, b) -> a.content != b.content }} other changed ${o.zip(n).count { (a, b) -> a.link != b.link || a.guid != b.guid || a.date != b.date }} blank titles ${n.count { it.title.isBlank() }}")
                o.zip(n).filter { (a, b) -> a.title != b.title }.take(4).forEach { (a, b) -> println("FEED   old: ${a.title}\nFEED   new: ${b.title}") }
            }
            r.exceptionOrNull()?.let { println("FEED $u failed $it") }
        }
    }
}
