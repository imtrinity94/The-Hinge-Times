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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.widthIn
import com.imtrinity94.hingetimes.ui.Nameplate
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
import kotlinx.coroutines.delay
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
    /** Tapping the paper's name: always the front page. */
    onHome: () -> Unit,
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
    /** Names the view when it is neither the paper nor one source: the starred stories or the Sunday edition. */
    viewTitle: String? = null,
    /** The full edition, already set into pages for this screen; null for every other view. */
    paper: SetPaper? = null,
    /** True for the full edition, whose pages come from outside as [paper]. */
    fullEdition: Boolean = false,
    back: BackContent? = null,
    onAction: (PageAction) -> Unit = {},
    /** The scissors: the story, and some text from the open page. */
    onCut: (Article, String?) -> Unit = { _, _ -> },
    /** Stories whose pages stayed open for a few seconds. */
    onSeen: (List<String>) -> Unit = {},
) {
    val context = LocalContext.current
    val reduceMotion = remember {
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }

    Column(Modifier.fillMaxSize()) {
        // Masthead bar. Wide screens: date · centred masthead · actions. Narrow screens: masthead · actions.
        BoxWithConstraints(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp)) {
            val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val wide = maxWidth >= 640.dp * scale
            val beside = maxWidth - 430.dp * scale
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
                Nameplate(
                    "The Hinge Times", 30.dp,
                    Modifier.align(Alignment.Center).widthIn(max = beside).clickable(onClickLabel = "Open the front page", role = Role.Button, onClick = onHome),
                )
                Box(Modifier.align(Alignment.CenterEnd)) { actions() }
            } else {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Nameplate(
                            "The Hinge Times", 22.dp,
                            Modifier.padding(end = 8.dp).clickable(onClickLabel = "Open the front page", role = Role.Button, onClick = onHome),
                        )
                    }
                    actions()
                }
            }
        }
        HorizontalDivider(color = Ink, thickness = 1.dp)
        if (onlySource != null || viewTitle != null) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    viewTitle ?: "Reading only $onlySource", fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 14.sp, color = InkSoft,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                HeaderAction(if (viewTitle != null && !starredView) "Back to its front page" else "Back to the paper", enabled = true, onClick = onShowAll)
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
                        viewTitle != null -> "That's the end of ${viewTitle.replaceFirstChar { it.lowercase() }}."
                        onlySource != null -> "That's all from $onlySource for now."
                        profileName != null -> "That's the end of today's $profileName."
                        else -> "That's the end of today's edition."
                    },
                    jumpTo = jumpTo, onJumped = onJumped,
                    starredIds = starredIds, onToggleStar = onToggleStar,
                    paper = paper, fullEdition = fullEdition, back = back, onAction = onAction, onCut = onCut, onSeen = onSeen,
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
    paper: SetPaper?,
    fullEdition: Boolean,
    back: BackContent?,
    onAction: (PageAction) -> Unit,
    onCut: (Article, String?) -> Unit,
    onSeen: (List<String>) -> Unit,
    openLink: (String) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val pageW = if (spread) w / 2f else w
        val pal = LocalPalette.current
        val ready = paper?.takeIf { it.articles === articles && it.fits(pageW, h) }
        // The full edition arrives set; other views, and a paper that is still being set for this size, are set here.
        val own = rememberSetPaper(
            articles, pageW, h, defaultTone, feedTones, reading,
            plan = remember(reading) { PaperPlan(dropCaps = reading.dropCaps, pullQuotes = reading.pullQuotes) },
            active = ready == null, waitMillis = if (fullEdition) 1500 else 0,
        )
        // Until the right pages are ready the last ones stay, unless a story is being looked for in the new ones.
        val set = ready ?: own?.takeIf { it.articles === articles && it.fits(pageW, h) } ?: if (jumpTo == null) paper ?: own else null
        if (set == null) {
            EmptyState("Setting the pages…", "", null, null)
        } else {
            val list = set.pages
            val metrics = set.metrics
            val areas = remember(set) { PageAreas() }
            var viewer by remember { mutableStateOf<Pair<List<Block.Image>, Int>?>(null) }
            // One extra page at the end says the edition is over, so a turn past the last story never looks stuck.
            val count = list.size + 1
            LaunchedEffect(count) { if (page >= count) onPageChange(0) }
            // Opened from the front page: go to the first page of that story.
            LaunchedEffect(list, jumpTo) {
                if (jumpTo != null) {
                    val idx = list.indexOfFirst { it is PageSpec && it.article.id == jumpTo }
                    if (idx >= 0) onPageChange(idx)
                    onJumped()
                }
            }
            LaunchedEffect(list, page, spread) {
                delay(3_000)
                val left = if (spread) page - page % 2 else page
                val seen = listOfNotNull(list.getOrNull(left), if (spread) list.getOrNull(left + 1) else null)
                    .filterIsInstance<PageSpec>().map { it.article.id }.distinct()
                if (seen.isNotEmpty()) onSeen(seen)
            }
            fun act(a: PageAction) {
                if (a is PageAction.Story) set.pageOf[a.id]?.let { onPageChange(it - 1) } else onAction(a)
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
                    val open = list.getOrNull(idx)
                    if (open != null && open !is PageSpec) areas.at(open.number, at)?.let { a -> if (a is PageAction.Event) openLink(a.url) else act(a) }
                    (open as? PageSpec)?.let { spec ->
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
                    val open = list.getOrNull(idx)
                    val dp = density.density
                    // The star and the scissors: finger-sized areas at the right-hand end of the strip at the top of the page.
                    val inStrip = at.y <= metrics.padTop + metrics.stripH + 10 * dp
                    val fromRight = metrics.pageW - metrics.padX - at.x
                    if (open is PageSpec && inStrip && fromRight <= 26 * dp) {
                        onToggleStar(open.article)
                        true
                    } else if (open is PageSpec && inStrip && fromRight <= 72 * dp) {
                        val text = open.pieces.firstNotNullOfOrNull { p ->
                            when (p) {
                                is DropCapPiece -> p.beside.layoutInput.text.text
                                is TextPiece -> p.layout.layoutInput.text.text.takeIf { it.length > 120 }
                                else -> null
                            }
                        }
                        onCut(open.article, text?.take(80))
                        true
                    } else if (open != null && open !is PageSpec) {
                        // A tap on a link in the history column still turns the page; a long press opens it.
                        val a = areas.at(open.number, at)?.takeIf { it !is PageAction.Event }
                        a?.let(::act)
                        a != null
                    } else {
                        false
                    }
                },
            ) { idx ->
                NewsPage(
                    list.getOrNull(idx), metrics, list.size, endNote = if (idx == list.size) endNote else null,
                    starred = (list.getOrNull(idx) as? PageSpec)?.article?.id in starredIds,
                    areas = areas, back = back,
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
