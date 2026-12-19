package com.imtrinity94.hingetimes.data

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

/**
 * Turns pasted text or an OPML file into a list of addresses to add.
 * Pasted text: anything that looks like a web address, one or many per line; other words are ignored,
 * so a list copied from a chat or a web page works. OPML: the feed address of every outline.
 */
object BulkList {
    private val token = Regex("""(?i)\b(?:https?://)?(?:[a-z0-9-]+\.)+[a-z]{2,}(?::\d+)?(?:/[^\s"'<>`)\]]*)?""")

    fun addresses(text: String): List<String> {
        val list = if (text.contains("<opml", ignoreCase = true)) fromOpml(text) else fromText(text)
        return list.map { it.trim().trimEnd('.', ',', ';', ':') }.filter { it.isNotBlank() }.distinct()
    }

    private fun fromText(text: String): List<String> =
        token.findAll(text).map { it.value }
            // Skip things that look like file names or e-mail domains rather than sites.
            .filterNot { v -> !v.contains("/") && Regex("""(?i)\.(apk|kt|xml|md|png|jpg|zip)$""").containsMatchIn(v) }
            .toList()

    private fun fromOpml(text: String): List<String> {
        val out = mutableListOf<String>()
        runCatching {
            val p = XmlPullParserFactory.newInstance().newPullParser()
            p.setInput(StringReader(text))
            while (p.next() != XmlPullParser.END_DOCUMENT) {
                if (p.eventType == XmlPullParser.START_TAG && p.name.equals("outline", true)) {
                    val url = p.getAttributeValue(null, "xmlUrl") ?: p.getAttributeValue(null, "xmlurl")
                        ?: p.getAttributeValue(null, "htmlUrl")
                    if (!url.isNullOrBlank()) out += url
                }
            }
        }
        return out
    }
}
