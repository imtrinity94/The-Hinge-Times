package com.imtrinity94.hingetimes.ui.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import com.imtrinity94.hingetimes.ReadingSettings
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.PictureTone
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** An edition set into pages of one size. */
class SetPaper(val articles: List<Article>, val metrics: PageMetrics, val pages: List<PaperPage>) {
    /** The page each story starts on. */
    val pageOf: Map<String, Int> = HashMap<String, Int>().also { m ->
        pages.forEach { p -> if (p is PageSpec) m.getOrPut(p.article.id) { p.number } }
    }

    fun fits(w: Float, h: Float) = abs(metrics.pageW - w) < 2f && abs(metrics.pageH - h) < 2f
}

/**
 * Sets [articles] into pages of [w] by [h] pixels, off the main thread. The last paper stays until the next one is
 * ready. While not [active] nothing is set, so changes under Aa cost nothing until the reader returns to the paper.
 */
@Composable
fun rememberSetPaper(
    articles: List<Article>,
    w: Float,
    h: Float,
    defaultTone: PictureTone,
    feedTones: Map<String, PictureTone>,
    reading: ReadingSettings,
    plan: PaperPlan,
    active: Boolean,
    waitMillis: Long = 0,
): SetPaper? {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    val pal = LocalPalette.current
    var paper by remember { mutableStateOf<SetPaper?>(null) }
    val made = remember { arrayOfNulls<Any>(1) }
    val key = listOf(articles, w, h, density.density, density.fontScale, defaultTone, feedTones, reading.font, reading.textScale, pal, plan)
    LaunchedEffect(key, active) {
        if (!active || w < 1f || h < 1f || made[0] == key) return@LaunchedEffect
        if (waitMillis > 0) delay(waitMillis)
        paper = withContext(Dispatchers.Default) {
            val metrics = PageMetrics(w, h, density)
            SetPaper(
                articles, metrics,
                Paginator(
                    measurer, metrics, toneFor = { url -> feedTones[url] ?: defaultTone },
                    pal = pal, font = reading.font, textScale = reading.textScale, plan = plan,
                ).paginate(articles),
            )
        }
        made[0] = key
    }
    return paper
}
