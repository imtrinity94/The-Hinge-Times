package com.imtrinity94.hingetimes.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.Block
import com.imtrinity94.hingetimes.data.PictureTone
import com.imtrinity94.hingetimes.data.Span
import com.imtrinity94.hingetimes.ui.theme.BodyFont
import com.imtrinity94.hingetimes.ui.theme.Palette
import com.imtrinity94.hingetimes.ui.theme.familyFor
import com.imtrinity94.hingetimes.ui.theme.opticalScale
import java.net.URI

/** Sizes of one printed page, all in pixels. */
class PageMetrics(val pageW: Float, val pageH: Float, density: Density) {
    private val compact = with(density) { pageW.toDp() } < 380.dp
    val padX = with(density) { (if (compact) 20.dp else 30.dp).toPx() }
    val padTop = with(density) { 18.dp.toPx() }
    val padBottom = with(density) { 10.dp.toPx() }
    val stripH = with(density) { 24.dp.toPx() }
    val footerH = with(density) { 22.dp.toPx() }
    val stripGap = with(density) { 10.dp.toPx() }
    val gap = with(density) { 10.dp.toPx() }
    val boxPad = with(density) { 8.dp.toPx() }
    val captionGap = with(density) { 4.dp.toPx() }
    val ruleH = with(density) { 4.dp.toPx() }
    val contentW = pageW - 2 * padX
    val contentH = pageH - padTop - padBottom - stripH - footerH - 2 * stripGap
    val scale = if (compact) 0.94f else 1f
    /** One dp in pixels. */
    val dp = density.density
}

/** One measured slice of something on a page. */
sealed interface Piece { val height: Float }

/** A vertical slice [startY, startY + height) of a measured paragraph. Splitting a paragraph this way keeps
 * justification and hyphenation identical on both pages. */
data class TextPiece(
    val layout: TextLayoutResult,
    val startY: Float,
    override val height: Float,
    val boxed: Boolean,
) : Piece

data class ImagePiece(
    val url: String,
    val tone: PictureTone,
    /** Shown whole (never cropped) inside a box this tall and as wide as the column. */
    val imageH: Float,
    val caption: TextLayoutResult?,
    override val height: Float,
) : Piece

data class RulePiece(override val height: Float) : Piece

/**
 * The opening paragraph with a large first letter. [beside] is set narrow, and its first [LINES] lines run next to
 * the letter; [rest] carries on underneath at full width, its first [restH] pixels on this page.
 */
data class DropCapPiece(
    val cap: TextLayoutResult,
    val indent: Float,
    val beside: TextLayoutResult,
    val besideH: Float,
    val rest: TextLayoutResult?,
    val restH: Float,
) : Piece {
    override val height: Float get() = besideH + restH
    companion object { const val LINES = 3 }
}

/** A line from the story itself, set large between rules. */
data class PullQuotePiece(val layout: TextLayoutResult, val pad: Float) : Piece {
    override val height: Float get() = layout.size.height + 2 * pad
}

/** One page of the paper: part of a story, a section's title or contents, or a back page. */
sealed interface PaperPage { val number: Int }

data class PageSpec(
    override val number: Int,
    val article: Article,
    val pieces: List<Piece>,
    val continues: Boolean,
) : PaperPage

data class SectionPage(override val number: Int, val ordinal: Int, val name: String, val stories: Int, val sources: Int) : PaperPage

data class ContentsLine(val articleId: String, val title: String, val source: String, val page: Int)

data class ContentsPage(override val number: Int, val section: String, val lines: List<ContentsLine>, val rowH: Float) : PaperPage

enum class BackPart { STARS, ON_THIS_DAY, SUDOKU, CROSSWORD }

data class BackPage(override val number: Int, val parts: List<BackPart>, val first: Boolean) : PaperPage

/** A profile printed as its own section. */
data class SectionPlan(val name: String, val feeds: Set<String>)

/** Everything besides the stories that decides how the paper is set. */
data class PaperPlan(
    val sections: List<SectionPlan> = emptyList(),
    val back: List<BackPart> = emptyList(),
    val dropCaps: Boolean = false,
    val pullQuotes: Boolean = false,
)

