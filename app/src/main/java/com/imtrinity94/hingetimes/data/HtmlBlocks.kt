package com.imtrinity94.hingetimes.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/**
 * Turns article HTML into print blocks: paragraphs (with bold, italic, code and link spans), headings,
 * list items, code and pictures. Everything decorative is dropped.
 *
 * Many blogs don't use real heading tags: their section titles are paragraphs that are bold from end
 * to end (`<p><strong>Getting started</strong></p>`). Those are promoted to headings.
 */
object HtmlBlocks {

    private val inlineTags = setOf(
        "a", "abbr", "b", "strong", "i", "em", "u", "s", "span", "code", "small", "big",
        "sup", "sub", "mark", "cite", "time", "kbd", "samp", "tt", "var", "q", "font", "del", "ins", "dfn", "label",
    )
    private val skipTags = setOf(
        "script", "style", "noscript", "iframe", "form", "button", "svg", "video", "audio", "nav",
        "input", "select", "textarea", "canvas", "object", "embed",
    )
    private val blockTags = setOf(
        "p", "div", "section", "article", "main", "header", "footer", "aside", "figure", "figcaption",
        "h1", "h2", "h3", "h4", "h5", "h6", "ul", "ol", "li", "dl", "dt", "dd", "pre", "blockquote",
        "table", "thead", "tbody", "tr", "td", "th", "hr", "details", "summary",
    )

    fun parse(html: String, baseUri: String): List<Block> {
        if (html.isBlank()) return emptyList()
        val body = Jsoup.parseBodyFragment(html, baseUri).body()
        val out = mutableListOf<Block>()
        walk(body, out)
        return tidy(out)
    }

    /** Plain text of a fragment, used for the short standfirst under the headline. */
    fun plainText(html: String): String =
        if (html.isBlank()) "" else Jsoup.parseBodyFragment(html).text().trim()

    /**
     * Finds the article body in a full web page, for feeds that only carry an excerpt.
     * Tries the usual article containers first, then the element holding the most paragraph text.
     */
    fun extractMainHtml(pageHtml: String, url: String): String? {
        val doc = Jsoup.parse(pageHtml, url)
        doc.select(
            "script, style, noscript, nav, header, footer, aside, form, iframe, " +
                ".comments, #comments, .comment-list, .share, .sharedaddy, .social, .related, .jp-relatedposts, " +
                ".newsletter, .subscribe, .author-bio, .post-navigation, .breadcrumbs, .advert, .ad"
        ).remove()
        val selectors = listOf(
            "[itemprop=articleBody]", ".entry-content", ".post-content", ".article-content", ".article-body",
            ".post-body", ".story-body", ".blog-post-content", ".content-body", "article", "main", "#content",
        )
        for (s in selectors) {
            val e = doc.selectFirst(s) ?: continue
            if (e.select("p").sumOf { it.text().length } > 400) return e.html()
        }
        val best = doc.select("p").groupBy { it.parent() }
            .maxByOrNull { (_, ps) -> ps.sumOf { it.text().length } }
            ?.key ?: return null
        return best.html()
    }

    // ---------- walking ----------

    private class Rich {
        val sb = StringBuilder()
        val spans = mutableListOf<Span>()
        val images = mutableListOf<Element>()
        fun appendText(t: String) {
            val norm = t.replace('\u00A0', ' ').replace(Regex("\\s+"), " ")
            if (norm.isEmpty()) return
            if (norm.startsWith(" ") && (sb.isEmpty() || sb.last() == ' ' || sb.last() == '\n')) sb.append(norm.drop(1))
            else sb.append(norm)
        }
    }

    private fun styleOf(el: Element): Int {
        var s = 0
        when (el.tagName().lowercase()) {
            "b", "strong" -> s = s or Span.BOLD
            "i", "em", "cite", "dfn", "var" -> s = s or Span.ITALIC
            "code", "kbd", "samp", "tt" -> s = s or Span.CODE
            "a" -> if (el.hasAttr("href")) s = s or Span.LINK
        }
        val css = el.attr("style").lowercase().replace(" ", "")
        if (css.contains("font-weight:bold") || css.contains("font-weight:700") || css.contains("font-weight:600") || css.contains("font-weight:800")) s = s or Span.BOLD
        if (css.contains("font-style:italic")) s = s or Span.ITALIC
        return s
    }

