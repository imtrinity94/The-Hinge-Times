package com.imtrinity94.hingetimes.ui.front

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.Profile
import com.imtrinity94.hingetimes.ui.theme.BodyFont
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.ui.theme.Masthead
import com.imtrinity94.hingetimes.ui.theme.Rule
import com.imtrinity94.hingetimes.ui.theme.Tinos
import com.imtrinity94.hingetimes.ui.theme.familyFor
import com.imtrinity94.hingetimes.ui.theme.opticalScale
import com.imtrinity94.hingetimes.ui.theme.toneMatrix
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * The front page: masthead, date line, a lead story, stories beside it, ruled rows of columns and In brief.
 * It scrolls like a broadsheet; tapping a story opens the paged reader at that story.
 * Wide screens (unfolded) get columns; narrow screens (folded) get one column.
 */
@Composable
fun FrontPage(
    edition: FrontEdition,
    sourceNames: List<String>,
    totalStories: Int,
    updatedAt: Long,
    refreshing: Boolean,
    font: BodyFont,
    textScale: Float,
    onOpen: (Article) -> Unit,
    onRefresh: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenSettings: () -> Unit,
    onReadAll: () -> Unit,
    starredCount: Int = 0,
    onOpenStarred: () -> Unit = {},
    profiles: List<Profile> = emptyList(),
    /** The profile being read; null = all sources. */
    profile: String? = null,
    onProfile: (String?) -> Unit = {},
    /** Weather, sun and moon; null when switched off. */
    almanac: AlmanacNote? = null,
    onChooseCity: () -> Unit = {},
    /** Links to the parts of the back page. */
    back: List<InsideLine> = emptyList(),
    inside: List<InsideLine> = emptyList(),
    /** The page each story starts on, by story id; empty when page numbers are switched off. */
    pageOf: Map<String, Int> = emptyMap(),
    onOpenPage: (Int) -> Unit = {},
    /** Set on Sundays. */
    onOpenSunday: (() -> Unit)? = null,
) {
    CompositionLocalProvider(LocalPageOf provides pageOf) {
    val family = familyFor(font)
    val k = textScale * opticalScale(font)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val veryWide = maxWidth >= 900.dp
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = if (wide) 28.dp else 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Masthead(wide, sourceNames, totalStories, updatedAt, refreshing, onRefresh, onOpenSources, onOpenSettings, starredCount, onOpenStarred, almanac, onChooseCity)
            if (onOpenSunday != null) SundayBanner(onOpenSunday)
            if (edition.count > 0 && back.isNotEmpty()) BackLinks(back, wide, onOpenPage)
            if (profiles.isNotEmpty()) ProfileTabs(profiles, profile, onProfile)
            if (edition.count == 0) {
                Text(
                    "No stories in this profile yet. Choose its sources under Sources.",
                    fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = InkSoft,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                )
            }
            val lead = edition.lead
            if (wide) {
                if (lead != null) BalancedTop(lead, edition, inside, onOpenPage, family, k, onOpen) { used ->
                    WideRest(edition, used, veryWide, family, k, onOpen)
                }
            } else {
                if (lead != null) {
                    NarrowStory(lead, family, k, true, onOpen)
                    if (inside.isNotEmpty()) InsideToday(inside, family, k, onOpenPage)
                }
                (edition.side + edition.row1 + edition.row2).forEach { s ->
                    HorizontalDivider(color = Rule)
                    NarrowStory(s, family, k, false, onOpen)
                }
                if (edition.brief.isNotEmpty()) {
                    HorizontalDivider(color = Ink)
                    Brief(edition.brief, family, k, onOpen)
                }
            }
            if (edition.count > 0) Box(
                Modifier.fillMaxWidth().background(Ink).clickable(role = Role.Button, onClick = onReadAll).padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "READ TODAY'S PAPER FROM PAGE ONE ›", fontFamily = Tinos, fontSize = 13.sp, letterSpacing = 1.4.sp,
                    color = LocalPalette.current.paper, textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    }
}

private val LocalPageOf = compositionLocalOf<Map<String, Int>> { emptyMap() }

/** "Page 6 ›" under a story, when page numbers are on. */
@Composable
private fun PageRef(a: Article, words: String = "Page") {
    LocalPageOf.current[a.id]?.let {
        Text("$words $it \u203a", fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = InkSoft)
    }
}

@Composable
private fun Masthead(
    wide: Boolean,
    sourceNames: List<String>,
    totalStories: Int,
    updatedAt: Long,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenSettings: () -> Unit,
    starredCount: Int,
    onOpenStarred: () -> Unit,
    almanac: AlmanacNote?,
    onChooseCity: () -> Unit,
) {
    val cal = Calendar.getInstance()
    val volume = toRoman(cal.get(Calendar.YEAR) - 2025)
    val number = cal.get(Calendar.DAY_OF_YEAR)
    val date = SimpleDateFormat(if (wide) "EEEE, d MMMM yyyy" else "EEE, d MMM yyyy", Locale.ENGLISH).format(Date())
    val edition = if (updatedAt > 0) "Edition of " + SimpleDateFormat("HH:mm", Locale.ENGLISH).format(Date(updatedAt)) else ""
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Small("Vol. $volume · No. $number", Modifier)
            // Kept small on purpose: the starred stories are one tap away but don't compete with the news.
            Small(
                if (starredCount > 0) "  \u00b7  \u2605 Starred $starredCount" else "  \u00b7  \u2605 Starred",
                Modifier.weight(1f).clickable(onClickLabel = "Open starred stories", role = Role.Button, onClick = onOpenStarred)
                    .padding(vertical = 12.dp),
            )
            HeaderLink(if (refreshing) "Updating…" else "Update", enabled = !refreshing, onClick = onRefresh)
            HeaderLink("Sources", enabled = true, onClick = onOpenSources)
            HeaderLink("Aa", enabled = true, onClick = onOpenSettings)
        }
        HorizontalDivider(color = Ink, thickness = 1.dp)
        val name = @Composable { size: Float, modifier: Modifier ->
            Text(
                "The Hinge Times", fontFamily = Masthead, fontSize = size.sp, color = Ink, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
                modifier = modifier.clickable(onClickLabel = "Open sources", role = Role.Button, onClick = onOpenSources),
            )
        }
        if (wide && almanac != null) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // The name gives up some size rather than touch the notes on either side of it.
                val size = ((maxWidth.value - 2 * EAR_W) / (6.9f * LocalDensity.current.fontScale)).coerceIn(36f, 64f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WeatherEar(almanac, onChooseCity, Modifier.width(EAR_W.dp))
                    name(size, Modifier.weight(1f))
                    SunEar(almanac, Modifier.width(EAR_W.dp))
                }
            }
        } else {
            name(if (wide) 64f else 36f, Modifier.fillMaxWidth())
        }
        HorizontalDivider(color = Ink, thickness = 1.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Date and edition keep their full width; the source list in the middle gives way first.
            Small(date, Modifier)
            if (wide) {
                Small(sourceNames.joinToString(" · "), Modifier.weight(1f).padding(horizontal = 16.dp), center = true)
            } else {
                Spacer(Modifier.weight(1f).padding(horizontal = 8.dp))
            }
            Small(listOf(edition, "$totalStories stories").filter { it.isNotBlank() }.joinToString(" · "), Modifier, end = true)
        }
        if (!wide && almanac != null) {
            HorizontalDivider(color = Rule)
            AlmanacRow(almanac, onChooseCity)
        }
        HorizontalDivider(color = Ink, thickness = 3.dp)
    }
}

