package com.imtrinity94.hingetimes

import com.imtrinity94.hingetimes.data.Almanac
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.Block
import com.imtrinity94.hingetimes.data.Crossword
import com.imtrinity94.hingetimes.data.Horoscope
import com.imtrinity94.hingetimes.data.Sign
import com.imtrinity94.hingetimes.data.Sudoku
import com.imtrinity94.hingetimes.data.SudokuLevel
import com.imtrinity94.hingetimes.data.Sunday
import com.imtrinity94.hingetimes.ui.cutting.sentenceAt
import com.imtrinity94.hingetimes.ui.reader.PullQuotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

class PaperPartsTest {
    private val day = LocalDate.of(2026, 12, 30)

    @Test fun sudokuHasOneSolutionAndIsTheSameAllDay() {
        for (level in SudokuLevel.entries) for (d in 0L until 12L) {
            val began = System.nanoTime()
            val p = Sudoku.forDay(day.plusDays(d), level)
            println("sudoku $level ${p.givens.count { it > 0 }} given, ${(System.nanoTime() - began) / 1_000_000} ms")
            assertEquals(1, Sudoku.solutions(p.givens.copyOf(), 2))
            for (i in 0 until 81) assertTrue(p.givens[i] == 0 || p.givens[i] == p.solution[i])
            for (r in 0 until 9) assertEquals(9, (0 until 9).map { p.solution[r * 9 + it] }.toSet().size)
            assertTrue(p.givens.contentEquals(Sudoku.forDay(day.plusDays(d), level).givens))
        }
    }

    @Test fun crosswordsCrossForAYear() {
        for (d in 0L until 365L) {
            val p = Crossword.forDay(day.plusDays(d))
            assertEquals(6, p.entries.size)
            for (e in p.entries) {
                assertEquals(e.answer, e.cells.map { p.letters[it] }.joinToString(""))
                assertEquals(e.number, p.numberAt(e.cells.first()))
                assertTrue(e.clue.isNotBlank() && !e.clue.uppercase().split(' ').contains(e.answer))
            }
        }
    }

    @Test fun starsDifferForEverySign() {
        for (d in 0L until 60L) {
            val texts = Sign.entries.map { Horoscope.reading(it, day.plusDays(d), 40).text }
            assertEquals(12, texts.toSet().size)
            assertTrue(texts.all { it.length < 280 })
        }
        assertTrue(Horoscope.reading(Sign.LEO, day, 5).luckyPage in 1..5)
    }

    private fun near(expected: LocalTime, got: LocalTime) = assertTrue("$expected but $got", abs(ChronoUnit.MINUTES.between(expected, got)) <= 3)

    @Test fun sunAndMoon() {
        val (rise, set) = Almanac.sun(day, 28.61, 77.21, ZoneId.of("Asia/Kolkata"))!!
        println("Delhi $rise $set")
        near(LocalTime.of(7, 13), rise)
        near(LocalTime.of(17, 34), set)
        // London on midsummer's day: 4:43 and 21:21.
        val (r2, s2) = Almanac.sun(LocalDate.of(2026, 6, 21), 51.51, -0.13, ZoneId.of("Europe/London"))!!
        near(LocalTime.of(4, 43), r2)
        near(LocalTime.of(21, 21), s2)
        assertEquals(null, Almanac.sun(day, 78.2, 15.6, ZoneId.of("Arctic/Longyearbyen")))
        // Total solar eclipse of 12 August 2026, and the total lunar eclipse of 3 March 2026.
        assertEquals("new", Almanac.moon(LocalDate.of(2026, 8, 12)).name)
        assertEquals("full", Almanac.moon(LocalDate.of(2026, 3, 3)).name)
    }

    private fun story(id: String, feed: String, ageDays: Int, now: Long) =
        Article(id, feed, feed, "Story $id", "https://example.com/$id", now - ageDays * 86_400_000L, "", listOf(Block.Para("One two three.")))

    @Test fun sundayHasStarredAndUnreadOnly() {
        val now = 1_800_000_000_000L
        val all = listOf(story("a", "x", 1, now), story("b", "x", 2, now), story("c", "y", 3, now), story("old", "y", 9, now))
        val e = Sunday.build(all, listOf(all[0]), mapOf("b" to now), emptyMap(), now)!!
        assertEquals(listOf("a", "c"), e.articles.map { it.id })
        assertEquals(null, Sunday.build(listOf(all[3]), emptyList(), emptyMap(), emptyMap(), now))
    }

    @Test fun quotesComeFromTheStory() {
        val paras = (1..14).map { Block.Para("Walkers came back to the ridge in week $it, and the path was dry. The best mornings on the hill give no warning at all to anybody. ".repeat(3).trim()) }
        val chosen = PullQuotes.choose(paras)
        assertTrue(chosen.isNotEmpty() && chosen.size <= 2)
        chosen.values.forEach { q -> assertTrue(paras.any { q in it.text }) }
        assertTrue(PullQuotes.choose(paras.take(3)).isEmpty())
    }

    @Test fun unreachedSourcesKeepTheirStories() {
        fun feed(n: Int, title: String = "S$n") = com.imtrinity94.hingetimes.data.Feed("https://s$n/feed", title, "https://s$n")
        fun story(id: String, n: Int, date: Long) = com.imtrinity94.hingetimes.data.Article(id, "https://s$n/feed", "S$n", id, "", date, "", emptyList())
        val list = com.imtrinity94.hingetimes.data.newEdition(
            fetched = listOf(story("new", 1, 30), story("gone", 3, 40)),
            saved = listOf(story("old1", 1, 10), story("old2", 2, 35)),
            failed = listOf(feed(2)),
            sources = listOf(feed(1, "Renamed"), feed(2)),
        )
        assertEquals(listOf("old2", "new"), list.map { it.id })
        assertEquals(listOf("S2", "Renamed"), list.map { it.source })
    }

    @Test fun sentences() {
        val t = "It rained. Then the light came. Everyone cheered."
        assertEquals("Then the light came.", t.substring(sentenceAt(t, 15)))
        assertEquals("It rained.", t.substring(sentenceAt(t, 2)))
        assertEquals("Everyone cheered.", t.substring(sentenceAt(t, t.length)))
    }
}
