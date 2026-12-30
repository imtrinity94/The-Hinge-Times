package com.imtrinity94.hingetimes.ui.puzzle

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.data.CrosswordPuzzle
import com.imtrinity94.hingetimes.data.Sudoku
import com.imtrinity94.hingetimes.data.SudokuPuzzle
import com.imtrinity94.hingetimes.ui.reader.CrosswordGrid
import com.imtrinity94.hingetimes.ui.reader.SudokuGrid
import com.imtrinity94.hingetimes.ui.reader.isSolved
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.Tinos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The bar and layout both puzzles share: the grid, with its keys below it, or beside it on a wide screen. */
@Composable
private fun PuzzleFrame(
    title: String, note: String, onBack: () -> Unit, keysH: Dp,
    grid: @Composable (Dp) -> Unit, keys: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Link("‹ Back to the paper", onBack)
        }
        HorizontalDivider(color = Ink, thickness = 1.dp)
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
            val wide = maxWidth >= 600.dp
            val heading = @Composable {
                Text(title, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Ink)
                Text(note, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = InkSoft)
            }
            if (wide) {
                val side = minOf(maxWidth / 2 - 16.dp, maxHeight, 520.dp)
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    grid(side)
                    Spacer(Modifier.width(28.dp))
                    Column(Modifier.widthIn(max = 400.dp).weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        heading()
                        Spacer(Modifier.height(8.dp))
                        keys()
                    }
                }
            } else {
                val side = minOf(maxWidth, maxHeight - keysH - 70.dp).coerceAtLeast(200.dp)
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(Modifier.fillMaxWidth()) { heading() }
                    grid(side)
                    keys()
                }
            }
        }
    }
}