/** Width in dp of the notes on either side of the name. */
private const val EAR_W = 138f

/** "Back page: Sudoku, Crossword …" under the masthead. Each one opens the page it is printed on. */
@Composable
private fun BackLinks(links: List<InsideLine>, wide: Boolean, onOpenPage: (Int) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            Text("BACK PAGE", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp, color = Ink, maxLines = 1, softWrap = false)
            Spacer(Modifier.width(if (wide) 6.dp else 3.dp))
            links.forEach { link ->
                Box(
                    Modifier.heightIn(min = 48.dp).clickable(enabled = link.page > 0, onClickLabel = "Open ${link.title}", role = Role.Button) { onOpenPage(link.page) }
                        .padding(horizontal = if (wide) 8.dp else 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        link.title, fontFamily = Tinos, fontSize = if (wide) 15.sp else 14.sp, textDecoration = TextDecoration.Underline, maxLines = 1, softWrap = false,
                        color = if (link.page > 0) Ink else InkSoft,
                    )
                }
            }
        }
        HorizontalDivider(color = Rule)
    }
}

/** The quick switch between profiles: All, then each one. Scrolls sideways when there are many. */
@Composable
private fun ProfileTabs(profiles: List<Profile>, selected: String?, onSelect: (String?) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup()) {
            (listOf<Pair<String?, String>>(null to "All") + profiles.map { it.id to it.name }).forEach { (id, name) ->
                val on = id == selected
                Box(
                    Modifier.heightIn(min = 48.dp).selectable(selected = on, onClick = { onSelect(id) }, role = Role.Tab).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        name, fontFamily = Tinos, fontSize = 16.sp, maxLines = 1, softWrap = false,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                        textDecoration = if (on) TextDecoration.Underline else null,
                        color = if (on) Ink else InkSoft,
                    )
                }
            }
        }
        HorizontalDivider(color = Rule)
    }
}