class PageStyles(private val scale: Float, private val family: FontFamily, private val pal: Palette) {
    private fun s(v: Float) = (v * scale).sp
    val headline = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = s(27f), lineHeight = s(30f), color = pal.ink, letterSpacing = (-0.2).sp)
    val dek = TextStyle(fontFamily = family, fontStyle = FontStyle.Italic, fontSize = s(15f), lineHeight = s(21f), color = pal.inkSoft)
    val body = TextStyle(
        fontFamily = family, fontSize = s(16.5f), lineHeight = s(24.5f), color = pal.ink,
        textAlign = TextAlign.Justify, hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph,
    )
    val bullet = body.copy(textIndent = TextIndent(firstLine = 0.sp, restLine = s(13f)))
    val heading2 = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = s(21f), lineHeight = s(26f), color = pal.ink)
    val heading3 = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = s(18.5f), lineHeight = s(23f), color = pal.ink)
    val heading4 = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = s(16.5f), lineHeight = s(22f), color = pal.ink)
    val quote = body.copy(fontStyle = FontStyle.Italic, color = pal.inkSoft, textIndent = TextIndent(firstLine = s(16f), restLine = s(16f)))
    fun heading(level: Int) = when { level <= 2 -> heading2; level == 3 -> heading3; else -> heading4 }
    val code = TextStyle(fontFamily = FontFamily.Monospace, fontSize = s(12.5f), lineHeight = s(18f), color = pal.ink)
    val caption = TextStyle(fontFamily = family, fontStyle = FontStyle.Italic, fontSize = s(11.5f), lineHeight = s(15f), color = pal.inkSoft)
    val endnote = TextStyle(fontFamily = family, fontStyle = FontStyle.Italic, fontSize = s(13f), lineHeight = s(18f), color = pal.inkSoft)
    val pullQuote = TextStyle(
        fontFamily = family, fontStyle = FontStyle.Italic, fontSize = s(22f), lineHeight = s(28f), color = pal.ink,
        textAlign = TextAlign.Center, lineBreak = LineBreak.Heading,
    )
    /** Tall enough to reach from the top of the first line's capitals to the foot of the third line. */
    fun dropCap(capHeight: Float) = TextStyle(
        fontFamily = family, fontWeight = FontWeight.Bold,
        fontSize = s(((DropCapPiece.LINES - 1) * 24.5f + 16.5f * capHeight) / capHeight), color = pal.ink,
    )
    val codeBg = pal.codeBg
}

