package com.imtrinity94.hingetimes.ui.reader

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.imtrinity94.hingetimes.ReadingSettings
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.Block
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.data.PictureTone
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.Masthead
import com.imtrinity94.hingetimes.ui.theme.Paper
import com.imtrinity94.hingetimes.ui.theme.Tinos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReaderScreen(
    articles: List<Article>,
    hasFeeds: Boolean,
    refreshing: Boolean,
    defaultTone: PictureTone,
    feedTones: Map<String, PictureTone>,
    onlySource: String?,
    spread: Boolean,
    page: Int,
    onPageChange: (Int) -> Unit,
    onOpenSources: () -> Unit,
    onRefresh: () -> Unit,
    onShowAll: () -> Unit,
    onOpenSettings: () -> Unit,
    reading: ReadingSettings,
    jumpTo: String? = null,
    onJumped: () -> Unit = {},
    starredIds: Set<String> = emptySet(),
    onToggleStar: (Article) -> Unit = {},
    starredView: Boolean = false,
    /** The profile being read, or null for all sources. */
    profileName: String? = null,
) {
    val context = LocalContext.current
    val reduceMotion = remember {
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }

    Column(Modifier.fillMaxSize()) {
        // Masthead bar. Wide screens: date · centred masthead · actions. Narrow screens: masthead · actions.
        BoxWithConstraints(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp)) {
            val wide = maxWidth >= 560.dp
            val actions = @Composable {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeaderAction(if (refreshing) "Updating…" else "Update", enabled = !refreshing && hasFeeds, onClick = onRefresh)
                    HeaderAction("Sources", enabled = true, onClick = onOpenSources)
                    HeaderAction("Aa", enabled = true, onClick = onOpenSettings, description = "Reading settings")
                }
            }
            if (wide) {
                Text(
                    SimpleDateFormat("EEE d MMM", Locale.ENGLISH).format(Date()),
                    fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = InkSoft,
                    maxLines = 1, modifier = Modifier.align(Alignment.CenterStart),
                )
                Text(
                    "The Hinge Times", fontFamily = Masthead, fontSize = 28.sp, color = Ink, maxLines = 1,
                    modifier = Modifier.align(Alignment.Center).clickable(onClickLabel = "Open sources", role = Role.Button, onClick = onOpenSources),
                )
                Box(Modifier.align(Alignment.CenterEnd)) { actions() }
            } else {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Text(
                            "The Hinge Times", fontFamily = Masthead, fontSize = 21.sp, color = Ink,
                            maxLines = 1, softWrap = false,
                            modifier = Modifier.clickable(onClickLabel = "Open sources", role = Role.Button, onClick = onOpenSources),
                        )
                    }
                    actions()
                }
            }
        }
        HorizontalDivider(color = Ink, thickness = 1.dp)
        if (onlySource != null) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (starredView) "Your starred stories" else "Reading only $onlySource", fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 14.sp, color = InkSoft,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                HeaderAction("Back to the paper", enabled = true, onClick = onShowAll)
            }
            HorizontalDivider(color = Ink, thickness = 1.dp)
        }

        Box(Modifier.fillMaxWidth().weight(1f)) {
            when {
                !hasFeeds -> EmptyState(
                    title = "Your paper is empty",
                    body = "Add a blog or website and its posts arrive here, set like a newspaper.",
                    action = "Add a source", onAction = onOpenSources,
                )
                starredView && articles.isEmpty() -> EmptyState(
                    title = "No starred stories yet",
                    body = "Tap the \u2606 at the top right of any page to keep that story here.",
                    action = null, onAction = null,
                )
                articles.isEmpty() && refreshing -> EmptyState("Printing today's edition…", "Fetching your sources.", null, null)
                articles.isEmpty() -> EmptyState(
                    title = "Nothing to read yet",
                    body = "Your sources haven't published anything we could read.",
                    action = "Update", onAction = onRefresh,
                )
                else -> Edition(
                    articles, defaultTone, feedTones, reading, spread, page, onPageChange, reduceMotion,
                    endNote = when {
                        starredView -> "That's all your starred stories."
                        onlySource != null -> "That's all from $onlySource for now."
                        profileName != null -> "That's the end of today's $profileName."
                        else -> "That's the end of today's edition."
                    },
                    jumpTo = jumpTo, onJumped = onJumped,
                    starredIds = starredIds, onToggleStar = onToggleStar,
                ) { url ->
                    if (url.isNotBlank()) runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }
    }
}