/** The lead story of a wide front page: its headline, picture and summary together. */
@Composable
private fun WideLead(lead: FrontStory, family: FontFamily, k: Float, onOpen: (Article) -> Unit) {
    val hasPicture = lead.picture != null
    Column(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(lead.article) },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Kicker(lead.article.source)
        val size = leadSize(lead.article.title, if (hasPicture) 0.78f else 0.9f) * k
        Text(
            lead.article.title, fontFamily = family, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.1f).sp,
            color = Ink, maxLines = 4, overflow = TextOverflow.Ellipsis,
        )
        lead.picture?.let { Picture(it.url, it.w, it.h, lead, maxH = 360.dp) }
        if (lead.summary.isNotBlank()) {
            if (hasPicture) Body(lead.summary, family, k, 16f)
            else Text(
                "\u201c${lead.summary}\u201d", fontFamily = family, fontStyle = FontStyle.Italic, fontSize = (20f * k).sp,
                lineHeight = (28f * k).sp, color = InkSoft, modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        if (lead.article.id in LocalPageOf.current) PageRef(lead.article, "Continued on page")
        else Text("Continued in the paper \u203a", fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = InkSoft)
    }
}

/** A story set in one of the two top columns, with or without its picture. */
private data class Slot(val story: FrontStory, val picture: Boolean, val left: Boolean)

/** Remembers which story went where, so a picture that arrives late never moves a story to the other column. */
private class TopPlan { var slots: List<Slot>? = null }

/**
 * The top of a wide front page: two columns that end at about the same height. The lead opens the left one and
 * "Inside today" the right one; after that each story goes to the shorter column, and stories from the rows below
 * fill what gap is left. [rest] is set underneath, and is told which stories were used here.
 */
