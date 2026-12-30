package com.imtrinity94.hingetimes

import android.graphics.Bitmap
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.Block
import com.imtrinity94.hingetimes.data.PictureTone
import com.imtrinity94.hingetimes.ui.front.FrontPicker
import com.imtrinity94.hingetimes.ui.outer.OuterFront
import com.imtrinity94.hingetimes.ui.outer.OuterPage
import com.imtrinity94.hingetimes.ui.outer.OuterRest
import com.imtrinity94.hingetimes.ui.theme.BodyFont
import com.imtrinity94.hingetimes.ui.theme.HingeTimesTheme
import com.imtrinity94.hingetimes.ui.theme.PaperTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h840dp-xxhdpi")
class OuterPictures {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun print(name: String) {
        repeat(8) { Thread.sleep(150); rule.waitForIdle() }
        val v = rule.activity.findViewById<android.view.View>(android.R.id.content)
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(android.graphics.Canvas(b)) }
        val s = Bitmap.createScaledBitmap(b, b.width / 2, b.height / 2, true)
        val o = ByteArrayOutputStream(); s.compress(Bitmap.CompressFormat.JPEG, 82, o)
        Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP).chunked(3000).forEach { println("PIC $name $it") }
    }

    private val now = 1798608000000L

    private fun edition(picture: Boolean, title: String): com.imtrinity94.hingetimes.ui.front.FrontEdition {
        val b = Bitmap.createBitmap(900, 600, Bitmap.Config.ARGB_8888)
        for (y in 0 until 600) for (x in 0 until 900) b.setPixel(x, y, android.graphics.Color.rgb(50 + y / 4, 80 + y / 8, 160 - x / 12))
        val f = File.createTempFile("pic", ".jpg"); f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        val text = "The first clear morning in two weeks brought walkers back to the ridge, where the snow line has dropped below the upper huts."
        val names = listOf(title, "Night trains return to the coast line this spring", "A small library opens in an old post office", "Why old maps still get the rivers right", "The long and rather winding story of a town that moved its whole main street uphill, twice", "Bread, slowly", "A clock that runs on rain")
        return FrontPicker.build(names.mapIndexed { i, t ->
            Article("$i", "f$i", listOf("The Mountain Post", "Rail Weekly", "Town Notes", "Field Journal")[i % 4], t, "https://x.y/$i", now - i * 1000, text,
                if (i == 0 && picture) listOf(Block.Image(f.toURI().toString().replace("file:/", "file:///"), "", 900, 600)) else emptyList())
        }, { PictureTone.ORIGINAL }, now)
    }

    private fun faces(tag: String) {
        val full = edition(true, "First light over the high passes")
        val long = edition(false, "What a very long headline does to a small page when nobody has cut it down to size before printing")
        var step by mutableStateOf(0)
        rule.setContent {
            HingeTimesTheme(listOf(PaperTheme.PAPER, PaperTheme.SEPIA, PaperTheme.NIGHT, PaperTheme.PAPER)[step]) {
                when (step) { 0, 2 -> OuterFront(full, 7, BodyFont.TIMES, now); 1 -> OuterFront(long, 7, BodyFont.CRIMSON, now); else -> OuterRest(now) }
            }
        }
        for (i in 0..3) { step = i; print("$tag$i") }
    }

    @Test fun tall() = faces("tall-")

    @Test @Config(qualifiers = "w410dp-h800dp-xhdpi") fun pixel() = faces("pixel-")

    @Test fun live() {
        rule.mainClock.autoAdvance = false
        rule.setContent { HingeTimesTheme(PaperTheme.SEPIA) { OuterPage(edition(true, "First light over the high passes"), 7, BodyFont.TIMES) } }
        rule.mainClock.advanceTimeBy(1000); print("live-1start")
        rule.mainClock.advanceTimeBy(31_500); print("live-2rest")
        rule.onNode(hasClickAction()).performClick()
        rule.mainClock.advanceTimeBy(1500); print("live-3tapped")
    }
}
