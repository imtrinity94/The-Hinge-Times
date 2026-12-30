package com.imtrinity94.hingetimes.data

/** The week's starred stories, and ones worth a second chance that were never opened. */
data class SundayEdition(val lead: Article, val starred: List<Article>, val missed: List<Article>) {
    /** In reading order. */
    val articles: List<Article> get() = listOf(lead) + (starred + missed).filter { it.id != lead.id }
    val minutes: Int get() = articles.sumOf { readingMinutes(it) }
}

fun words(a: Article): Int = a.blocks.sumOf { b ->
    when (b) {
        is Block.Para -> b.text
        is Block.Bullet -> b.text
        is Block.Heading -> b.text
        else -> ""
    }.split(' ').count { it.isNotBlank() }
}

fun readingMinutes(a: Article): Int = ((words(a) + 110) / 220).coerceAtLeast(1)

object Sunday {
    private const val WEEK = 7L * 24 * 60 * 60 * 1000
    private const val MOST = 8

    fun build(articles: List<Article>, starred: List<Article>, read: Map<String, Long>, starTimes: Map<String, Long>, now: Long): SundayEdition? {
        // Stars from before 0.17.0 have no time, so the story's own date stands in for it.
        val stars = starred.filter { now - (starTimes[it.id] ?: it.dateMillis) <= WEEK }.take(MOST)
        val starredIds = starred.map { it.id }.toSet()
        val unread = articles.filter { now - it.dateMillis <= WEEK && it.id !in read && it.id !in starredIds }
        // Sources take turns, and each offers its longest reads first.
        val queues = unread.groupBy { it.feedUrl }.values.map { l -> ArrayDeque(l.sortedByDescending { words(it).coerceAtMost(1500) }) }
        val missed = mutableListOf<Article>()
        while (missed.size < MOST && queues.any { it.isNotEmpty() }) {
            for (q in queues) if (missed.size < MOST) q.removeFirstOrNull()?.let { missed += it }
        }
        val pool = stars + missed
        val lead = pool.firstOrNull { a -> a.blocks.take(12).any { it is Block.Image } } ?: pool.firstOrNull() ?: return null
        return SundayEdition(lead, stars.filter { it.id != lead.id }, missed.filter { it.id != lead.id })
    }
}
