package com.imtrinity94.hingetimes.ui.reader

import com.imtrinity94.hingetimes.data.Block
import kotlin.math.abs

/** Finds lines worth setting large in long stories. A pull quote is always a whole sentence from the story. */
internal object PullQuotes {

    private const val LONG_STORY = 3000
    private const val SPACING = 3500
    private val weakStart = setOf(
        "and", "but", "so", "or", "it", "this", "that", "these", "those", "he", "she", "they", "there", "also", "however",
        "for", "then", "here", "as", "if", "its", "their", "his", "her", "which", "because",
    )
    private val sentenceEnd = Regex("(?<=[.!?])\\s+(?=[A-Z])")

    /** Which paragraphs (by block index) get a quote printed above them, and the quote: one that comes a little later. */
    fun choose(blocks: List<Block>): Map<Int, String> {
        val paras = blocks.mapIndexedNotNull { i, b -> (b as? Block.Para)?.takeIf { !it.quote }?.let { i to it.text } }
        val total = paras.sumOf { it.second.length }
        if (total < LONG_STORY || paras.size < 6) return emptyMap()
        val out = LinkedHashMap<Int, String>()
        var seen = 0
        var lastAt = -SPACING + 1200 // not before the story has got going
        for (n in 1 until paras.size - 1) {
            seen += paras[n - 1].second.length
            if (out.size == 2 || seen - lastAt < SPACING || total - seen < 700) continue
            // Look in this paragraph and the next one.
            val best = listOf(paras[n], paras[n + 1]).flatMap { it.second.split(sentenceEnd) }.map { it.trim() }.filter(::good)
                .minByOrNull { abs(it.length - 80) } ?: continue
            out[paras[n].first] = best.trimEnd('.')
            lastAt = seen
        }
        return out
    }

    private fun good(s: String): Boolean {
        if (s.length !in 45..130 || s.last() != '.' || !s.first().isUpperCase()) return false
        if (s.any { it in "\"\u201c\u201d()[]:;/@#<>{}=_|" } || s.count { it.isDigit() } > 2) return false
        return s.substringBefore(' ').lowercase().trimEnd(',') !in weakStart
    }
}
