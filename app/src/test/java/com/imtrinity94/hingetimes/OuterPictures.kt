package com.imtrinity94.hingetimes

import android.graphics.Bitmap
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import com.imtrinity94.hingetimes.ui.outer.OuterFace
import com.imtrinity94.hingetimes.ui.outer.OuterPage
import com.imtrinity94.hingetimes.ui.theme.HingeTimesTheme
import com.imtrinity94.hingetimes.ui.theme.PaperTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h840dp-xxhdpi")
class OuterPictures {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun print(name: String) {
        rule.waitForIdle()
        val v = rule.activity.findViewById<android.view.View>(android.R.id.content)
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(android.graphics.Canvas(b)) }
        val s = Bitmap.createScaledBitmap(b, b.width / 2, b.height / 2, true)
        val o = ByteArrayOutputStream(); s.compress(Bitmap.CompressFormat.JPEG, 82, o)
        Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP).chunked(3000).forEach { println("PIC $name $it") }
    }

    private fun faces(tag: String) {
        var theme by mutableStateOf(PaperTheme.SEPIA); var tilt by mutableStateOf(Offset.Zero); var turn by mutableStateOf(0f)
        rule.setContent { HingeTimesTheme(theme) { OuterFace(1798608000000L, { tilt }, { turn }, {}) } }
        print(tag + "sepia")
        tilt = Offset(-0.5f, 0f); turn = 0.25f; theme = PaperTheme.PAPER; print(tag + "light")
        tilt = Offset(0.6f, 0.2f); turn = 0.7f; theme = PaperTheme.NIGHT; print(tag + "dark")
    }

    @Test fun tall() = faces("tall-")

    @Test @Config(qualifiers = "w410dp-h800dp-xhdpi") fun pixel() = faces("pixel-")

    @Test fun live() {
        rule.mainClock.autoAdvance = false
        rule.setContent { HingeTimesTheme(PaperTheme.SEPIA) { OuterPage() } }
        rule.mainClock.advanceTimeBy(100)
        rule.onNode(hasClickAction()).performClick()
        rule.mainClock.advanceTimeBy(350)
        print("live-mid")
        rule.mainClock.advanceTimeBy(1500)
        print("live-end")
    }
}