@Composable
private fun BalancedTop(
    lead: FrontStory, edition: FrontEdition, inside: List<InsideLine>, onOpenPage: (Int) -> Unit,
    family: FontFamily, k: Float, onOpen: (Article) -> Unit, rest: @Composable (used: Set<String>) -> Unit,
) {
    val density = LocalDensity.current
    val numbered = LocalPageOf.current.isNotEmpty()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val plan = remember(edition, inside.size, family, k, density, maxWidth, numbered) { TopPlan() }
        SubcomposeLayout(Modifier.fillMaxWidth()) { c ->
            val gutter = 29.dp.roundToPx()
            val space = 12.dp.roundToPx()
            val w = c.maxWidth
            val leftW = (w - gutter) * 7 / 12
            val rightW = w - gutter - leftW
            val x = intArrayOf(0, leftW + gutter)
            val y = intArrayOf(0, 0)
            val placed = mutableListOf<Triple<Placeable, Int, Int>>()

            fun set(p: Placeable, col: Int) {
                placed += Triple(p, x[col], y[col])
                y[col] += p.height + space
            }
            fun wide(col: Int) = Constraints(minWidth = if (col == 0) leftW else rightW, maxWidth = if (col == 0) leftW else rightW)
            // A story may be tried more than once while the gap is filled, but can only be set once per pass.
            val tried = HashMap<Slot, Placeable>()
            fun story(s: Slot, ruled: Boolean): Placeable = tried.getOrPut(s) { subcompose(Triple(s.story.article.id, s.picture, s.left)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (ruled) HorizontalDivider(color = Rule)
                    StoryBlock(s.story, family, k, if (s.left) 21f else 18f, pictureH = if (s.picture) 150.dp else null, onOpen = onOpen, maxLines = 4)
                }
            }.first().measure(wide(if (s.left) 0 else 1)) }

            set(subcompose("lead") { WideLead(lead, family, k, onOpen) }.first().measure(wide(0)), 0)
            if (inside.isNotEmpty()) set(subcompose("inside") { InsideToday(inside, family, k, onOpenPage) }.first().measure(wide(1)), 1)

            val known = plan.slots
            val slots = mutableListOf<Slot>()
            fun put(s: Slot, p: Placeable) { slots += s; set(p, if (s.left) 0 else 1) }
            if (known != null) known.forEach { s -> put(s, story(s, y[if (s.left) 0 else 1] > 0)) }
            else {
                edition.side.forEachIndexed { i, st ->
                    val left = y[0] < y[1]
                    val s = Slot(st, picture = i == 0 && st.picture != null, left = left)
                    put(s, story(s, y[if (left) 0 else 1] > 0))
                }
                // Whatever best fills the gap that is left, as long as it makes the columns more even.
                val pool = edition.row1.toMutableList()
                while (pool.isNotEmpty()) {
                    val left = y[0] < y[1]
                    val gap = abs(y[0] - y[1])
                    if (gap < 56.dp.roundToPx()) break
                    val best = pool.flatMap { st ->
                        val sized = st.picture?.let { it.w > 0 && it.h > 0 } == true
                        listOf(false, true).filter { !it || sized }.map { Slot(st, it, left) }
                    }.map { it to story(it, true) }.minByOrNull { (_, p) -> abs(gap - p.height - space) } ?: break
                    if (abs(gap - best.second.height - space) >= gap) break
                    put(best.first, best.second)
                    pool.remove(best.first.story)
                }
                plan.slots = slots.toList()
            }

            val topH = maxOf(y[0], y[1]) - space
            val rule = subcompose("rule") { VerticalDivider(color = Rule) }.first().measure(Constraints.fixedHeight(topH.coerceAtLeast(0)))
            val under = subcompose("rest") { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { rest(slots.map { it.story.article.id }.toSet()) } }
                .first().measure(Constraints(minWidth = w, maxWidth = w))
            val total = topH + if (under.height > 0) space + under.height else 0
            layout(w, total) {
                placed.forEach { (p, px, py) -> p.place(px, py) }
                rule.place(leftW + gutter / 2, 0)
                under.place(0, topH + space)
            }
        }
    }
}