@Composable
private fun Link(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 10.dp), modifier = Modifier.heightIn(min = 48.dp)) {
        Text(label, fontFamily = Tinos, fontSize = 15.sp, color = Ink, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun RowScope.Key(label: String, description: String = label, weight: Float = 1f, height: Dp = 52.dp, onClick: () -> Unit) {
    Box(
        Modifier.weight(weight).height(height).border(1.dp, InkSoft).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Text(label, fontFamily = Tinos, fontSize = if (label.length > 1) 15.sp else 21.sp, color = Ink, textAlign = TextAlign.Center, maxLines = 1) }
}

@Composable
fun SudokuScreen(puzzle: SudokuPuzzle, filled: String?, startWithAnswer: Boolean, onFill: (String) -> Unit, onBack: () -> Unit) {
    var selected by remember { mutableIntStateOf(-1) }
    var checking by remember { mutableStateOf(false) }
    var yesterday by remember { mutableStateOf(startWithAnswer) }
    val mine = (filled ?: "").padEnd(81, '0')
    val solved = isSolved(puzzle, mine)
    val answer by produceState<SudokuPuzzle?>(null, puzzle, yesterday) {
        if (yesterday) value = withContext(Dispatchers.Default) { Sudoku.forDay(puzzle.date.minusDays(1), puzzle.level) }
    }
    val shown = answer.takeIf { yesterday }
    val wrong = if (checking && !yesterday) (0 until 81).filter { puzzle.givens[it] == 0 && mine[it] != '0' && mine[it] != '0' + puzzle.solution[it] }.toSet() else emptySet()

    fun put(n: Int) {
        val i = selected
        if (i < 0 || puzzle.givens[i] != 0) return
        checking = false
        onFill(mine.replaceRange(i, i + 1, n.toString()))
    }

    PuzzleFrame(
        title = if (yesterday) "Yesterday’s answer" else "Sudoku No. ${puzzle.number}",
        note = when {
            yesterday -> "Sudoku, ${puzzle.level.label.lowercase()}"
            solved -> "Solved. Well done."
            wrong.isNotEmpty() -> if (wrong.size == 1) "One number is wrong." else "${wrong.size} numbers are wrong."
            checking -> "No mistakes so far."
            else -> "${puzzle.level.label}. Tap a square, then a number."
        },
        onBack = onBack,
        keysH = 176.dp,
        grid = { side ->
            Box(
                Modifier.size(side).semantics { contentDescription = "Sudoku grid" }.pointerInput(yesterday) {
                    if (!yesterday) detectTapGestures { at ->
                        val cell = size.width / 9f
                        selected = (at.y / cell).toInt().coerceIn(0, 8) * 9 + (at.x / cell).toInt().coerceIn(0, 8)
                    }
                }
            ) {
                when {
                    !yesterday -> SudokuGrid(puzzle.givens, mine, Modifier.fillMaxSize(), selected, wrong)
                    shown != null -> SudokuGrid(shown.givens, shown.solution.joinToString(""), Modifier.fillMaxSize())
                }
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!yesterday) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { (1..5).forEach { n -> Key("$n") { put(n) } } }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (6..9).forEach { n -> Key("$n") { put(n) } }
                    Key("Clear", "Clear the square") { put(0) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (!yesterday) Link("Check my numbers") { checking = true }
                Link(if (yesterday) "Today’s puzzle ›" else "Yesterday’s answer ›") { yesterday = !yesterday; selected = -1; checking = false }
            }
        }
    }
}

@Composable
fun CrosswordScreen(puzzle: CrosswordPuzzle, filled: String?, onFill: (String) -> Unit, onBack: () -> Unit) {
    var selected by remember { mutableIntStateOf(0) }
    var across by remember { mutableStateOf(true) }
    var checking by remember { mutableStateOf(false) }
    val mine = (filled ?: "").padEnd(25, ' ')
    val solved = isSolved(puzzle, mine)
    val entry = puzzle.entries.firstOrNull { it.across == across && selected in it.cells } ?: puzzle.entries.first { selected in it.cells }
    val wrong = if (checking) (0 until 25).filter { puzzle.letters[it] != '#' && mine[it] != ' ' && mine[it] != puzzle.letters[it] }.toSet() else emptySet()

    fun choose(cell: Int) {
        if (puzzle.letters[cell] == '#') return
        val ways = puzzle.entries.filter { cell in it.cells }.map { it.across }
        // A second tap on a square where two words cross turns the other way.
        across = when {
            ways.size == 1 -> ways[0]
            cell == selected -> !across
            else -> across
        }
        selected = cell
    }
    fun type(c: Char) {
        checking = false
        onFill(mine.replaceRange(selected, selected + 1, c.toString()))
        val at = entry.cells.indexOf(selected)
        if (at < 4) { across = entry.across; selected = entry.cells[at + 1] }
    }
    fun erase() {
        checking = false
        val at = entry.cells.indexOf(selected)
        val target = if (mine[selected] == ' ' && at > 0) entry.cells[at - 1] else selected
        onFill(mine.replaceRange(target, target + 1, " "))
        across = entry.across
        selected = target
    }
    val chooseNow by rememberUpdatedState({ cell: Int -> choose(cell) })

    PuzzleFrame(
        title = "The Mini Crossword",
        note = when {
            solved -> "Solved. Well done."
            wrong.isNotEmpty() -> if (wrong.size == 1) "One letter is wrong." else "${wrong.size} letters are wrong."
            checking -> "No mistakes so far."
            else -> "Tap a square again to change direction."
        },
        onBack = onBack,
        keysH = 270.dp,
        grid = { side ->
            CrosswordGrid(
                puzzle, mine,
                Modifier.size(side.coerceAtMost(380.dp)).semantics { contentDescription = "Crossword grid" }.pointerInput(Unit) {
                    detectTapGestures { at ->
                        val cell = size.width / 5f
                        chooseNow((at.y / cell).toInt().coerceIn(0, 4) * 5 + (at.x / cell).toInt().coerceIn(0, 4))
                    }
                },
                selected = selected, word = entry.cells, wrong = wrong,
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${entry.number} ${if (entry.across) "across" else "down"}", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Ink)
                Text(entry.clue, fontFamily = Tinos, fontSize = 17.sp, color = Ink, modifier = Modifier.padding(start = 10.dp))
            }
            listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM").forEachIndexed { row, letters ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (row == 1) Spacer(Modifier.weight(0.5f))
                    letters.forEach { c -> Key("$c", height = 48.dp) { type(c) } }
                    if (row == 1) Spacer(Modifier.weight(0.5f))
                    if (row == 2) Key("Clear", "Clear the square", weight = 2f, height = 48.dp) { erase() }
                }
            }
            Link("Check my letters") { checking = true }
        }
    }
}
