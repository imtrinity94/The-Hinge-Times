package com.imtrinity94.hingetimes.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ParsedItem(
    val title: String,
    val link: String,
    val guid: String,
    val date: String,
    val description: String,
    val content: String,
    val image: String?,
)

data class ParsedFeed(
    val title: String,
    val siteUrl: String,
    val items: List<ParsedItem>,
)

/** Reads RSS 2.0, RSS 1.0 (RDF) and Atom with one forgiving pull parser. */
object FeedParser {

    fun looksLikeFeed(text: String): Boolean {
        val head = text.take(2000).lowercase()
        return head.contains("<rss") || head.contains("<feed") || head.contains("<rdf:rdf")
    }

    fun parse(xml: String): ParsedFeed {
        val p = Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(StringReader(xml.trimStart('\uFEFF', ' ', '\n', '\r', '\t')))

        var feedTitle = StringBuilder()
        var siteUrl = StringBuilder()
        val items = mutableListOf<ParsedItem>()
        var cur: MutableMap<String, StringBuilder>? = null
        var image: String? = null
        val stack = ArrayDeque<String>()

        var event = p.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = p.name.lowercase()
                    stack.addLast(name)
                    if (name == "item" || name == "entry") {
                        cur = mutableMapOf()
                        image = null
                    } else {
                        val href = p.getAttributeValue(null, "href")
                        val rel = p.getAttributeValue(null, "rel")
                        val item = cur
                        if (item != null) {
                            if (name == "link" && href != null && (rel == null || rel == "alternate") && item["link"].isNullOrBlank()) {
                                item["link"] = StringBuilder(href)
                            }
                            if (image == null && (name == "enclosure" || name == "media:content" || name == "media:thumbnail")) {
                                val url = p.getAttributeValue(null, "url")
                                val type = p.getAttributeValue(null, "type").orEmpty()
                                val medium = p.getAttributeValue(null, "medium").orEmpty()
                                if (url != null && (type.startsWith("image") || medium == "image" || name == "media:thumbnail" ||
                                        url.substringBefore('?').lowercase().let { it.endsWith(".jpg") || it.endsWith(".jpeg") || it.endsWith(".png") || it.endsWith(".webp") })
                                ) image = url
                            }
                        } else if (name == "link" && href != null && (rel == null || rel == "alternate") && siteUrl.isEmpty()) {
                            siteUrl = StringBuilder(href)
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    val key = stack.lastOrNull()
                    val item = cur
                    val parent = stack.getOrNull(stack.size - 2)
                    if (key != null) {
                        if (item != null) {
                            // Only the story's own fields. Some feeds (Google's blog) repeat the title and summary inside
                            // other tags of the story, such as <og> or <author>.
                            if (parent == "item" || parent == "entry") item.getOrPut(key) { StringBuilder() }.append(p.text)
                        } else {
                            if (key == "title" && (parent == "channel" || parent == "feed")) feedTitle.append(p.text)
                            if (key == "link" && parent == "channel" && siteUrl.isEmpty()) siteUrl.append(p.text.trim())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val name = p.name.lowercase()
                    val item = cur
                    if ((name == "item" || name == "entry") && item != null) {
                        fun f(vararg keys: String) = keys.firstNotNullOfOrNull { k -> item[k]?.toString()?.trim()?.takeIf { it.isNotEmpty() } }.orEmpty()
                        items += ParsedItem(
                            title = HtmlBlocks.plainText(f("title")),
                            link = f("link"),
                            guid = f("guid", "id", "link"),
                            date = f("pubdate", "published", "updated", "dc:date"),
                            description = f("description", "summary"),
                            content = f("content:encoded", "content"),
                            image = image,
                        )
                        cur = null
                    }
                    if (stack.isNotEmpty()) stack.removeLast()
                }
            }
            event = p.next()
        }
        return ParsedFeed(feedTitle.toString().trim(), siteUrl.toString().trim(), items)
    }

    fun parseDate(s: String): Long {
        val t = s.trim()
        if (t.isEmpty()) return 0L
        runCatching { return ZonedDateTime.parse(t, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }
        runCatching { return OffsetDateTime.parse(t).toInstant().toEpochMilli() }
        runCatching { return Instant.parse(t).toEpochMilli() }
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "EEE, d MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm Z",
            "dd MMM yyyy HH:mm:ss Z",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd",
        )
        for (pattern in patterns) {
            runCatching {
                val f = java.text.SimpleDateFormat(pattern, Locale.ENGLISH)
                return f.parse(t)!!.time
            }
        }
        return 0L
    }
}