/** Sets a list of articles into fixed-size pages. Every article starts on a fresh page. */
class Paginator(
    private val tm: TextMeasurer,
    private val m: PageMetrics,
    private val toneFor: (String) -> PictureTone,
    pal: Palette,
    font: BodyFont,
    textScale: Float,
    private val plan: PaperPlan = PaperPlan(),
) {
    private val k = m.scale * textScale * opticalScale(font)
    private val st = PageStyles(k, familyFor(font), pal)
    /** Height of a capital letter as a share of the type size. */
    private val capHeight = when (font) { BodyFont.TIMES -> 0.66f; BodyFont.CRIMSON -> 0.65f; else -> 0.70f }
    private val pages = mutableListOf<PaperPage>()
    private var cur = mutableListOf<Piece>()
    private var remaining = 0f
    private lateinit var article: Article

    fun paginate(articles: List<Article>): List<PaperPage> {
        // A story belongs to the first section that has its source; the rest is the main news, and comes first.
        val bySection = articles.groupBy { a -> plan.sections.indexOfFirst { a.feedUrl in it.feeds } }
        bySection[-1]?.forEach(::layoutArticle)
        var ordinal = if (bySection[-1].isNullOrEmpty()) 0 else 1
        plan.sections.forEachIndexed { i, section ->
            val stories = bySection[i] ?: return@forEachIndexed
            layoutSection(++ordinal, section, stories)
        }
        layoutBackPages()
        return pages
    }

    /** Title page, "In this section", then the section's stories. */
    private fun layoutSection(ordinal: Int, section: SectionPlan, stories: List<Article>) {
        pages += SectionPage(pages.size + 1, ordinal, section.name, stories.size, stories.distinctBy { it.feedUrl }.size)
        val rowH = m.dp * 78f * k
        val perPage = ((m.contentH - m.dp * 30f) / rowH).toInt().coerceAtLeast(1)
        val chunks = stories.chunked(perPage)
        val at = pages.size
        // Printed once the stories are set and their page numbers are known.
        chunks.forEach { pages += ContentsPage(pages.size + 1, section.name, emptyList(), rowH) }
        val starts = HashMap<String, Int>()
        for (a in stories) {
            starts[a.id] = pages.size + 1
            layoutArticle(a)
        }
        chunks.forEachIndexed { i, chunk ->
            pages[at + i] = ContentsPage(at + i + 1, section.name, chunk.map { ContentsLine(it.id, it.title, it.source, starts.getValue(it.id)) }, rowH)
        }
    }

    /** Puts the back page's parts on as few pages as they fit. */
    private fun layoutBackPages() {
        val width = m.contentW / m.dp
        val room = m.contentH / m.dp
        fun need(p: BackPart): Float = when (p) {
            BackPart.STARS -> 180f + 215f * k * (356f / width).coerceIn(0.8f, 1.3f)
            BackPart.ON_THIS_DAY -> 36f + 100f * k
            BackPart.SUDOKU -> 70f + minOf(width, 300f)
            BackPart.CROSSWORD -> crosswordHeight(width)
        }
        var parts = mutableListOf<BackPart>()
        var left = room - BACK_TITLE_H
        var first = true
        fun print() {
            if (parts.isEmpty()) return
            pages += BackPage(pages.size + 1, parts, first)
            parts = mutableListOf()
            left = room
            first = false
        }
        for (p in plan.back) {
            // On this day fills whatever room its page has left, so a puzzle never goes under it.
            if (parts.isNotEmpty() && (need(p) > left || parts.last() == BackPart.ON_THIS_DAY)) print()
            parts += p
            left -= need(p)
        }
        print()
    }

    private fun flush(continues: Boolean) {
        if (cur.isEmpty()) return
        pages += PageSpec(pages.size + 1, article, cur, continues)
        cur = mutableListOf()
        remaining = m.contentH
    }

    /** Pictures that didn't fit where they appeared; they go at the top of the next page while the text flows on. */
    private val deferred = ArrayDeque<Block.Image>()

    private fun newPage() {
        flush(continues = true)
        if (deferred.isEmpty()) return
        val list = deferred.toList()
        deferred.clear()
        list.forEach { addImage(it) }
    }

    private fun spaceFor(): Float = remaining - if (cur.isEmpty()) 0f else m.gap

    private fun add(p: Piece) {
        remaining -= p.height + if (cur.isEmpty()) 0f else m.gap
        cur += p
    }

    private fun measure(text: String, style: TextStyle, width: Float): TextLayoutResult = measure(AnnotatedString(text), style, width)

    private fun measure(text: AnnotatedString, style: TextStyle, width: Float): TextLayoutResult =
        tm.measure(text, style, constraints = Constraints(maxWidth = width.toInt().coerceAtLeast(1)))

    /** Applies bold, italic, code and link spans from the article to the text. */
    private fun rich(text: String, spans: List<Span>): AnnotatedString = buildAnnotatedString {
        append(text)
        for (sp in spans) {
            val start = sp.start.coerceIn(0, text.length)
            val end = sp.end.coerceIn(start, text.length)
            if (end <= start) continue
            if (sp.style and Span.BOLD != 0) addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
            if (sp.style and Span.ITALIC != 0) addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
            if (sp.style and Span.CODE != 0) addStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 0.86.em, background = st.codeBg), start, end,
            )
            if (sp.style and Span.LINK != 0) {
                addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
                sp.url?.let { addStringAnnotation(LINK_TAG, it, start, end) }
            }
        }
    }

    private fun addText(text: String, style: TextStyle, boxed: Boolean = false) = addText(AnnotatedString(text), style, boxed)

    private fun addText(text: AnnotatedString, style: TextStyle, boxed: Boolean = false) {
        if (text.isBlank()) return
        val pad = if (boxed) m.boxPad else 0f
        flow(measure(text, style, m.contentW - 2 * pad), 0f, boxed)
    }

    /** Sets a measured paragraph from [from] down, carrying on over as many pages as it needs. */
    private fun flow(layout: TextLayoutResult, from: Float, boxed: Boolean) {
        val pad = if (boxed) m.boxPad else 0f
        val total = layout.size.height.toFloat()
        var start = from
        var guard = 0
        while (start < total - 0.5f && guard++ < 500) {
            val avail = spaceFor() - 2 * pad
            if (total - start <= avail) {
                add(TextPiece(layout, start, total - start + 2 * pad, boxed))
                return
            }
            val first = layout.getLineForVerticalPosition(start + 1f)
            var last = layout.getLineForVerticalPosition((start + avail).coerceAtLeast(start + 1f))
            while (last >= first && layout.getLineBottom(last) - start > avail + 0.5f) last--
            val fit = last - first + 1
            val minLines = if (cur.isEmpty()) 1 else 2
            if (fit < minLines) {
                if (cur.isEmpty()) last = first else { newPage(); continue }
            }
            val end = layout.getLineBottom(last)
            add(TextPiece(layout, start, end - start + 2 * pad, boxed))
            start = end
            newPage()
        }
    }

    /** Sets the opening paragraph with a drop cap. Returns false, having set nothing, when it doesn't suit one. */
    private fun addDropCap(b: Block.Para): Boolean {
        val lines = DropCapPiece.LINES
        val text = b.text
        // Latin capitals only: in many scripts the first letter can't be cut from the word.
        if (b.quote || text.length < 160 || text[0] !in 'A'..'Z' || text[1].isDigit()) return false
        val cap = measure(text.substring(0, 1), st.dropCap(capHeight), m.contentW)
        val indent = cap.getLineRight(0) + m.dp * 6f
        val all = rich(text, b.spans)
        val from = if (text[1] == ' ') 2 else 1
        val run = all.subSequence(from, all.length)
        val beside = measure(run, st.body, m.contentW - indent)
        if (beside.lineCount <= lines + 1) return false
        val end = beside.getLineEnd(lines - 1)
        val tail = run.subSequence(end, run.length)
        val rest = if (tail.isBlank()) null else measure(tail, st.body, m.contentW)
        // The line under the drop cap keeps the same distance as the lines beside it.
        val besideH = if (rest == null) beside.getLineBottom(lines - 1)
        else beside.getLineBaseline(lines - 1) + (beside.getLineBaseline(1) - beside.getLineBaseline(0)) - rest.getLineBaseline(0)
        if (spaceFor() < besideH) newPage()
        var restH = 0f
        if (rest != null) {
            val room = spaceFor() - besideH
            for (i in 0 until rest.lineCount) if (rest.getLineBottom(i) <= room) restH = rest.getLineBottom(i) else break
        }
        add(DropCapPiece(cap, indent, beside, besideH, rest, restH))
        if (rest != null && restH < rest.size.height - 0.5f) {
            newPage()
            flow(rest, restH, boxed = false)
        }
        return true
    }

    private fun addPullQuote(text: String) {
        val layout = measure("\u201c$text\u201d", st.pullQuote, m.contentW - m.dp * 16f)
        val piece = PullQuotePiece(layout, m.dp * 14f)
        // Never at the top or the foot of a page on its own, and never worth a gap.
        if (cur.isEmpty() || spaceFor() < piece.height + m.gap + 4 * lineHeightPx(st.body)) return
        add(piece)
    }

    private fun lineHeightPx(style: TextStyle): Float = measure("Xg", style, m.contentW).size.height.toFloat()

    private fun layoutArticle(a: Article) {
        if (cur.isNotEmpty()) flush(continues = false)
        deferred.clear()
        article = a
        remaining = m.contentH

        addText(a.title, st.headline)
        if (a.dek.isNotBlank()) addText(a.dek, st.dek)
        if (spaceFor() >= m.ruleH) add(RulePiece(m.ruleH))

        val bodyLine = lineHeightPx(st.body)
        val tone = toneFor(a.feedUrl)
        val opening = if (plan.dropCaps) a.blocks.firstOrNull { it is Block.Para } else null
        val quotes = if (plan.pullQuotes) PullQuotes.choose(a.blocks) else emptyMap()
        a.blocks.forEachIndexed { i, b ->
            when (b) {
                is Block.Para -> {
                    quotes[i]?.let(::addPullQuote)
                    if (b !== opening || !addDropCap(b)) addText(rich(b.text, b.spans), if (b.quote) st.quote else st.body)
                }
                is Block.Bullet -> addText(rich(b.text, b.spans), st.bullet)
                is Block.Code -> addText(b.text, st.code, boxed = true)
                is Block.Heading -> {
                    // Keep a heading with at least three lines of what follows it.
                    val style = st.heading(b.level)
                    val h = measure(b.text, style, m.contentW).size.height
                    if (cur.isNotEmpty() && spaceFor() < h + m.gap + 3 * bodyLine) newPage()
                    addText(b.text, style)
                }
                is Block.Image -> if (tone != PictureTone.HIDDEN) addImage(b)
            }
        }

        val host = runCatching { URI(a.link).host?.removePrefix("www.") }.getOrNull()
        while (deferred.isNotEmpty()) newPage()
        if (!host.isNullOrBlank()) addText("Long-press this page to open the story on $host.", st.endnote)
        flush(continues = false)
    }

    private fun addImage(b: Block.Image) {
        val cap = b.caption.takeIf { it.isNotBlank() }?.let { measure(it, st.caption, m.contentW) }
        val capH = cap?.let { m.captionGap + it.size.height } ?: 0f
        // The whole picture always shows: its natural height at column width, at most a full page.
        val natural = if (b.w > 0 && b.h > 0) m.contentW * b.h / b.w else m.contentW * 0.62f
        val fullH = minOf(natural, m.contentH - capH).coerceAtLeast(m.contentH * 0.12f)
        val space = spaceFor()
        val imgH = when {
            cur.isEmpty() || space >= fullH + capH -> fullH
            // A little short of room: show the whole picture a bit smaller rather than leave a gap.
            space - capH >= fullH * 0.7f && space - capH >= m.contentH * 0.2f -> space - capH
            else -> {
                // No room: keep setting the text and put the picture at the top of the next page.
                deferred.addLast(b)
                return
            }
        }
        add(ImagePiece(b.url, toneFor(article.feedUrl), imgH, cap, imgH + capH))
    }
}