    /** Appends a node's text into [r], recording spans for styled elements. */
    private fun inline(node: Node, r: Rich) {
        when (node) {
            is TextNode -> r.appendText(node.text())
            is Element -> {
                val tag = node.tagName().lowercase()
                when {
                    tag in skipTags -> Unit
                    tag == "br" -> { trimTrailingSpace(r); r.sb.append('\n') }
                    tag == "img" -> r.images += node
                    else -> {
                        val start = r.sb.length
                        node.childNodes().forEach { inline(it, r) }
                        val style = styleOf(node)
                        if (style != 0 && r.sb.length > start) {
                            val url = if (style and Span.LINK != 0) node.absUrl("href").takeIf { it.startsWith("http") } else null
                            r.spans += Span(start, r.sb.length, style, url)
                        }
                    }
                }
            }
            else -> Unit
        }
    }

    private fun trimTrailingSpace(r: Rich) {
        while (r.sb.isNotEmpty() && r.sb.last() == ' ') r.sb.setLength(r.sb.length - 1)
    }

    /** Trims the text and shifts spans to match. */
    private fun finish(r: Rich): Pair<String, List<Span>> {
        val raw = r.sb.toString()
        val lead = raw.length - raw.trimStart().length
        val text = raw.trim()
        val spans = r.spans.mapNotNull {
            val s = (it.start - lead).coerceIn(0, text.length)
            val e = (it.end - lead).coerceIn(0, text.length)
            if (e > s) Span(s, e, it.style) else null
        }
        return text to spans
    }

    private fun walk(el: Element, out: MutableList<Block>) {
        var loose = Rich()
        fun flushLoose() {
            emitParagraph(loose, out, null)
            loose = Rich()
        }
        for (node in el.childNodes()) {
            if (node is Element) {
                val tag = node.tagName().lowercase()
                when {
                    tag in skipTags -> Unit
                    tag == "img" -> { flushLoose(); addImage(node, "", out) }
                    tag in inlineTags && node.select(blockTags.joinToString(",")).isEmpty() -> inline(node, loose)
                    tag == "br" -> inline(node, loose)
                    tag in blockTags || node.children().isNotEmpty() -> { flushLoose(); block(node, tag, out) }
                    else -> inline(node, loose)
                }
            } else {
                inline(node, loose)
            }
        }
        flushLoose()
    }

    private fun emitParagraph(r: Rich, out: MutableList<Block>, host: Element?, quote: Boolean = false) {
        r.images.forEach { addImage(it, "", out) }
        val (text, spans) = finish(r)
        if (text.isEmpty()) return
        if (!quote && looksLikeHeading(text, spans, host)) {
            out += Block.Heading(text.trimEnd(':').trim(), 3)
        } else {
            out += Block.Para(text, spans, quote)
        }
    }

    /** A short paragraph that is bold from end to end (or styled as a heading) reads as a heading. */
    private fun looksLikeHeading(text: String, spans: List<Span>, host: Element?): Boolean {
        if (text.length > 140 || text.contains('\n')) return false
        val cls = host?.className()?.lowercase().orEmpty()
        if (cls.contains("heading") || cls.contains("title") || host?.attr("role") == "heading") return true
        if (text.endsWith('.') || text.endsWith(',') || text.endsWith(';')) return false
        val boldChars = BooleanArray(text.length)
        spans.filter { it.style and Span.BOLD != 0 }.forEach { for (i in it.start until it.end) boldChars[i] = true }
        val letters = text.indices.count { !text[it].isWhitespace() }
        if (letters == 0) return false
        val bold = text.indices.count { boldChars[it] && !text[it].isWhitespace() }
        return bold.toFloat() / letters >= 0.9f
    }

