package com.imtrinity94.hingetimes.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.io.File
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

/** Fetches, parses and caches feeds. Storage is two small JSON files in the app's private folder. */
class FeedRepository(context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val feedsFile = File(context.filesDir, "feeds.json")
    private val articlesFile = File(context.filesDir, "articles.json")

    // ---------- storage ----------

    fun loadFeeds(): List<Feed> = runCatching {
        val arr = JSONArray(feedsFile.readText())
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Feed(o.getString("feedUrl"), o.optString("title"), o.optString("siteUrl"))
        }
    }.getOrDefault(emptyList())

    fun saveFeeds(feeds: List<Feed>) {
        val arr = JSONArray()
        feeds.forEach { arr.put(JSONObject().put("feedUrl", it.feedUrl).put("title", it.title).put("siteUrl", it.siteUrl)) }
        feedsFile.writeText(arr.toString())
    }

    fun loadArticles(): List<Article> = runCatching {
        val arr = JSONArray(articlesFile.readText())
        (0 until arr.length()).map { articleFromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    fun saveArticles(articles: List<Article>) {
        val arr = JSONArray()
        articles.forEach { arr.put(articleToJson(it)) }
        articlesFile.writeText(arr.toString())
    }

    // ---------- network ----------

    private fun get(url: String): Pair<String, String> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "TheHingeTimes/0.1 (Android feed reader)")
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, text/html;q=0.8, */*;q=0.5")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} for $url")
            return resp.body?.string().orEmpty() to resp.request.url.toString()
        }
    }

    /** Finds the feed behind a site or feed address the user typed. */
    suspend fun discover(input: String): Discovered = withContext(Dispatchers.IO) {
        var address = input.trim()
        if (!address.startsWith("http://") && !address.startsWith("https://")) address = "https://$address"

        val (body, finalUrl) = get(address)
        val feedUrl: String
        val xml: String
        if (FeedParser.looksLikeFeed(body)) {
            feedUrl = finalUrl
            xml = body
        } else {
            val doc = Jsoup.parse(body, finalUrl)
            val linked = doc.select("link[rel=alternate]")
                .firstOrNull { it.attr("type").contains("rss", true) || it.attr("type").contains("atom", true) }
                ?.absUrl("href")
                ?.takeIf { it.isNotBlank() }
            val candidates = buildList {
                if (linked != null) add(linked)
                val root = URI(finalUrl).let { "${it.scheme}://${it.host}" }
                listOf("/feed/", "/feed", "/rss.xml", "/atom.xml", "/feed.xml", "/index.xml", "/rss").forEach { add(root + it) }
            }
            var found: Pair<String, String>? = null
            for (c in candidates) {
                val r = runCatching { get(c) }.getOrNull() ?: continue
                if (FeedParser.looksLikeFeed(r.first)) { found = r.first to r.second; break }
            }
            val f = found ?: throw IOException("No feed found at $address")
            xml = f.first
            feedUrl = f.second
        }
        val parsed = FeedParser.parse(xml)
        val site = parsed.siteUrl.ifBlank { URI(feedUrl).let { "${it.scheme}://${it.host}" } }
        val title = parsed.title.ifBlank { URI(site).host ?: site }
        Discovered(Feed(feedUrl, title, site), parsed.items.take(3).map { it.title })
    }

    /** Downloads every feed and returns the newest articles, newest first. */
    suspend fun refresh(feeds: List<Feed>, perFeed: Int = 10, total: Int = 60): Pair<List<Article>, List<String>> =
        withContext(Dispatchers.IO) {
            val errors = mutableListOf<String>()
            val all = coroutineScope {
                feeds.map { feed ->
                    async {
                        runCatching { fetchFeed(feed, perFeed) }
                            .onFailure { synchronized(errors) { errors += feed.title } }
                            .getOrDefault(emptyList())
                    }
                }.awaitAll().flatten()
            }
            all.sortedByDescending { it.dateMillis }.take(total) to errors
        }

    private fun fetchFeed(feed: Feed, perFeed: Int): List<Article> {
        val (xml, _) = get(feed.feedUrl)
        val parsed = FeedParser.parse(xml)
        return parsed.items.take(perFeed).map { item ->
            val bodyHtml = item.content.ifBlank { item.description }
            val base = item.link.ifBlank { feed.siteUrl }
            val blocks = HtmlBlocks.parse(bodyHtml, base).toMutableList()
            if (item.image != null && blocks.none { it is Block.Image }) blocks.add(0, Block.Image(item.image, ""))
            val dek = if (item.content.isNotBlank() && item.description.isNotBlank()) {
                shorten(HtmlBlocks.plainText(item.description), 220)
            } else ""
            val firstPara = (blocks.firstOrNull { it is Block.Para } as? Block.Para)?.text.orEmpty()
            Article(
                id = item.guid.ifBlank { item.link },
                feedUrl = feed.feedUrl,
                source = feed.title,
                title = item.title.ifBlank { "Untitled" },
                link = item.link,
                dateMillis = FeedParser.parseDate(item.date),
                dek = if (dek.isNotBlank() && !firstPara.startsWith(dek.removeSuffix("…").take(60))) dek else "",
                blocks = blocks,
            )
        }
    }

    private fun shorten(s: String, max: Int): String {
        val clean = s.replace(Regex("\\s+"), " ").replace(Regex("\\s*(The post .* appeared first on .*)$"), "").trim()
        if (clean.length <= max) return clean
        val cut = clean.take(max)
        return cut.substringBeforeLast(' ').trimEnd(',', ';', ':') + "…"
    }

    // ---------- json ----------

    private fun articleToJson(a: Article): JSONObject {
        val blocks = JSONArray()
        a.blocks.forEach { b ->
            blocks.put(
                when (b) {
                    is Block.Para -> JSONObject().put("k", "p").put("t", b.text)
                    is Block.Heading -> JSONObject().put("k", "h").put("t", b.text)
                    is Block.Bullet -> JSONObject().put("k", "li").put("t", b.text)
                    is Block.Code -> JSONObject().put("k", "code").put("t", b.text)
                    is Block.Image -> JSONObject().put("k", "img").put("t", b.url).put("c", b.caption)
                }
            )
        }
        return JSONObject()
            .put("id", a.id).put("feedUrl", a.feedUrl).put("source", a.source).put("title", a.title)
            .put("link", a.link).put("date", a.dateMillis).put("dek", a.dek).put("blocks", blocks)
    }

    private fun articleFromJson(o: JSONObject): Article {
        val arr = o.optJSONArray("blocks") ?: JSONArray()
        val blocks = (0 until arr.length()).mapNotNull {
            val b = arr.getJSONObject(it)
            val t = b.optString("t")
            when (b.optString("k")) {
                "p" -> Block.Para(t)
                "h" -> Block.Heading(t)
                "li" -> Block.Bullet(t)
                "code" -> Block.Code(t)
                "img" -> Block.Image(t, b.optString("c"))
                else -> null
            }
        }
        return Article(
            id = o.optString("id"), feedUrl = o.optString("feedUrl"), source = o.optString("source"),
            title = o.optString("title"), link = o.optString("link"), dateMillis = o.optLong("date"),
            dek = o.optString("dek"), blocks = blocks,
        )
    }
}
