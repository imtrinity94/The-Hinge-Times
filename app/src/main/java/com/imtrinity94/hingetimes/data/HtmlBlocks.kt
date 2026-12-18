package com.imtrinity94.hingetimes.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/**
 * Turns article HTML into a flat list of print blocks: paragraphs, headings,
 * list items, code and pictures. Everything decorative is dropped.
 */
object HtmlBlocks {

    private val inlineTags = setOf(
        "a", "abbr", "b", "strong", "i", "em", "u", "s", "span", "code", "small",
        "sup", "sub", "mark", "cite", "time", "kbd", "var", "q", "font", "del", "ins",
    )
    private val skipTags = setOf("script", "style", "noscript", "iframe", "form", "button", "svg", "video", "audio", "nav")

    fun parse(html: String, baseUri: String): List<Block> {
        if (html.isBlank()) return emptyList()
        val body = Jsoup.parseBodyFragment(html, baseUri).body()
        val out = mutableListOf<Block>()
        walk(body, out)
        return out
    }

    /** Plain text of a fragment, used for the short standfirst under the headline. */
    fun plainText(html: String): String =
        if (html.isBlank()) "" else Jsoup.parseBodyFragment(html).text().trim()

    private fun walk(el: Element, out: MutableList<Block>) {
        val buf = StringBuilder()
        fun flush() {
            val t = buf.toString().replace(Regex("\\s+"), " ").trim()
            if (t.isNotEmpty()) out += Block.Para(t)
            buf.setLength(0)
        }
        for (node in el.childNodes()) {
            when {
                node is TextNode -> buf.append(node.text())
                node is Element -> {
                    val tag = node.tagName().lowercase()
                    when {
                        tag in skipTags -> Unit
                        tag == "br" -> flush()
                        tag == "img" -> { flush(); addImage(node, "", out) }
                        tag in inlineTags && node.select("img").isEmpty() -> buf.append(node.text()).append(' ')
                        else -> { flush(); block(node, tag, out) }
                    }
                }
                else -> Unit
            }
        }
        flush()
    }

    private fun block(node: Element, tag: String, out: MutableList<Block>) {
        when (tag) {
            "p" -> {
                node.select("img").forEach { addImage(it, "", out) }
                val t = node.text().trim()
                if (t.isNotEmpty()) out += Block.Para(t)
            }
            "h1", "h2", "h3", "h4", "h5", "h6" -> {
                val t = node.text().trim()
                if (t.isNotEmpty()) out += Block.Heading(t)
            }
            "pre" -> {
                val t = node.wholeText().trimEnd().trimStart('\n')
                if (t.isNotBlank()) out += Block.Code(t)
            }
            "ul", "ol" -> {
                var n = 0
                node.children().filter { it.tagName() == "li" }.forEach { li ->
                    n++
                    val t = li.text().trim()
                    if (t.isNotEmpty()) out += Block.Bullet((if (tag == "ol") "$n. " else "• ") + t)
                }
            }
            "figure" -> {
                val img = node.selectFirst("img")
                val pre = node.selectFirst("pre")
                when {
                    img != null -> addImage(img, node.selectFirst("figcaption")?.text()?.trim().orEmpty(), out)
                    pre != null -> out += Block.Code(pre.wholeText().trimEnd())
                    else -> walk(node, out)
                }
            }
            "blockquote" -> {
                val t = node.text().trim()
                if (t.isNotEmpty()) out += Block.Para("“$t”")
            }
            "table" -> {
                node.select("tr").forEach { tr ->
                    val t = tr.children().joinToString("  ·  ") { it.text().trim() }
                    if (t.isNotBlank()) out += Block.Bullet(t)
                }
            }
            "hr" -> Unit
            else -> walk(node, out)
        }
    }

    private fun addImage(img: Element, caption: String, out: MutableList<Block>) {
        val src = sequenceOf("abs:data-large-file", "abs:data-src", "abs:data-lazy-src", "abs:src", "abs:data-orig-file")
            .map { img.attr(it) }
            .firstOrNull { it.startsWith("http") }
            ?: return
        val w = img.attr("width").toIntOrNull()
        if (w != null && w < 60) return // tracking pixels, emoji, icons
        if (src.contains("pixel", ignoreCase = true) || src.contains("feedburner", ignoreCase = true)) return
        val cap = caption.ifBlank { img.attr("alt").trim().takeIf { it.length in 4..160 }.orEmpty() }
        out += Block.Image(src, cap)
    }

    @Suppress("unused")
    private fun Node.isBlankText() = this is TextNode && this.isBlank
}
