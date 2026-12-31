package com.imtrinity94.hingetimes

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.Block
import com.imtrinity94.hingetimes.data.City
import com.imtrinity94.hingetimes.data.Extras
import com.imtrinity94.hingetimes.data.Feed
import com.imtrinity94.hingetimes.data.FeedRepository
import com.imtrinity94.hingetimes.data.Profile
import com.imtrinity94.hingetimes.data.Sudoku
import com.imtrinity94.hingetimes.data.SudokuLevel
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h900dp-xhdpi")
class PaperPictures {
    @get:Rule val rule = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private val app get() = ApplicationProvider.getApplicationContext<Context>()

    private fun settle() = repeat(10) { Thread.sleep(150); rule.waitForIdle() }

    private fun print(name: String) {
        settle()
        scenario.onActivity { a ->
            val v = a.findViewById<android.view.View>(android.R.id.content)
            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            val node = android.graphics.RenderNode("page").apply { setPosition(0, 0, v.width, v.height) }
            v.draw(node.beginRecording()); node.endRecording()
            android.media.ImageReader.newInstance(v.width, v.height, android.graphics.PixelFormat.RGBA_8888, 1).use { reader ->
                val hw = android.graphics.HardwareRenderer().apply { setSurface(reader.surface); setContentRoot(node) }
                hw.createRenderRequest().setWaitForPresent(true).syncAndDraw()
                reader.acquireNextImage().use { b.copyPixelsFromBuffer(it.planes[0].buffer) }
                hw.destroy()
            }
            val o = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 80, o)
            Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP).chunked(3000).forEach { println("PIC $name $it") }
        }
    }

    private fun seed(theme: String, sections: Boolean) {
        val b = Bitmap.createBitmap(900, 600, Bitmap.Config.ARGB_8888)
        for (y in 0 until 600) for (x in 0 until 900) b.setPixel(x, y, android.graphics.Color.rgb(50 + y / 4, 80 + y / 8, 160 - x / 12))
        val f = File.createTempFile("pic", ".jpg"); f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        val now = System.currentTimeMillis()
        val p = listOf(
            "The first clear morning in two weeks brought walkers back to the ridge, where the snow line has dropped below the upper huts. By seven the car park was full, and by eight the first of them were already on their way down for breakfast.",
            "Nobody had planned it. The forecast had promised cloud until the weekend, and the hut keepers had kept their shutters closed. Then the wind turned in the night, and the valley woke to a sky with nothing in it.",
            "The path has been shut since the storm took out the lower bridge. Volunteers carried the new timbers up by hand, eleven trips in all, and laid the last of them on Sunday afternoon.",
            "The hut keeper has watched this ridge for thirty winters. The best mornings on the hill give no warning at all. The trick, by this account, is to listen.",
        )
        val names = listOf("First light over the high passes", "Night trains return to the coast line this spring", "A small library opens in an old post office", "Why old maps still get the rivers right", "The town that moved its whole main street uphill, twice", "Bread, slowly", "A clock that runs on rain", "The keyboard that learned to stay out of the way", "Old batteries, second lives", "What a phone hears when it folds", "Six cables, one drawer", "A year of writing on paper first", "The case for slower software", "Lights for the last mile", "Two bridges and a ferry")
        val feeds = listOf("The Mountain Post", "Rail Weekly", "Town Notes", "Field Journal").mapIndexed { i, t -> Feed("https://f$i.invalid/feed", t, "https://f$i.invalid") }
        val list = names.mapIndexed { i, t ->
            val fd = feeds[i % 4]
            Article("id$i", fd.feedUrl, fd.title, t, "https://example.com/$i", now - i * 3_600_000L, if (i == 0) "One valley, two weeks of cloud, and a morning worth the wait." else "", buildList {
                repeat(if (i == 0) 8 else 1) { r -> add(Block.Para(p[r % 4])); if (r == 1 || (i > 0 && i % 3 != 0)) add(Block.Image(f.toURI().toString().replace("file:/", "file:///"), "The upper huts at sunrise.", 900, 600)); add(Block.Para(p[(r + 1) % 4])) }
            })
        }
        FeedRepository(app).run { saveFeeds(feeds); saveArticles(list); saveStarred(listOf(list[0], list[5])); saveProfiles(listOf(Profile("t", "Tech", setOf(feeds[3].feedUrl)))) }
        app.getSharedPreferences("hinge_times", Context.MODE_PRIVATE).edit().putString("theme", theme).putString("tone", "ORIGINAL").putString("sign", "CAPRICORN")
            .putString("city", "Greater Noida\tDelhi, India\tIN\t28.61\t77.21\tAsia/Kolkata").putBoolean("part.SECTIONS", sections).putBoolean("part.PULL_QUOTES", true).commit()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        settle()
        scenario.onActivity { a ->
            val v = androidx.lifecycle.ViewModelProvider(a)
            println("LIVE theme $theme saved " + a.getSharedPreferences("hinge_times", Context.MODE_PRIVATE).getString("theme", "?") + " shown " + v[AppViewModel::class.java].reading.value.theme)
            v[AppViewModel::class.java].setTheme(com.imtrinity94.hingetimes.ui.theme.PaperTheme.valueOf(theme))
            v[ExtrasViewModel::class.java].setPart(Part.SECTIONS, sections)
        }
        settle(); Thread.sleep(2500); settle()
    }

    private fun tap(text: String) { rule.onAllNodes(hasText(text, substring = true)).onFirst().let { n -> runCatching { n.performScrollTo() }; n.performClick() }; settle() }
    private fun tapAt(x: Float, y: Float) { rule.onAllNodes(hasContentDescription("Newspaper", substring = true)).onFirst().performTouchInput { click(Offset(x * density, y * density)) }; rule.mainClock.advanceTimeBy(800); settle() }

    @Test fun folded() {
        seed("PAPER", false)
        print("fold-1front")
        tap("First light over"); print("fold-2story")
        tapAt(300f, 500f); print("fold-3next")
        // The scissors: 50 dp in from the right-hand margin.
        tapAt(411f - 30f - 50f, 30f); print("fold-4cut")
        tap("The path has been shut"); tap("The hut keeper"); print("fold-5chosen")
        tap("Make the cutting"); print("fold-6cutting")
        rule.onAllNodes(hasContentDescription("The cutting", substring = true)).onFirst().performTouchInput { click(Offset(width * .5f, height * .62f)) }
        print("fold-7marked")
        tap("Choose again"); tap("Back to the paper")
        rule.runOnUiThread { scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() } }; settle()
        tap("Crossword"); print("link-1"); rule.runOnUiThread { scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() } }; settle(); tap("Your stars"); print("back-1stars")
        tapAt(300f, 860f - 90f); print("back-2puzzles")
        tapAt(200f, 250f); print("back-3sudoku")
        rule.onAllNodes(hasContentDescription("Sudoku grid")).onFirst().performTouchInput { click(Offset(width * .5f, height * .5f)) }
        rule.onAllNodes(hasContentDescription("7")).onFirst().performClick(); tap("Check my numbers"); print("back-4played")
        rule.onAllNodes(hasText("Yesterday", substring = true)).onLast().performClick(); print("back-5answer"); tap("Back to the paper")
        tapAt(200f, 640f); print("back-6crossword")
        listOf("P", "A", "N").forEach { rule.onAllNodes(hasContentDescription(it)).onFirst().performClick() }; print("back-7typed")
    }

    @Test fun settings() {
        seed("NIGHT", false); print("set-0front")
        tap("Aa"); tap("Reading"); runCatching { rule.onAllNodes(hasText("Pull quotes")).onFirst().performScrollTo() }; print("set-1parts")
        tap("Change sign"); print("set-2sign")
    }

    @Test @Config(qualifiers = "w832dp-h750dp-land-xhdpi") fun open() {
        seed("SEPIA", true); print("open-1front"); repeat(2) { n -> rule.onAllNodes(hasText("First light", substring = true)).onFirst().let { }; scenario.onActivity { a -> val v = a.window.decorView; val t = android.os.SystemClock.uptimeMillis(); fun ev(k: Int, y: Float, dt: Long) { val e = android.view.MotionEvent.obtain(t, t + dt, k, 700f, y, 0); v.dispatchTouchEvent(e); e.recycle() }; ev(0, 1350f, 0); for (q in 1..20) ev(2, 1350f - 55f * q, q * 40L); ev(2, 250f, 1200L); ev(1, 250f, 1400L) }; print("open-1scroll$n") }; scenario.recreate(); settle()
        tap("First light over"); print("open-2story"); tapAt(700f, 400f); print("open-3next")
        rule.runOnUiThread { scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() } }; settle()
        tap("Tech:"); print("open-4section")
        rule.runOnUiThread { scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() } }; settle()
        tap("On this day"); print("open-5back")
        tapAt(700f, 200f); print("open-6"); tapAt(700f, 200f); print("open-7")
        rule.runOnUiThread { scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() } }; settle()
    }

    @Test @Config(qualifiers = "w832dp-h750dp-land-xhdpi") fun sunday() {
        seed("PAPER", false)
        tap("Aa"); tap("See this week"); print("sun-1front"); tap("Bread, slowly"); print("sun-2story")
    }

    @Test fun names() {
        for ((q, f) in listOf("w320dp-h640dp" to 1f, "w384dp-h900dp" to 1.3f, "w750dp-h832dp" to 1f, "w832dp-h750dp" to 1f, "w832dp-h750dp" to 1.1f, "w832dp-h750dp" to 1.5f, "w832dp-h750dp" to 1.2f)) {
            org.robolectric.RuntimeEnvironment.setQualifiers(q + "-xhdpi"); org.robolectric.RuntimeEnvironment.setFontScale(f)
            seed("PAPER", false)
            val n = "nm-" + q.substring(1, q.indexOf("dp")) + "-" + (f * 10).toInt()
            print(n + "a"); tap("First light over"); print(n + "b"); tap("The Hinge Times"); rule.onAllNodes(hasText("INSIDE TODAY")).onFirst().assertExists(); println("LIVE home ok " + n); scenario.close()
        }
    }

    @Test fun online() = runBlocking {
        val x = Extras(app)
        println("LIVE events " + runCatching { x.events(LocalDate.now()) }.fold({ l -> l.joinToString(" | ") }, { it.toString() }))
        println("LIVE cities " + runCatching { x.findCity("New Delhi") }.fold({ l -> l.joinToString(" | ") }, { it.toString() }))
        println("LIVE weather " + runCatching { x.weather(City("New Delhi", "", "IN", 28.61, 77.21, "Asia/Kolkata")) })
        println("LIVE kept " + x.savedWeather(City("New Delhi", "", "IN", 28.61, 77.21, "Asia/Kolkata")) + x.savedEvents(LocalDate.now()).size)
    }
}
