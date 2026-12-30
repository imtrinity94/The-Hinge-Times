package com.imtrinity94.hingetimes.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.data.CrosswordPuzzle
import com.imtrinity94.hingetimes.data.Horoscope
import com.imtrinity94.hingetimes.data.PastEvent
import com.imtrinity94.hingetimes.data.Sign
import com.imtrinity94.hingetimes.data.SudokuPuzzle
import com.imtrinity94.hingetimes.ui.SignDrawing
import com.imtrinity94.hingetimes.ui.theme.BodyFont
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.ui.theme.Masthead
import com.imtrinity94.hingetimes.ui.theme.Rule
import com.imtrinity94.hingetimes.ui.theme.Tinos
import com.imtrinity94.hingetimes.ui.theme.familyFor
import com.imtrinity94.hingetimes.ui.theme.opticalScale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What today's back page prints. */
data class BackContent(
    val today: LocalDate,
    val font: BodyFont,
    val textScale: Float,
    val pages: Int,
    /** The reader's own sign, and the one being shown (tapping another sign shows it for a while). */
    val sign: Sign?,
    val shown: Sign?,
    val events: List<PastEvent>,
    val sudoku: SudokuPuzzle?,
    val sudokuFilled: String?,
    val crossword: CrosswordPuzzle?,
    val crosswordFilled: String?,
)

/** Something on a special page that answers a tap. */
sealed interface PageAction {
    data class Story(val id: String) : PageAction
    data class ShowSign(val sign: Sign) : PageAction
    data class Event(val url: String) : PageAction
    data object Sudoku : PageAction
    data object SudokuAnswer : PageAction
    data object Crossword : PageAction
}

/**
 * Where the tappable things on the drawn pages are. Pages are pictures as far as touch goes (so they can turn),
 * so each one notes its places here and the reader looks them up.
 */
class PageAreas {
    private val pages = HashMap<Int, LayoutCoordinates>()
    private val places = LinkedHashMap<Pair<Int, PageAction>, LayoutCoordinates>()

    fun page(number: Int) = Modifier.onGloballyPositioned { pages[number] = it }
    fun place(number: Int, action: PageAction) = Modifier.onGloballyPositioned { places[number to action] = it }

    fun at(number: Int, at: Offset): PageAction? {
        val page = pages[number]?.takeIf { it.isAttached } ?: return null
        places.values.removeAll { !it.isAttached }
        return places.entries.filter { it.key.first == number }
            .firstOrNull { page.localBoundingBoxOf(it.value, clipBounds = false).contains(at) }?.key?.second
    }
}

private val longDate = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)

