package com.imtrinity94.hingetimes.data

/** A source the reader subscribes to. */
data class Feed(
    val feedUrl: String,
    val title: String,
    val siteUrl: String,
)

/** One structural piece of an article body, after the HTML is simplified for print. */
sealed interface Block {
    data class Para(val text: String) : Block
    data class Heading(val text: String) : Block
    data class Bullet(val text: String) : Block
    data class Code(val text: String) : Block
    data class Image(val url: String, val caption: String) : Block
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

enum class PictureTone { SOFT, BW, ORIGINAL, HIDDEN }