    private fun block(node: Element, tag: String, out: MutableList<Block>) {
        when (tag) {
            "p", "dt", "dd", "summary", "figcaption" -> {
                val r = Rich()
                node.childNodes().forEach { inline(it, r) }
                emitParagraph(r, out, node)
            }
            "h1", "h2" -> heading(node, 2, out)
            "h3" -> heading(node, 3, out)
            "h4", "h5", "h6" -> heading(node, 4, out)
            "pre" -> {
                val t = codeText(node)
                if (t.isNotBlank()) out += Block.Code(t)
            }
            "ul", "ol" -> {
                var n = 0
                node.children().filter { it.tagName() == "li" }.forEach { li ->
                    n++
                    // Nested lists and code inside an item become their own blocks after it.
                    val nested = li.children().filter { it.tagName() in setOf("ul", "ol", "pre", "figure") }
                    nested.forEach { it.remove() }
                    val r = Rich()
                    li.childNodes().forEach { inline(it, r) }
                    val (text, spans) = finish(r)
                    if (text.isNotEmpty()) {
                        val prefix = if (tag == "ol") "$n. " else "• "
                        out += Block.Bullet(prefix + text, spans.map { Span(it.start + prefix.length, it.end + prefix.length, it.style) })
                    }
                    r.images.forEach { addImage(it, "", out) }
                    nested.forEach { block(it, it.tagName().lowercase(), out) }
                }
            }
            "figure" -> {
                val img = node.selectFirst("img")
                val pre = node.selectFirst("pre")
                when {
                    img != null -> addImage(img, node.selectFirst("figcaption")?.text()?.trim().orEmpty(), out)
                    pre != null -> out += Block.Code(codeText(pre))
                    else -> walk(node, out)
                }
            }
            "blockquote" -> {
                if (node.select("p").size > 1) {
                    node.select("p").forEach { p ->
                        val r = Rich(); p.childNodes().forEach { inline(it, r) }; emitParagraph(r, out, p, quote = true)
                    }
                } else {
                    val r = Rich(); node.childNodes().forEach { inline(it, r) }; emitParagraph(r, out, node, quote = true)
                }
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

    /**
     * Text of a code block with its line breaks. Code editors and highlighters often put each line in its own
     * element (CodeMirror `div.cm-line`, Shiki/Prism `span.line`) with no newline characters between them,
     * so every line element ends a line, and an empty one is a blank line.
     */
    private fun codeText(pre: Element): String {
        val sb = StringBuilder()
        val lineTags = setOf("div", "p", "li", "tr")
        fun walkCode(n: Node) {
            when (n) {
                is TextNode -> sb.append(n.wholeText)
                is Element -> {
                    val tag = n.tagName().lowercase()
                    if (tag == "br") { sb.append('\n'); return }
                    val isLine = tag in lineTags || n.hasClass("line") || n.hasClass("cm-line") || n.hasClass("code-line")
                    if (isLine && sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                    val start = sb.length
                    n.childNodes().forEach { walkCode(it) }
                    if (isLine && (sb.length == start || sb.last() != '\n')) sb.append('\n')
                }
                else -> Unit
            }
        }
        pre.childNodes().forEach { walkCode(it) }
        return sb.toString().replace("\u00A0", " ").trimEnd().trimStart('\n')
    }

    private fun heading(node: Element, level: Int, out: MutableList<Block>) {
        node.select("img").forEach { addImage(it, "", out) }
        val t = node.text().trim()
        if (t.isNotEmpty()) out += Block.Heading(t, level)
    }

    private fun addImage(img: Element, caption: String, out: MutableList<Block>) {
        val plain = sequenceOf("abs:data-large-file", "abs:data-src", "abs:data-lazy-src", "abs:src", "abs:data-orig-file")
            .map { img.attr(it) }
            .firstOrNull { it.startsWith("http") }
        // A cropped or thumbnail-sized src gives way to the largest copy the srcset offers.
        val picked = plain?.takeUnless { ImageUrls.isCropped(it) || ImageUrls.isThumbnail(it) }
            ?: ImageUrls.largestFromSrcset(img) ?: plain ?: return
        // Ask for the whole picture, never a cropped slice of it.
        val src = ImageUrls.uncrop(picked)
        val w = img.attr("width").toIntOrNull()
        val h = img.attr("height").toIntOrNull()
        if ((w != null && w < 80) || (h != null && h < 60)) return // tracking pixels, emoji, icons
        if (src.contains("pixel", ignoreCase = true) || src.contains("feedburner", ignoreCase = true) ||
            src.contains("gravatar", ignoreCase = true) || src.contains("/emoji/", ignoreCase = true)
        ) return
        if (out.any { it is Block.Image && it.url == src }) return
        val cap = caption.ifBlank { img.attr("alt").trim().takeIf { it.length in 4..160 }.orEmpty() }
        // Size, for fitting the whole picture on the page: width/height attributes, or WordPress's data-orig-size.
        // The width/height attributes describe the cropped slice, not the picture, when the page used a crop:
        // leave the size unknown so it's read from the picture itself.
        val sizeTrusted = !ImageUrls.isCropped(picked) && !(plain != null && ImageUrls.isCropped(plain))
        var iw = if (sizeTrusted) w ?: 0 else 0
        var ih = if (sizeTrusted) h ?: 0 else 0
        if (iw <= 0 || ih <= 0) {
            val orig = img.attr("data-orig-size").split(",").mapNotNull { it.trim().toIntOrNull() }
            if (orig.size == 2) { iw = orig[0]; ih = orig[1] }
        }
        out += Block.Image(src, cap, iw.coerceAtLeast(0), ih.coerceAtLeast(0))
    }

    /** Drops empty pieces and repeated headings, and joins headings that were split across tags. */
    private fun tidy(blocks: List<Block>): List<Block> {
        val out = mutableListOf<Block>()
        for (b in blocks) {
            val prev = out.lastOrNull()
            if (b is Block.Heading && prev is Block.Heading && prev.text == b.text) continue
            out += b
        }
        // A trailing heading with nothing after it is noise ("Share this", "Related").
        while (out.lastOrNull() is Block.Heading) out.removeAt(out.size - 1)
        return out
    }
}
