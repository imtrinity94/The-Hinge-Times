package com.imtrinity94.hingetimes.ui.reader

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Scale
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.Block
import com.imtrinity94.hingetimes.data.PictureTone
import kotlin.math.roundToInt

/** Pages whose pictures are kept ready to draw, counted from the open page. */
private const val READY_PAGES = 4

/** Pages whose pictures are downloaded to the phone, counted from the open page. */
private const val DOWNLOADED_PAGES = 12

/** Loads the pictures of the next pages before they are turned to, so they are there when the page opens. */
@Composable
fun PreloadPages(pages: List<PaperPage>, metrics: PageMetrics, page: Int, spread: Boolean) {
    val context = LocalContext.current
    val asked = remember(pages) { HashSet<String>() }
    LaunchedEffect(pages, page, spread) {
        val open = if (spread) 2 else 1
        val width = (metrics.pageW - 2 * metrics.padX).roundToInt().coerceAtLeast(1)
        for (i in page + open until minOf(pages.size, page + open + DOWNLOADED_PAGES)) {
            val ready = i < page + open + READY_PAGES
            (pages[i] as? PageSpec)?.pieces.orEmpty().filterIsInstance<ImagePiece>().forEach { p ->
                if (ready) {
                    if (asked.add("ready " + p.url)) {
                        // The size the page shows it at, so the page uses this copy as it is.
                        context.imageLoader.enqueue(
                            ImageRequest.Builder(context).data(p.url).size(width, p.imageH.roundToInt().coerceAtLeast(1)).scale(Scale.FIT).build()
                        )
                    }
                } else if (asked.add(p.url)) {
                    download(context, p.url)
                }
            }
        }
    }
}

/** Downloads the first pictures of the newest stories while the front page is open. */
@Composable
fun PreloadStories(edition: List<Article>, toneFor: (String) -> PictureTone) {
    val context = LocalContext.current
    LaunchedEffect(edition) {
        edition.take(6).filter { toneFor(it.feedUrl) != PictureTone.HIDDEN }
            .flatMap { a -> a.blocks.filterIsInstance<Block.Image>().take(2) }
            .forEach { download(context, it.url) }
    }
}

/** Puts a picture in the phone's picture store without keeping it in memory. */
private fun download(context: Context, url: String) {
    context.imageLoader.enqueue(ImageRequest.Builder(context).data(url).size(1).memoryCachePolicy(CachePolicy.DISABLED).build())
}