/** The rows of columns and In brief, without the stories already [used] at the top. */
@Composable
private fun WideRest(edition: FrontEdition, used: Set<String>, veryWide: Boolean, family: FontFamily, k: Float, onOpen: (Article) -> Unit) {
    val cols = if (veryWide) 4 else 2
    val left = edition.row1.filter { it.article.id !in used }
    // Only full rows; a story that would stand beside an empty column goes to In brief.
    val rows = left.take(left.size / cols * cols)
    val brief = left.drop(rows.size) + edition.brief
    if (rows.isNotEmpty()) {
        HorizontalDivider(color = Ink, thickness = 3.dp)
        rows.chunked(cols).forEachIndexed { i, chunk ->
            if (i > 0) HorizontalDivider(color = Rule)
            // Two stories side by side both show a picture, or neither does, so they end close together.
            val pictures = veryWide || chunk.all { it.picture != null }
            ColumnsRow(chunk.map { s -> @Composable { StoryBlock(s, family, k, 18f, pictureH = if (pictures) 110.dp else null, onOpen = onOpen) } }, cols)
        }
    }
    val row2 = edition.row2
    if (row2.isNotEmpty()) {
        HorizontalDivider(color = Ink, thickness = 1.dp)
        val pictures = row2.all { it.picture != null }
        ColumnsRow(row2.map { s -> @Composable { StoryBlock(s, family, k, 20f, pictureH = if (pictures) 140.dp else null, onOpen = onOpen) } }, row2.size)
    }
    if (brief.isNotEmpty()) {
        HorizontalDivider(color = Ink, thickness = 1.dp)
        Kicker("In brief")
        brief.chunked(cols).forEachIndexed { i, chunk ->
            if (i > 0) HorizontalDivider(color = Rule)
            ColumnsRow(chunk.map { s -> @Composable { BriefLine(s, family, k, onOpen) } }, cols)
        }
    }
}

@Composable
private fun ColumnsRow(cells: List<@Composable () -> Unit>, cols: Int) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        for (i in 0 until cols) {
            if (i > 0) VerticalDivider(color = Rule, modifier = Modifier.padding(horizontal = 10.dp))
            Box(Modifier.weight(1f)) { cells.getOrNull(i)?.invoke() }
        }
    }
}

/** A story in a column: source, headline (sized to its length), picture, summary. */
@Composable
private fun StoryBlock(s: FrontStory, family: FontFamily, k: Float, base: Float, pictureH: Dp?, onOpen: (Article) -> Unit, maxLines: Int = 6) {
    Column(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(s.article) },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Kicker(s.article.source)
        val size = storySize(s.article.title, base) * k
        Text(
            s.article.title, fontFamily = family, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.15f).sp,
            color = Ink, maxLines = 4, overflow = TextOverflow.Ellipsis,
        )
        if (pictureH != null) s.picture?.let { Picture(it.url, it.w, it.h, s, maxH = pictureH) }
        if (s.summary.isNotBlank()) Body(s.summary, family, k, 14f, maxLines = maxLines)
        PageRef(s.article)
    }
}

/** One-column story for the folded screen: headline, then the picture whole, then the summary. */
@Composable
private fun NarrowStory(s: FrontStory, family: FontFamily, k: Float, lead: Boolean, onOpen: (Article) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(s.article) },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Kicker(s.article.source)
        val size = (if (lead) leadSize(s.article.title, 0.62f) else storySize(s.article.title, 18f)) * k
        Text(
            s.article.title, fontFamily = family, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.15f).sp,
            color = Ink, maxLines = if (lead) 4 else 3, overflow = TextOverflow.Ellipsis,
        )
        s.picture?.let { Picture(it.url, it.w, it.h, s, maxH = if (lead) 240.dp else 150.dp) }
        if (s.summary.isNotBlank()) Body(s.summary, family, k, if (lead) 15f else 14f, maxLines = if (lead) 6 else 3)
        PageRef(s.article, if (lead) "Continued on page" else "Page")
    }
}

@Composable
private fun Brief(stories: List<FrontStory>, family: FontFamily, k: Float, onOpen: (Article) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("In brief")
        stories.forEachIndexed { i, s ->
            if (i > 0) HorizontalDivider(color = Rule)
            BriefLine(s, family, k, onOpen)
        }
    }
}

