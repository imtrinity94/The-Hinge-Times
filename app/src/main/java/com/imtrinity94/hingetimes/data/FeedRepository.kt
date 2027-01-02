package com.imtrinity94.hingetimes.data

import android.content.Context
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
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
    private val starredFile = File(context.filesDir, "starred.json")
    private val profilesFile = File(context.filesDir, "profiles.json")

    /** Feeds whose body text is shorter than this get the full article fetched from the website. */
    private val shortBodyChars = 900

    // ---------- storage ----------

    fun loadFeeds(): List<Feed> = runCatching {
        val arr = JSONArray(feedsFile.readText())
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Feed(
                feedUrl = o.getString("feedUrl"),
                title = o.optString("title"),
                siteUrl = o.optString("siteUrl"),
                tone = o.optString("tone").takeIf { t -> t.isNotBlank() }?.let { t -> runCatching { PictureTone.valueOf(t) }.getOrNull() },
                fullText = o.optBoolean("fullText", false),
            )
        }
    }.getOrDefault(emptyList())

    fun saveFeeds(feeds: List<Feed>) {
        val arr = JSONArray()
        feeds.forEach {
            arr.put(
                JSONObject().put("feedUrl", it.feedUrl).put("title", it.title).put("siteUrl", it.siteUrl)
                    .put("tone", it.tone?.name ?: "")
                    .put("fullText", it.fullText)
            )
        }
        replace(feedsFile, arr.toString())
    }

    fun loadProfiles(): List<Profile> = runCatching {
        val arr = JSONArray(profilesFile.readText())
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            val urls = o.getJSONArray("feeds")
            Profile(o.getString("id"), o.getString("name"), (0 until urls.length()).map(urls::getString).toSet())
        }
    }.getOrDefault(emptyList())

    fun saveProfiles(profiles: List<Profile>) {
        val arr = JSONArray()
        profiles.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name).put("feeds", JSONArray(it.feeds.toList()))) }
        profilesFile.writeText(arr.toString())
    }

    fun loadArticles(): List<Article> = runCatching {
        val arr = JSONArray(articlesFile.readText())
        (0 until arr.length()).map { articleFromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList()).also { list ->
        // Picture sizes already read are remembered, so updates don't download them again.
        list.forEach { a -> a.blocks.forEach { b -> if (b is Block.Image && b.w > 0 && b.h > 0) sizes[b.url] = b.w to b.h } }
    }

    fun saveArticles(articles: List<Article>) {
        val arr = JSONArray()
        articles.forEach { arr.put(articleToJson(it)) }
        replace(articlesFile, arr.toString())
    }

    /** Changes the saved edition in one go, so an update and a change to the sources can't undo each other. */
    fun editArticles(change: (List<Article>) -> List<Article>): List<Article> = synchronized(EDITING) {
        change(loadArticles()).also(::saveArticles)
    }

    /** Writes beside the file and then swaps it in, so a home screen reading it never finds half a paper. */
    private fun replace(file: File, text: String) = synchronized(EDITING) {
        val next = File(file.path + ".new")
        next.writeText(text)
        if (!next.renameTo(file)) { file.writeText(text); next.delete() }
    }

    /** Starred stories are stored whole, so they stay after they drop out of the feeds. */
    fun loadStarred(): List<Article> = runCatching {
        val arr = JSONArray(starredFile.readText())
        (0 until arr.length()).map { articleFromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    fun saveStarred(articles: List<Article>) {
        val arr = JSONArray()
        articles.forEach { arr.put(articleToJson(it)) }
        starredFile.writeText(arr.toString())
    }

    // ---------- network ----------

    private fun get(url: String): Pair<String, String> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) TheHingeTimes/0.2 (feed reader)")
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

    /** Downloads every feed and returns the newest articles, newest first, plus the feeds that failed. */
    suspend fun refresh(feeds: List<Feed>, perFeed: Int = 20, total: Int = 400): Pair<List<Article>, List<Feed>> =
        withContext(Dispatchers.IO) {
            val errors = mutableListOf<Feed>()
            val pages = Semaphore(4)
            val all = coroutineScope {
                feeds.map { feed ->
                    async {
                        runCatching { fetchFeed(feed, perFeed, pages) }
                            .onFailure { synchronized(errors) { errors += feed } }
                            .getOrDefault(emptyList())
                    }
                }.awaitAll().flatten()
            }
            all.sortedByDescending { it.dateMillis }.take(total) to errors
        }

    /** Known picture sizes (address to width × height), filled from stored articles and by [imageSize]. */
    private val sizes = ConcurrentHashMap<String, Pair<Int, Int>>()
    private val probes = Semaphore(6)

    private suspend fun withSizes(blocks: List<Block>): List<Block> = coroutineScope {
        val need = blocks.filterIsInstance<Block.Image>().filter { it.w <= 0 || it.h <= 0 }.map { it.url }.distinct().take(10)
        if (need.isEmpty()) return@coroutineScope blocks
        val found = need.map { url -> async { url to locate(url) } }.awaitAll().toMap()
        blocks.mapNotNull { b ->
            if (b !is Block.Image || (b.w > 0 && b.h > 0)) return@mapNotNull b
            when (val r = found[b.url]) {
                is Probe.Found -> b.copy(url = r.url, w = r.w, h = r.h)
                // The address is dead and no repair worked: leave the picture out rather than an empty space.
                Probe.Missing -> null
                else -> b
            }
        }
    }

    private sealed interface Probe {
        data class Found(val url: String, val w: Int, val h: Int) : Probe
        data object Missing : Probe
        data object Unknown : Probe
    }

    /**
     * Reads a picture's size; when the address is dead (404), tries the usual repair first: some blogs'
     * feeds repeat a folder in picture addresses (".../cma/cma/img/x.png" for ".../cma/img/x.png").
     */
    private suspend fun locate(url: String): Probe {
        val first = imageSize(url)
        if (first !is Probe.Missing) return first
        val repaired = collapseRepeatedFolder(url) ?: return first
        return when (val second = imageSize(repaired)) {
            is Probe.Found -> second
            else -> first
        }
    }

    private fun collapseRepeatedFolder(url: String): String? {
        val fixed = url.replace(Regex("""(?<=/)([^/?#]+)/\1(?=/)"""), "$1")
        return fixed.takeIf { it != url }
    }

    /**
     * Width and height of a picture, read from its first 128 KB (the header of a JPEG, PNG, WebP or GIF
     * says its size), so the page can give it the right shape before it's shown.
     */
    private suspend fun imageSize(url: String): Probe {
        sizes[url]?.let { return Probe.Found(url, it.first, it.second) }
        val result = probes.withPermit {
            runCatching {
                val req = Request.Builder().url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) TheHingeTimes (feed reader)")
                    .header("Range", "bytes=0-131071")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.code == 404 || resp.code == 410) return@use Probe.Missing
                    if (!resp.isSuccessful) return@use Probe.Unknown
                    val source = resp.body?.source() ?: return@use Probe.Unknown
                    val buf = okio.Buffer()
                    var total = 0L
                    while (total < 131072L) {
                        val n = source.read(buf, 131072L - total)
                        if (n == -1L) break
                        total += n
                    }
                    val bytes = buf.readByteArray()
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    if (opts.outWidth > 0 && opts.outHeight > 0) Probe.Found(url, opts.outWidth, opts.outHeight) else Probe.Unknown
                }
            }.getOrDefault(Probe.Unknown)
        }
        if (result is Probe.Found) sizes[url] = result.w to result.h
        return result
    }

    private suspend fun fetchFeed(feed: Feed, perFeed: Int, pages: Semaphore): List<Article> = coroutineScope {
        val (xml, _) = get(feed.feedUrl)
        val parsed = FeedParser.parse(xml)
        parsed.items.take(perFeed).map { item ->
            async { buildArticle(feed, item, pages) }
        }.awaitAll()
    }

    private suspend fun buildArticle(feed: Feed, item: ParsedItem, pages: Semaphore): Article {
        val bodyHtml = item.content.ifBlank { item.description }
        val base = item.link.ifBlank { feed.siteUrl }
        var blocks = HtmlBlocks.parse(bodyHtml, base)

        // Excerpt-only feed, and the reader asked for full articles from this source: read it from the website.
        if (feed.fullText && textLength(blocks) < shortBodyChars && item.link.startsWith("http")) {
            val full = runCatching {
                pages.withPermit {
                    val (page, finalUrl) = get(item.link)
                    HtmlBlocks.extractMainHtml(page, finalUrl)?.let { HtmlBlocks.parse(it, finalUrl) }
                }
            }.getOrNull()
            if (full != null && textLength(full) > textLength(blocks) * 1.5) blocks = full
        }

        // Pictures whose size the page didn't give (or gave for a crop): read it from the start of the file.
        blocks = withSizes(blocks)

        val title = item.title.ifBlank { "Untitled" }
        // The page's own title often repeats as the first heading.
        blocks = blocks.dropWhile { it is Block.Heading && it.text.equals(title, ignoreCase = true) }.toMutableList()
        if (item.image != null && blocks.none { it is Block.Image }) {
            blocks = withSizes(listOf(Block.Image(ImageUrls.uncrop(item.image), ""))) + blocks
        }

        val dek = if (item.content.isNotBlank() && item.description.isNotBlank()) {
            shorten(HtmlBlocks.plainText(item.description), 220)
        } else ""
        val firstPara = (blocks.firstOrNull { it is Block.Para } as? Block.Para)?.text.orEmpty()
        return Article(
            id = item.guid.ifBlank { item.link },
            feedUrl = feed.feedUrl,
            source = feed.title,
            title = title,
            link = item.link,
            dateMillis = FeedParser.parseDate(item.date),
            dek = if (dek.isNotBlank() && !firstPara.startsWith(dek.removeSuffix("…").take(60))) dek else "",
            blocks = blocks,
        )
    }

    /** Stories saved before 0.16.1 can have their headline twice in a row. */
    private fun undouble(title: String): String {
        val half = title.length / 2
        return if (title.length >= 24 && title.length % 2 == 0 && title.regionMatches(0, title, half, half)) title.take(half) else title
    }

    private fun textLength(blocks: List<Block>): Int = blocks.sumOf {
        when (it) {
            is Block.Para -> it.text.length
            is Block.Bullet -> it.text.length
            is Block.Heading -> it.text.length
            is Block.Code -> it.text.length
            is Block.Image -> 0
        }
    }

    private fun shorten(s: String, max: Int): String {
        val clean = s.replace(Regex("\\s+"), " ")
            .replace(Regex("\\s*(The post .* appeared first on .*)$"), "")
            .replace(Regex("\\s*(Continued|Read more|\\[…]|\\[\\.\\.\\.])\\s*$", RegexOption.IGNORE_CASE), "")
            .trim()
        if (clean.length <= max) return clean
        val cut = clean.take(max)
        return cut.substringBeforeLast(' ').trimEnd(',', ';', ':') + "…"
    }

    // ---------- json ----------

    private fun spansToJson(spans: List<Span>): JSONArray {
        val arr = JSONArray()
        spans.forEach { arr.put(JSONArray().put(it.start).put(it.end).put(it.style).put(it.url ?: "")) }
        return arr
    }

    private fun spansFromJson(arr: JSONArray?): List<Span> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull {
            val a = arr.optJSONArray(it) ?: return@mapNotNull null
            Span(a.optInt(0), a.optInt(1), a.optInt(2), a.optString(3).takeIf { u -> u.startsWith("http") })
        }
    }

    private fun articleToJson(a: Article): JSONObject {
        val blocks = JSONArray()
        a.blocks.forEach { b ->
            blocks.put(
                when (b) {
                    is Block.Para -> JSONObject().put("k", "p").put("t", b.text).put("s", spansToJson(b.spans)).put("q", b.quote)
                    is Block.Heading -> JSONObject().put("k", "h").put("t", b.text).put("l", b.level)
                    is Block.Bullet -> JSONObject().put("k", "li").put("t", b.text).put("s", spansToJson(b.spans))
                    is Block.Code -> JSONObject().put("k", "code").put("t", b.text)
                    is Block.Image -> JSONObject().put("k", "img").put("t", b.url).put("c", b.caption).put("w", b.w).put("h", b.h)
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
                "p" -> Block.Para(t, spansFromJson(b.optJSONArray("s")), b.optBoolean("q"))
                "h" -> Block.Heading(t, b.optInt("l", 2))
                "li" -> Block.Bullet(t, spansFromJson(b.optJSONArray("s")))
                "code" -> Block.Code(t)
                "img" -> Block.Image(t, b.optString("c"), b.optInt("w"), b.optInt("h"))
                else -> null
            }
        }
        return Article(
            id = o.optString("id"), feedUrl = o.optString("feedUrl"), source = o.optString("source"),
            title = undouble(o.optString("title")), link = o.optString("link"), dateMillis = o.optLong("date"),
            dek = o.optString("dek"), blocks = blocks,
        )
    }

    private companion object { val EDITING = Any() }
}
