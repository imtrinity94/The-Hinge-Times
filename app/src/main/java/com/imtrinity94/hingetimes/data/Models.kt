package com.imtrinity94.hingetimes.data

/**
 * A source the reader subscribes to. [tone] overrides the default picture setting; null means "use the default".
 * [fullText]: when the feed only carries a summary, read the article from the website. Off unless the reader turns it on.
 */
data class Feed(
    val feedUrl: String,
    val title: String,
    val siteUrl: String,
    val tone: PictureTone? = null,
    val fullText: Boolean = false,
)

/**
 * A named group of sources (Tech, Work, My blog), to read just those. A source can be in several profiles or none.
 * [feeds] holds feed addresses.
 */
data class Profile(
    val id: String,
    val name: String,
    val feeds: Set<String>,
)

/** Inline formatting inside a paragraph, as character offsets into its text. */
/** [url] is set for links, so they can be opened from the page. */
data class Span(val start: Int, val end: Int, val style: Int, val url: String? = null) {
    companion object {
        const val BOLD = 1
        const val ITALIC = 2
        const val CODE = 4
        const val LINK = 8
    }
}

/** One structural piece of an article body, after the HTML is simplified for print. */
sealed interface Block {
    data class Para(val text: String, val spans: List<Span> = emptyList(), val quote: Boolean = false) : Block
    /** level 2 = section, 3 = sub-section, 4 = minor heading. */
    data class Heading(val text: String, val level: Int = 2) : Block
    data class Bullet(val text: String, val spans: List<Span> = emptyList()) : Block
    data class Code(val text: String) : Block
    /** [w] and [h] are the picture's size from the HTML when known (0 = unknown); only their ratio is used. */
    data class Image(val url: String, val caption: String, val w: Int = 0, val h: Int = 0) : Block
}

data class Article(
    val id: String,
    val feedUrl: String,
    val source: String,
    val title: String,
    val link: String,
    val dateMillis: Long,
    val dek: String,
    val blocks: List<Block>,
)

/** A feed found from an address the user typed, shown before subscribing. */
data class Discovered(
    val feed: Feed,
    val latestTitles: List<String>,
)

enum class PictureTone(val label: String) {
    SOFT("Soft grey"),
    BW("Black and white"),
    ORIGINAL("Colour"),
    HIDDEN("No pictures"),
}
