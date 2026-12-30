package com.imtrinity94.hingetimes.ui.outer

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.ui.front.Body
import com.imtrinity94.hingetimes.ui.front.FrontEdition
import com.imtrinity94.hingetimes.ui.front.FrontStory
import com.imtrinity94.hingetimes.ui.front.Kicker
import com.imtrinity94.hingetimes.ui.front.Picture
import com.imtrinity94.hingetimes.ui.front.Small
import com.imtrinity94.hingetimes.ui.front.leadSize
import com.imtrinity94.hingetimes.ui.front.toRoman
import com.imtrinity94.hingetimes.ui.theme.BodyFont
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.Masthead
import com.imtrinity94.hingetimes.ui.theme.Paper
import com.imtrinity94.hingetimes.ui.theme.Rule
import com.imtrinity94.hingetimes.ui.theme.Tinos
import com.imtrinity94.hingetimes.ui.theme.familyFor
import com.imtrinity94.hingetimes.ui.theme.opticalScale
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val REST_AFTER = 30_000L

/**
 * The front of the folded newspaper, for whoever sits opposite: today's front page, never the page being read.
 * After half a minute it rests as just the name and the date on black, which spares the battery and the screen.
 * A tap brings the front page back.
 */
@Composable
fun OuterPage(edition: FrontEdition?, stories: Int, font: BodyFont) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Once a minute: a new date after midnight, and a new place for the resting name.
    LaunchedEffect(Unit) {
        while (true) { delay(60_000L); now = System.currentTimeMillis() }
    }
    var resting by remember { mutableStateOf(false) }
    var taps by remember { mutableIntStateOf(0) }
    LaunchedEffect(taps) {
        resting = false
        delay(REST_AFTER)
        resting = true
    }
    Box(
        Modifier.fillMaxSize().background(Color.Black).clickable(
            interactionSource = remember { MutableInteractionSource() }, indication = null,
            onClickLabel = "Show the front page", onClick = { taps++ },
        ),
    ) {
        Crossfade(resting, animationSpec = tween(900), label = "rest") { asleep ->
            if (asleep) OuterRest(now) else OuterFront(edition, stories, font, now)
        }
    }
}

/** Everything is sized for a page 360 wide and scaled to the screen: a poster doesn't follow the phone's text size. */
@Composable
private fun Poster(color: Color, content: @Composable (height: Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(color)) {
        val scale = constraints.maxWidth / 360f
        val height = (constraints.maxHeight / scale).dp
        CompositionLocalProvider(LocalDensity provides Density(scale, 1f)) { content(height) }
    }
}

/** The front page in the app's own style: the masthead, the lead story with its picture, and In brief as far as there is room. */
@Composable
internal fun OuterFront(edition: FrontEdition?, stories: Int, font: BodyFont, now: Long) = Poster(Paper) { height ->
    val family = familyFor(font)
    val k = opticalScale(font)
    Column(
        Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 44.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                val cal = Calendar.getInstance().apply { timeInMillis = now }
                Small("Vol. ${toRoman(cal.get(Calendar.YEAR) - 2025)} · No. ${cal.get(Calendar.DAY_OF_YEAR)}", Modifier.weight(1f))
                if (stories > 0) Small(if (stories == 1) "1 story" else "$stories stories", Modifier, end = true)
            }
            HorizontalDivider(color = Ink, thickness = 1.dp)
            Name(46f, Ink)
            HorizontalDivider(color = Ink, thickness = 1.dp)
            Small(date(now), Modifier.fillMaxWidth(), center = true)
            HorizontalDivider(color = Ink, thickness = 3.dp)
        }
        val lead = edition?.lead ?: return@Column
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Kicker(lead.article.source)
            val size = leadSize(lead.article.title, 0.7f) * k
            Text(
                lead.article.title, fontFamily = family, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.13f).sp,
                color = Ink, maxLines = 4, overflow = TextOverflow.Ellipsis,
            )
            lead.picture?.let { Picture(it.url, it.w, it.h, lead, maxH = height * 0.36f) }
        }
        val others = (edition.side + edition.row1 + edition.row2 + edition.brief).take(12)
        AsFits(gap = 8.dp, modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (lead.summary.isNotBlank()) Body(lead.summary, family, k, 15f, maxLines = 5)
            others.forEachIndexed { i, s -> InBrief(s, first = i == 0, font = font) }
        }
    }
}

@Composable
private fun InBrief(s: FrontStory, first: Boolean, font: BodyFont) {
    val k = opticalScale(font)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = if (first) Ink else Rule)
        if (first) Kicker("In brief")
        Column {
            Text(
                s.article.title, fontFamily = familyFor(font), fontSize = (14f * k).sp, lineHeight = (19f * k).sp, color = Ink,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                s.article.source, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 11.sp, color = InkSoft,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The name and the date, dim on black. They move a little every minute so nothing burns into the screen. */
@Composable
internal fun OuterRest(now: Long) = Poster(Color.Black) {
    val minute = (now / 60_000L).toInt()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.offset(x = ((minute % 5 - 2) * 3).dp, y = ((minute / 5 % 5 - 2) * 12 + minute % 3 * 4 - 40).dp).fillMaxWidth().padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            HorizontalDivider(color = REST_RULE, thickness = 1.dp)
            Name(38f, REST_INK)
            HorizontalDivider(color = REST_RULE, thickness = 1.dp)
            Text(
                date(now).uppercase(), fontFamily = Tinos, fontSize = 11.sp, letterSpacing = 1.2.sp, color = REST_SOFT,
                textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private val REST_INK = Color(0xFFA6A196)
private val REST_SOFT = Color(0xFF8A857B)
private val REST_RULE = Color(0xFF5B5850)

@Composable
private fun Name(size: Float, color: Color) {
    Text(
        "The Hinge Times", fontFamily = Masthead, fontSize = size.sp, lineHeight = (size * 1.3f).sp, color = color,
        textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.fillMaxWidth(),
    )
}

/** Stacks its children from the top and leaves out everything from the first one that doesn't fit whole. */
@Composable
private fun AsFits(gap: Dp, modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { children, constraints ->
        val space = gap.toPx().roundToInt()
        val loose = constraints.copy(minWidth = 0, minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity)
        var y = 0
        val placed = children.map { it.measure(loose) }.map { p -> (p to y).also { y += p.height + space } }
            .takeWhile { (p, top) -> top + p.height <= constraints.maxHeight }
        layout(constraints.maxWidth, constraints.maxHeight) { placed.forEach { (p, top) -> p.place(0, top) } }
    }
}

private fun date(at: Long) = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(Date(at))