const val LINK_TAG = "url"

internal const val BACK_TITLE_H = 74f

/** Height in dp the crossword needs on a page this wide: beside its clues when there is room, or above them. */
internal fun crosswordHeight(width: Float): Float = if (width >= 300f) 222f else 380f

/** Something tappable on a page. */
sealed interface PageTarget {
    data class Link(val url: String) : PageTarget
    data class Picture(val url: String) : PageTarget
}

/**
 * Finds the link or picture under a tap at ([x], [y]) in page coordinates, walking the pieces in the same
 * order and spacing as [NewsPage] lays them out.
 */
fun hitTest(spec: PageSpec, m: PageMetrics, x: Float, y: Float): PageTarget? {
    if (x < m.padX || x > m.pageW - m.padX) return null
    var top = m.padTop + m.stripH + m.stripGap
    for (p in spec.pieces) {
        val bottom = top + p.height
        if (y in top..bottom) {
            return when (p) {
                is ImagePiece -> if (y <= top + p.imageH) PageTarget.Picture(p.url) else null
                is TextPiece -> {
                    val pad = if (p.boxed) m.boxPad else 0f
                    linkAt(p.layout, androidx.compose.ui.geometry.Offset(x - m.padX - pad, y - top - pad + p.startY))
                }
                is DropCapPiece -> {
                    val at = androidx.compose.ui.geometry.Offset(x - m.padX, y - top)
                    val inRest = at.y > p.besideH
                    val layout = if (inRest) p.rest else p.beside
                    if (layout == null || (!inRest && at.x < p.indent)) null
                    else linkAt(layout, if (inRest) at.copy(y = at.y - p.besideH) else at.copy(x = at.x - p.indent))
                }
                is RulePiece, is PullQuotePiece -> null
            }
        }
        top = bottom + m.gap
    }
    return null
}

private fun linkAt(layout: TextLayoutResult, at: androidx.compose.ui.geometry.Offset): PageTarget? {
    val text = layout.layoutInput.text
    val off = layout.getOffsetForPosition(at)
    val box = layout.getBoundingBox(off.coerceIn(0, (text.length - 1).coerceAtLeast(0)))
    val slop = 24f
    if (at.x < box.left - slop || at.x > box.right + slop || at.y < box.top - slop || at.y > box.bottom + slop) return null
    val before = (off - 1).coerceAtLeast(0)
    val link = text.getStringAnnotations(LINK_TAG, off, off).firstOrNull() ?: text.getStringAnnotations(LINK_TAG, before, before).firstOrNull()
    return link?.let { PageTarget.Link(it.item) }
}
