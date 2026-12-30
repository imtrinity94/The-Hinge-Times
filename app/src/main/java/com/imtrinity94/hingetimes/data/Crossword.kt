package com.imtrinity94.hingetimes.data

import java.time.LocalDate

/** One answer: its number in the grid, the squares it fills and its clue. */
class CrosswordEntry(val number: Int, val across: Boolean, val cells: List<Int>, val answer: String, val clue: String)

/** A 5 by 5 grid of six words. [letters] has 25 characters, row by row, with '#' for a black square. */
class CrosswordPuzzle(val date: LocalDate, val letters: String, val entries: List<CrosswordEntry>) {
    val key: String get() = "crossword $date"
    /** The small number printed in a square, or 0. */
    fun numberAt(cell: Int): Int = when (cell) { 0 -> 1; 2 -> 2; 4 -> 3; 10 -> 4; 20 -> 5; else -> 0 }
}

object Crossword {
    fun forDay(date: LocalDate): CrosswordPuzzle {
        val day = date.toEpochDay()
        val six = CrosswordBank.puzzles[Math.floorMod(day, CrosswordBank.puzzles.size.toLong()).toInt()]
        // Each word has two clues, used on alternate days, so a word that comes back reads differently.
        val words = six.map { CrosswordBank.words[it] to Math.floorMod(day + it, 2L).toInt() }
        val grid = CharArray(25) { '#' }
        val entries = words.mapIndexed { i, (w, clue) ->
            val across = i < 3
            val line = i % 3 * 2
            val cells = (0 until 5).map { if (across) line * 5 + it else it * 5 + line }
            cells.forEachIndexed { k, cell -> grid[cell] = w[0][k] }
            CrosswordEntry(if (across) listOf(1, 4, 5)[i] else i - 2, across, cells, w[0], w[1 + clue])
        }
        return CrosswordPuzzle(date, String(grid), entries)
    }
}