@Composable
internal fun SpecialPage(page: PaperPage, m: PageMetrics, areas: PageAreas, back: BackContent?) {
    val d = LocalDensity.current
    val ink = Ink
    fun dp(px: Float): Dp = with(d) { px.toDp() }
    Column(
        Modifier.fillMaxSize().then(areas.page(page.number))
            .padding(start = dp(m.padX), end = dp(m.padX), top = dp(m.padTop), bottom = dp(m.padBottom))
    ) {
        Row(
            Modifier.fillMaxWidth().height(dp(m.stripH))
                .drawBehind { drawRect(ink, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx())) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Strip(if (page is ContentsPage) page.section else "The Hinge Times", Modifier.weight(1f), bold = true)
            Strip(longDate.format(back?.today ?: LocalDate.now()), Modifier)
        }
        Spacer(Modifier.height(dp(m.stripGap)))
        Box(Modifier.fillMaxWidth().height(dp(m.contentH)).clipToBounds()) {
            when (page) {
                is SectionPage -> SectionTitle(page)
                is ContentsPage -> Contents(page, m, areas)
                is BackPage -> if (back != null) BackPageBody(page, back, dp(m.contentW), dp(m.contentH), areas)
                is PageSpec -> Unit
            }
        }
        Spacer(Modifier.height(dp(m.stripGap)))
        Row(
            Modifier.fillMaxWidth().height(dp(m.footerH)).drawBehind { drawRect(ink, Offset.Zero, Size(size.width, 1.dp.toPx())) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val stars = page is BackPage && BackPart.STARS in page.parts
            val history = page is BackPage && BackPart.ON_THIS_DAY in page.parts
            Text(
                when {
                    // The credit has to be readable in full, so on a shared page the stars give way.
                    history -> "History from Wikipedia, CC BY-SA 4.0"
                    stars -> "The stars are written for fun."
                    else -> ""
                },
                fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 11.sp, color = InkSoft, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Text("— ${page.number} —", fontFamily = Tinos, fontSize = 11.sp, color = InkSoft)
        }
    }
}

@Composable
private fun Strip(text: String, modifier: Modifier, bold: Boolean = false) = Text(
    text.uppercase(), fontFamily = Tinos, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    fontSize = 11.sp, letterSpacing = 1.4.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier,
)

@Composable
internal fun Label(text: String, modifier: Modifier = Modifier) = Strip(text, modifier, bold = true)

@Composable
internal fun Note(text: String, modifier: Modifier = Modifier, size: Float = 14f) =
    Text(text, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = size.sp, color = InkSoft, maxLines = 1, softWrap = false, modifier = modifier)

// ---------- sections ----------

private val small = listOf("", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Eleven", "Twelve")

internal fun inWords(n: Int): String = small.getOrNull(n) ?: n.toString()

@Composable
private fun SectionTitle(p: SectionPage) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalDivider(color = Ink, thickness = 3.dp)
        HorizontalDivider(color = Ink, thickness = 1.dp, modifier = Modifier.padding(top = 3.dp))
        Spacer(Modifier.height(28.dp))
        Label("Section ${inWords(p.ordinal)}")
        val size = when { p.name.length <= 8 -> 62f; p.name.length <= 14 -> 44f; else -> 32f }
        Text(
            p.name, fontFamily = Masthead, fontSize = size.sp, lineHeight = (size * 1.2f).sp, color = Ink, textAlign = TextAlign.Center,
            maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 10.dp),
        )
        Text(
            inWords(p.stories) + (if (p.stories == 1) " story from " else " stories from ") +
                (if (p.sources == 1) "one source" else inWords(p.sources).lowercase() + " sources"),
            fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = InkSoft, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        HorizontalDivider(color = Ink, thickness = 1.dp)
        HorizontalDivider(color = Ink, thickness = 3.dp, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun Contents(p: ContentsPage, m: PageMetrics, areas: PageAreas) {
    val k = p.rowH / m.dp / 78f
    Column(Modifier.fillMaxSize()) {
        Label("In this section", Modifier.height(24.dp))
        p.lines.forEachIndexed { i, line ->
            if (i > 0) HorizontalDivider(color = Rule)
            Row(
                Modifier.fillMaxWidth().height(with(LocalDensity.current) { p.rowH.toDp() } - 1.dp).then(areas.place(p.number, PageAction.Story(line.articleId))),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        line.title, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = (17f * k).sp, lineHeight = (21f * k).sp,
                        color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    Note(line.source, size = 13f * k)
                }
                Text("${line.page}", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = (17f * k).sp, color = Ink, modifier = Modifier.padding(start = 14.dp))
            }
        }
    }
}

// ---------- the back page ----------

@Composable
private fun BackPageBody(p: BackPage, c: BackContent, width: Dp, height: Dp, areas: PageAreas) {
    val family = familyFor(c.font)
    val k = c.textScale * opticalScale(c.font)
    Column(Modifier.fillMaxSize()) {
        if (p.first) {
            Text(
                "The Back Page", fontFamily = Masthead, fontSize = 40.sp, lineHeight = 48.sp, color = Ink, maxLines = 1,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().height((BACK_TITLE_H - 20).dp),
            )
            HorizontalDivider(color = Ink, thickness = 3.dp)
            Spacer(Modifier.height(17.dp))
        }
        p.parts.forEachIndexed { i, part ->
            if (i > 0) HorizontalDivider(color = Ink, modifier = Modifier.padding(vertical = 10.dp))
            when (part) {
                BackPart.STARS -> Stars(p.number, c, family, k, areas)
                BackPart.ON_THIS_DAY -> OnThisDay(p.number, c, family, k, areas)
                BackPart.SUDOKU -> {
                    // The grid gives up some width when the crossword shares its page.
                    var room = height.value - 58f - if (p.first) BACK_TITLE_H else 0f
                    if (BackPart.CROSSWORD in p.parts) room -= crosswordHeight(width.value) + 20f
                    SudokuBlock(p.number, c, minOf(width.value, room, 420f).coerceAtLeast(180f).dp, areas)
                }
                BackPart.CROSSWORD -> CrosswordBlock(p.number, c, width, areas)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Stars(page: Int, c: BackContent, family: FontFamily, k: Float, areas: PageAreas) {
    val sign = c.shown ?: c.sign
    Column {
        if (sign == null) {
            Label("Your stars")
            Text(
                "When is your birthday? Tap your sign, and your stars will be printed here every day.",
                fontFamily = family, fontSize = (16.5f * k).sp, lineHeight = (24f * k).sp, color = Ink, modifier = Modifier.padding(vertical = 8.dp),
            )
            Sign.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth()) {
                    pair.forEach { s ->
                        Row(Modifier.weight(1f).height(44.dp).then(areas.place(page, PageAction.ShowSign(s))), verticalAlignment = Alignment.CenterVertically) {
                            SignDrawing(s, Ink, Modifier.size(22.dp))
                            Text(s.label, fontFamily = Tinos, fontSize = 16.sp, color = Ink, modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                }
            }
            return@Column
        }
        val reading = Horoscope.reading(sign, c.today, c.pages)
        Label(if (sign == c.sign) "Your stars" else "The stars")
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SignDrawing(sign, Ink, Modifier.size(38.dp))
            Column(Modifier.padding(start = 14.dp)) {
                Text(sign.label, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = Ink)
                Note(sign.dates)
            }
        }
        Text(
            reading.text, fontFamily = family, fontSize = (16.5f * k).sp, lineHeight = (24f * k).sp, color = Ink,
            style = TextStyle(textAlign = TextAlign.Justify, hyphens = androidx.compose.ui.text.style.Hyphens.Auto, lineBreak = androidx.compose.ui.text.style.LineBreak.Paragraph),
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Note("Lucky page: ${reading.luckyPage}", Modifier.weight(1f))
            Note("Good hour: ${reading.goodHour}")
        }
        HorizontalDivider(color = Rule, modifier = Modifier.padding(vertical = 10.dp))
        Label("The other signs")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Sign.entries.filter { it != sign }.forEach { s ->
                Box(Modifier.height(34.dp).then(areas.place(page, PageAction.ShowSign(s))), contentAlignment = Alignment.CenterStart) {
                    Text(s.label, fontFamily = Tinos, fontSize = 15.sp, color = InkSoft)
                }
            }
        }
    }
}

@Composable
private fun OnThisDay(page: Int, c: BackContent, family: FontFamily, k: Float, areas: PageAreas) {
    Column {
        Label("On this day, " + DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH).format(c.today))
        Spacer(Modifier.height(8.dp))
        if (c.events.isEmpty()) {
            Text(
                "This part needs the internet. It will be printed the next time the paper updates.",
                fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = InkSoft,
            )
        } else WholeItems(8.dp) {
            c.events.forEach { e ->
                Row(Modifier.fillMaxWidth().then(if (e.url != null) areas.place(page, PageAction.Event(e.url)) else Modifier)) {
                    Text(
                        if (e.year < 0) "${-e.year} BC" else "${e.year}", fontFamily = Tinos, fontWeight = FontWeight.Bold,
                        fontSize = (15.5f * k).sp, lineHeight = (21f * k).sp, color = Ink, modifier = Modifier.width((50 * k).dp),
                    )
                    Text(
                        e.text, fontFamily = family, fontSize = (15f * k).sp, lineHeight = (21f * k).sp, color = Ink,
                        maxLines = 4, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** A column that prints only the items that fit whole. */
@Composable
private fun WholeItems(gap: Dp, content: @Composable () -> Unit) {
    Layout(content) { measurables, constraints ->
        val placed = mutableListOf<Pair<androidx.compose.ui.layout.Placeable, Int>>()
        var y = 0
        for (item in measurables) {
            val p = item.measure(constraints.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
            if (y + p.height > constraints.maxHeight) break
            placed += p to y
            y += p.height + gap.roundToPx()
        }
        layout(constraints.maxWidth, (y - gap.roundToPx()).coerceIn(0, constraints.maxHeight)) { placed.forEach { (p, top) -> p.place(0, top) } }
    }
}

@Composable
private fun ColumnScope.SudokuBlock(page: Int, c: BackContent, side: Dp, areas: PageAreas) {
    Row(Modifier.fillMaxWidth().height(28.dp)) {
        Text("Sudoku No. ${c.today.dayOfYear}", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink, modifier = Modifier.weight(1f))
        c.sudoku?.let { Note(it.level.label) }
    }
    Box(Modifier.align(Alignment.CenterHorizontally).size(side).then(areas.place(page, PageAction.Sudoku))) {
        val puzzle = c.sudoku
        if (puzzle == null) Note("Printing the puzzle…", Modifier.align(Alignment.Center))
        else SudokuGrid(puzzle.givens, c.sudokuFilled ?: "", Modifier.fillMaxSize())
    }
    Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
        val solved = c.sudoku != null && isSolved(c.sudoku, c.sudokuFilled)
        Note(if (solved) "Solved. Well done." else "Tap the grid to play", Modifier.weight(1f))
        Box(Modifier.height(30.dp).then(areas.place(page, PageAction.SudokuAnswer)), contentAlignment = Alignment.Center) { Note("Yesterday’s answer ›") }
    }
}

@Composable
private fun CrosswordBlock(page: Int, c: BackContent, width: Dp, areas: PageAreas) {
    val puzzle = c.crossword ?: return
    val solved = isSolved(puzzle, c.crosswordFilled)
    Row(Modifier.fillMaxWidth().height(28.dp)) {
        Text("The Mini Crossword", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink, modifier = Modifier.weight(1f))
        Note(if (solved) "Solved" else "Tap to play")
    }
    val beside = width >= 300.dp
    val grid: @Composable () -> Unit = { CrosswordGrid(puzzle, c.crosswordFilled ?: "", Modifier.size(if (beside) (width * 0.48f).coerceAtMost(190.dp) else 170.dp)) }
    if (beside) {
        Row(Modifier.fillMaxWidth().then(areas.place(page, PageAction.Crossword))) {
            grid()
            Clues(puzzle, Modifier.weight(1f).padding(start = 14.dp))
        }
    } else {
        Column(Modifier.fillMaxWidth().then(areas.place(page, PageAction.Crossword))) { grid(); Clues(puzzle, Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun Clues(p: CrosswordPuzzle, modifier: Modifier) {
    Column(modifier) {
        listOf(true, false).forEach { across ->
            Text(
                if (across) "ACROSS" else "DOWN", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 1.2.sp, color = Ink,
                modifier = Modifier.padding(top = if (across) 0.dp else 6.dp),
            )
            p.entries.filter { it.across == across }.forEach {
                Text(
                    androidx.compose.ui.text.buildAnnotatedString {
                        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold)); append("${it.number} "); pop(); append(it.clue)
                    },
                    fontFamily = Tinos, fontSize = 13.sp, lineHeight = 15.5.sp, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------- grids, shared with the screens where they are played ----------

internal fun isSolved(p: SudokuPuzzle, filled: String?): Boolean =
    (0 until 81).all { p.givens[it] != 0 || filled?.getOrNull(it) == '0' + p.solution[it] }

internal fun isSolved(p: CrosswordPuzzle, filled: String?): Boolean =
    p.letters.indices.all { p.letters[it] == '#' || filled?.getOrNull(it) == p.letters[it] }

/** The printed numbers are bold; the reader's own are lighter. [wrong] squares are struck through. */
@Composable
internal fun SudokuGrid(givens: IntArray, filled: String, modifier: Modifier, selected: Int = -1, wrong: Set<Int> = emptySet()) {
    val pal = LocalPalette.current
    val tm = rememberTextMeasurer(cacheSize = 32)
    Canvas(modifier) {
        val cell = size.width / 9f
        val type = TextStyle(fontFamily = Tinos, fontSize = (cell * 0.62f).toSp(), color = pal.ink)
        if (selected >= 0) {
            val r = selected / 9
            val c = selected % 9
            drawRect(pal.codeBg, Offset(0f, r * cell), Size(size.width, cell))
            drawRect(pal.codeBg, Offset(c * cell, 0f), Size(cell, size.height))
            drawRect(pal.rule, Offset(c * cell, r * cell), Size(cell, cell))
        }
        for (i in 0 until 81) {
            val own = givens[i] == 0
            val n = if (own) filled.getOrNull(i)?.takeIf { it in '1'..'9' }?.toString() ?: continue else givens[i].toString()
            val t = tm.measure(n, if (own) type.copy(fontStyle = FontStyle.Italic, color = pal.inkSoft) else type.copy(fontWeight = FontWeight.Bold))
            val left = i % 9 * cell
            val top = i / 9 * cell
            drawText(t, topLeft = Offset(left + (cell - t.size.width) / 2f, top + (cell - t.size.height) / 2f))
            if (i in wrong) drawLine(pal.ink, Offset(left + cell * .2f, top + cell * .8f), Offset(left + cell * .8f, top + cell * .2f), 1.5.dp.toPx())
        }
        for (i in 1 until 9) {
            val heavy = i % 3 == 0
            val color: Color = if (heavy) pal.ink else pal.rule
            val w = if (heavy) 1.5.dp.toPx() else 1.dp.toPx()
            drawLine(color, Offset(i * cell, 0f), Offset(i * cell, size.height), w)
            drawLine(color, Offset(0f, i * cell), Offset(size.width, i * cell), w)
        }
        drawRect(pal.ink, style = Stroke(2.5.dp.toPx()))
    }
}

@Composable
internal fun CrosswordGrid(
    p: CrosswordPuzzle, filled: String, modifier: Modifier, selected: Int = -1, word: List<Int> = emptyList(), wrong: Set<Int> = emptySet(),
) {
    val pal = LocalPalette.current
    val tm = rememberTextMeasurer(cacheSize = 32)
    Canvas(modifier.background(pal.paper)) {
        val cell = size.width / 5f
        for (i in 0 until 25) {
            val at = Offset(i % 5 * cell, i / 5 * cell)
            val square = Size(cell, cell)
            if (p.letters[i] == '#') { drawRect(pal.ink, at, square); continue }
            if (i == selected) drawRect(pal.rule, at, square) else if (i in word) drawRect(pal.codeBg, at, square)
            p.numberAt(i).takeIf { it > 0 }?.let {
                drawText(tm.measure("$it", TextStyle(fontFamily = Tinos, fontSize = (cell * 0.26f).toSp(), color = pal.ink)), topLeft = at + Offset(cell * .08f, cell * .03f))
            }
            filled.getOrNull(i)?.takeIf { it in 'A'..'Z' }?.let {
                val t = tm.measure("$it", TextStyle(fontFamily = Tinos, fontSize = (cell * 0.58f).toSp(), color = pal.ink))
                drawText(t, topLeft = at + Offset((cell - t.size.width) / 2f, (cell - t.size.height) / 2f + cell * .05f))
            }
            if (i in wrong) drawLine(pal.ink, at + Offset(cell * .2f, cell * .8f), at + Offset(cell * .8f, cell * .2f), 1.5.dp.toPx())
        }
        for (i in 1 until 5) {
            drawLine(pal.ink, Offset(i * cell, 0f), Offset(i * cell, size.height), 1.dp.toPx())
            drawLine(pal.ink, Offset(0f, i * cell), Offset(size.width, i * cell), 1.dp.toPx())
        }
        drawRect(pal.ink, style = Stroke(2.5.dp.toPx()))
    }
}
