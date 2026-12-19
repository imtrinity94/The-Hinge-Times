package com.imtrinity94.hingetimes.ui.front

import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.Block
import com.imtrinity94.hingetimes.data.PictureTone

/** One story as the front page shows it. */
data class FrontStory(
    val article: Article,
    val summary: String,
    val picture: Block.Image?,
    val tone: PictureTone,
)

/** The front page: a lead, stories beside it, two rows of columns and an In brief list. Any slot can be empty. */
data class FrontEdition(
    val lead: FrontStory?,
    val side: List<FrontStory>,
    val row1: List<FrontStory>,
    val row2: List<FrontStory>,
    val brief: List<FrontStory>,
) {
    val count: Int get() = listOfNotNull(lead).size + side.size + row1.size + row2.size + brief.size
}

/**
 * Chooses which stories go where on the front page. The rules keep any one feed's quirks from breaking it:
 * - the lead is the newest recent story with a wide enough, landscape picture; otherwise the newest story,
 *   set as a text lead;
 * - at most two stories from one source in the top half, then sources take turns;
 * - stories older than two weeks only appear in In brief;
 * - duplicates (same link, or near-identical title) appear once;
 * - summaries are cleaned of feed boilerplate and kept to about two sentences.
 */
object FrontPicker {

    private const val DAY = 24L * 60 * 60 * 1000
    private const val FRESH_DAYS = 14

    fun build(articles: List<Article>, toneFor: (String) -> PictureTone, now: Long = System.currentTimeMillis()): FrontEdition {
        // Duplicates.
        val seenLinks = HashSet<String>()
        val seenTitles = HashSet<String>()
        val unique = articles.filter { a ->
            val link = a.link.substringBefore('?').trimEnd('/').lowercase()
            val title = a.title.lowercase().replace(Regex("[^a-z0-9\\p{L}]+"), " ").trim()
            val dup = (link.isNotEmpty() && !seenLinks.add(link)) || (title.length > 12 && !seenTitles.add(title))
            !dup
        }
        val fresh = unique.filter { it.dateMillis <= 0 || now - it.dateMillis <= FRESH_DAYS * DAY }
        val old = unique - fresh.toSet()

        val leadArticle = fresh.take(10).firstOrNull { leadPicture(it, toneFor) != null } ?: fresh.firstOrNull() ?: old.firstOrNull()
        val lead = leadArticle?.let { story(it, toneFor, forLead = true) }

        // Sources take turns, newest first within each source.
        val queue = interleave(fresh.filter { it != leadArticle }).toMutableList()
        val perSource = HashMap<String, Int>()
        leadArticle?.let { perSource[it.feedUrl] = 1 }

        fun take(n: Int, quota: Boolean, wantPicture: Boolean = false): List<FrontStory> {
            val out = mutableListOf<FrontStory>()
            // First pass prefers stories with a picture where the slot shows one.
            val passes = if (wantPicture) listOf(true, false) else listOf(false)
            for (needPic in passes) {
                val iter = queue.iterator()
                while (iter.hasNext() && out.size < n) {
                    val a = iter.next()
                    if (quota && (perSource[a.feedUrl] ?: 0) >= 2) continue
                    val s = story(a, toneFor, forLead = false)
                    if (needPic && s.picture == null) continue
                    out += s
                    perSource[a.feedUrl] = (perSource[a.feedUrl] ?: 0) + 1
                    iter.remove()
                }
            }
            return out
        }

        val side = take(3, quota = true, wantPicture = true)
        val row1 = take(8, quota = false)
        val row2 = take(2, quota = false, wantPicture = true)
        val brief = (queue.take(6) + old.take((6 - queue.size).coerceAtLeast(0))).take(6)
            .map { story(it, toneFor, forLead = false) }
        return FrontEdition(lead, side, row1, row2, brief)
    }

    private fun interleave(list: List<Article>): List<Article> {
        val bySource = LinkedHashMap<String, ArrayDeque<Article>>()
        list.forEach { bySource.getOrPut(it.feedUrl) { ArrayDeque() }.addLast(it) }
        val out = mutableListOf<Article>()
        while (bySource.values.any { it.isNotEmpty() }) {
            bySource.values.forEach { q -> q.removeFirstOrNull()?.let { out += it } }
        }
        return out
    }

    private fun story(a: Article, toneFor: (String) -> PictureTone, forLead: Boolean): FrontStory {
        val tone = toneFor(a.feedUrl)
        val pic = if (forLead) leadPicture(a, toneFor) ?: anyPicture(a, tone) else anyPicture(a, tone)
        return FrontStory(a, summary(a), pic, tone)
    }

    /** A picture good enough to lead: known size, at least 600 px wide, landscape. */
    private fun leadPicture(a: Article, toneFor: (String) -> PictureTone): Block.Image? {
        if (toneFor(a.feedUrl) == PictureTone.HIDDEN) return null
        return a.blocks.asSequence().filterIsInstance<Block.Image>().take(3).firstOrNull {
            it.w >= 600 && it.h > 0 && it.w.toFloat() / it.h in 1.15f..2.6f
        }
    }

    /** Any picture that isn't obviously an icon. Unknown sizes are allowed; the page shows them whole. */
    private fun anyPicture(a: Article, tone: PictureTone): Block.Image? {
        if (tone == PictureTone.HIDDEN) return null
        return a.blocks.asSequence().filterIsInstance<Block.Image>().take(3).firstOrNull {
            (it.w == 0 || it.w >= 240) && (it.h == 0 || it.h >= 140)
        }
    }

    private val boilerplate = listOf(
        Regex("The post .* appeared first on .*", RegexOption.IGNORE_CASE),
        Regex("\\b(Continue reading|Read more|Read the full (story|article))\\b.*$", RegexOption.IGNORE_CASE),
        Regex("\\[(…|\\.\\.\\.|&hellip;)]"),
        Regex("\\[/?[a-z_]+[^\\]]*]"), // leftover shortcodes
    )

    /** About two clean sentences, from the standfirst or the first real paragraph. */
    fun summary(a: Article): String {
        val firstPara = a.blocks.asSequence().filterIsInstance<Block.Para>().map { it.text.trim() }.firstOrNull { t ->
            t.length > 40 && !t.startsWith("Credit:", true) && !t.startsWith("Image:", true) &&
                !t.startsWith("TL;DR", true) && !t.startsWith("Photo:", true)
        }.orEmpty()
        var s = a.dek.ifBlank { firstPara }
        boilerplate.forEach { s = s.replace(it, "") }
        s = s.replace(Regex("\\s+"), " ").trim()
        if (s.isEmpty()) return ""
        val sentences = Regex("(?<=[.!?])\\s+").split(s)
        var out = sentences.first()
        if (out.length < 120 && sentences.size > 1) out += " " + sentences[1]
        if (out.length > 240) out = out.take(240).substringBeforeLast(' ').trimEnd(',', ';', ':') + "…"
        return out
    }
}