@Composable
private fun Edition(
    articles: List<Article>,
    defaultTone: PictureTone,
    feedTones: Map<String, PictureTone>,
    reading: ReadingSettings,
    spread: Boolean,
    page: Int,
    onPageChange: (Int) -> Unit,
    reduceMotion: Boolean,
    endNote: String,
    jumpTo: String?,
    onJumped: () -> Unit,
    starredIds: Set<String>,
    onToggleStar: (Article) -> Unit,
    openLink: (String) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val metrics = remember(w, h, spread, density) { PageMetrics(if (spread) w / 2f else w, h, density) }
        val measurer = rememberTextMeasurer(cacheSize = 0)
        val pal = LocalPalette.current
        val pages by produceState<List<PageSpec>?>(null, articles, metrics, defaultTone, feedTones, reading, pal) {
            value = withContext(Dispatchers.Default) {
                Paginator(
                    measurer, metrics,
                    toneFor = { url -> feedTones[url] ?: defaultTone },
                    pal = pal, font = reading.font, textScale = reading.textScale,
                ).paginate(articles)
            }
        }
        val list = pages
        if (list == null) {
            EmptyState("Setting the pages…", "", null, null)
        } else {
            var viewer by remember { mutableStateOf<Pair<List<Block.Image>, Int>?>(null) }
            // One extra page at the end says the edition is over, so a turn past the last story never looks stuck.
            val count = list.size + 1
            LaunchedEffect(count) { if (page >= count) onPageChange(0) }
            // Opened from the front page: go to the first page of that story.
            LaunchedEffect(list, jumpTo) {
                if (jumpTo != null) {
                    val idx = list.indexOfFirst { it.article.id == jumpTo }
                    if (idx >= 0) onPageChange(idx)
                    onJumped()
                }
            }
            PreloadPages(list, metrics, page.coerceIn(0, count - 1), spread)
            BookView(
                pageCount = count,
                spread = spread,
                page = page.coerceIn(0, count - 1),
                onPageChange = onPageChange,
                reduceMotion = reduceMotion,
                // Pictures and links open on a long press, so a plain tap anywhere always turns the page.
                onLongPress = { idx, at ->
                    list.getOrNull(idx)?.let { spec ->
                        when (val target = hitTest(spec, metrics, at.x, at.y)) {
                            is PageTarget.Link -> openLink(target.url)
                            is PageTarget.Picture -> {
                                val pictures = spec.article.blocks.filterIsInstance<Block.Image>()
                                viewer = pictures to pictures.indexOfFirst { it.url == target.url }.coerceAtLeast(0)
                            }
                            null -> openLink(spec.article.link)
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
                paper = pal.paper,
                onTap = { idx, at ->
                    val spec = list.getOrNull(idx)
                    // The star: the right-hand end of the strip at the top of the page (a finger-sized area).
                    val starW = with(density) { 56.dp.toPx() }
                    val starH = metrics.padTop + metrics.stripH + with(density) { 10.dp.toPx() }
                    if (spec != null && at.y <= starH && at.x >= metrics.pageW - metrics.padX - starW) {
                        onToggleStar(spec.article)
                        true
                    } else {
                        false
                    }
                },
            ) { idx ->
                NewsPage(
                    list.getOrNull(idx), metrics, list.size, endNote = if (idx == list.size) endNote else null,
                    starred = list.getOrNull(idx)?.article?.id in starredIds,
                )
            }
            viewer?.let { (pictures, start) ->
                if (pictures.isNotEmpty()) ImageViewer(pictures, start, onClose = { viewer = null })
            }
        }
    }
}

@Composable
private fun HeaderAction(label: String, enabled: Boolean, onClick: () -> Unit, description: String? = null) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp),
        modifier = Modifier.heightIn(min = 48.dp).then(
            if (description != null) Modifier.semantics { contentDescription = description } else Modifier
        ),
    ) {
        Text(label, fontFamily = Tinos, fontSize = 15.sp, color = if (enabled) Ink else InkSoft, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun EmptyState(title: String, body: String, action: String?, onAction: (() -> Unit)?) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, fontFamily = Tinos, fontSize = 26.sp, color = Ink, textAlign = TextAlign.Center)
        if (body.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(body, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = InkSoft, textAlign = TextAlign.Center)
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
            ) { Text(action, fontFamily = Tinos, fontSize = 16.sp) }
        }
    }
}
