package com.imtrinity94.hingetimes.data

import java.time.LocalDate
import java.util.Random

enum class SudokuLevel(val label: String, val givens: Int) {
    EASY("Easy", 41),
    MEDIUM("Medium", 33),
    HARD("Hard", 27),
}

/** [givens] and [solution] hold 81 numbers, row by row; 0 in [givens] is an empty square. */
class SudokuPuzzle(val date: LocalDate, val level: SudokuLevel, val givens: IntArray, val solution: IntArray) {
    val number: Int get() = date.dayOfYear
    val key: String get() = "sudoku $date $level"
}

/** Makes the day's sudoku on the phone. The same date and level always give the same puzzle, with one solution. */
object Sudoku {

    fun forDay(date: LocalDate, level: SudokuLevel): SudokuPuzzle {
        val rnd = Random(date.toEpochDay() * 31 + level.ordinal * 7919L)
        val solution = IntArray(81)
        fill(solution, rnd)
        val puzzle = solution.copyOf()
        var left = 81
        for (cell in (0 until 81).toMutableList().also { shuffle(it, rnd) }) {
            if (left <= level.givens) break
            val kept = puzzle[cell]
            puzzle[cell] = 0
            if (solutions(puzzle.copyOf(), 2) == 1) left-- else puzzle[cell] = kept
        }
        return SudokuPuzzle(date, level, puzzle, solution)
    }

    private fun shuffle(list: MutableList<Int>, rnd: Random) {
        for (i in list.size - 1 downTo 1) {
            val j = rnd.nextInt(i + 1)
            val x = list[i]; list[i] = list[j]; list[j] = x
        }
    }

    /** The numbers that may still go in [cell], as bits 1 to 9. */
    private fun options(g: IntArray, cell: Int): Int {
        val r = cell / 9
        val c = cell % 9
        var used = 0
        for (i in 0 until 9) {
            used = used or (1 shl g[r * 9 + i]) or (1 shl g[i * 9 + c]) or
                (1 shl g[(r / 3 * 3 + i / 3) * 9 + c / 3 * 3 + i % 3])
        }
        return used.inv() and 0x3FE
    }

    /** The empty square with the fewest choices, or -1 when the grid is full. */
    private fun tightest(g: IntArray): Int {
        var best = -1
        var fewest = 10
        for (cell in 0 until 81) if (g[cell] == 0) {
            val n = Integer.bitCount(options(g, cell))
            if (n < fewest) { fewest = n; best = cell; if (n <= 1) break }
        }
        return best
    }

    private fun fill(g: IntArray, rnd: Random): Boolean {
        val cell = tightest(g)
        if (cell < 0) return true
        val bits = options(g, cell)
        for (n in (1..9).filter { bits and (1 shl it) != 0 }.toMutableList().also { shuffle(it, rnd) }) {
            g[cell] = n
            if (fill(g, rnd)) return true
        }
        g[cell] = 0
        return false
    }

    /** Counts solutions, stopping at [limit]. */
    fun solutions(g: IntArray, limit: Int): Int {
        val cell = tightest(g)
        if (cell < 0) return 1
        val bits = options(g, cell)
        var found = 0
        for (n in 1..9) if (bits and (1 shl n) != 0) {
            g[cell] = n
            found += solutions(g, limit - found)
            if (found >= limit) break
        }
        g[cell] = 0
        return found
    }
}