@Composable
private fun BriefLine(s: FrontStory, family: FontFamily, k: Float, onOpen: (Article) -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(s.article) }) {
        Text(
            s.article.title, fontFamily = family, fontSize = (14f * k).sp, lineHeight = (19f * k).sp, color = Ink,
            maxLines = 3, overflow = TextOverflow.Ellipsis,
        )
        Text(s.article.source, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 11.sp, color = InkSoft)
    }
}

/**
 * The whole picture, never cropped: its own shape at the column width, no taller than [maxH].
 * Unknown sizes get a 16:10 box with the picture fitted inside it.
 */
@Composable
internal fun Picture(url: String, w: Int, h: Int, s: FrontStory, maxH: Dp) {
    val pal = LocalPalette.current
    // Width / height of the picture; unknown sizes get a 16:10 box. Plain modifiers (no BoxWithConstraints),
    // so the ruled rows can measure it.
    val aspect = if (w > 0 && h > 0) w.toFloat() / h else 1.6f
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        colorFilter = toneMatrix(s.tone, pal.theme)?.let { ColorFilter.colorMatrix(it) },
        modifier = Modifier.fillMaxWidth().then(with(LocalDensity.current) { FitBox(aspect, maxH.toPx()) }).clipToBounds(),
    )
}

@Composable
internal fun Body(text: String, family: FontFamily, k: Float, size: Float, maxLines: Int = Int.MAX_VALUE) {
    Text(
        text, fontFamily = family, fontSize = (size * k).sp, lineHeight = (size * 1.45f * k).sp, color = Ink,
        textAlign = TextAlign.Justify, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun Kicker(text: String) {
    Text(
        text.uppercase(), fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.4.sp,
        color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun Small(text: String, modifier: Modifier, center: Boolean = false, end: Boolean = false) {
    Text(
        text.uppercase(), fontFamily = Tinos, fontSize = 11.sp, letterSpacing = 1.2.sp, color = InkSoft,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        textAlign = when { center -> TextAlign.Center; end -> TextAlign.End; else -> TextAlign.Start },
        modifier = modifier,
    )
}

@Composable
private fun HeaderLink(label: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.heightIn(min = 44.dp)) {
        Text(label, fontFamily = Tinos, fontSize = 14.sp, color = if (enabled) Ink else InkSoft, maxLines = 1, softWrap = false)
    }
}

/** Lead headline size steps down with length, so it stays within three lines. */
internal fun leadSize(title: String, factor: Float): Float = factor * when {
    title.length <= 50 -> 46f
    title.length <= 80 -> 40f
    title.length <= 110 -> 34f
    else -> 30f
}

private fun storySize(title: String, base: Float): Float = when {
    title.length <= 60 -> base
    title.length <= 100 -> base * 0.92f
    else -> base * 0.85f
}

internal fun toRoman(n: Int): String {
    if (n <= 0) return "I"
    val values = listOf(10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
    var x = n
    val sb = StringBuilder()
    for ((v, s) in values) while (x >= v) { sb.append(s); x -= v }
    return sb.toString()
}

/**
 * Sizes a picture to the column width at its own proportions, capped at a maximum height, and reports that
 * height when a ruled row measures its cells first. Without this the row thinks the picture has no height
 * and the picture spills over the headline and summary around it.
 */
private class FitBox(private val aspect: Float, private val maxHPx: Float) : LayoutModifier {
    private fun heightFor(width: Int): Int = min(width / aspect, maxHPx).roundToInt().coerceAtLeast(1)

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val w = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
        val h = heightFor(w).coerceIn(constraints.minHeight, constraints.maxHeight)
        val placeable = measurable.measure(Constraints.fixed(w, h))
        return layout(w, h) { placeable.place(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int = heightFor(width)
    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int = heightFor(width)
    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int = 0
    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int = 0
}
