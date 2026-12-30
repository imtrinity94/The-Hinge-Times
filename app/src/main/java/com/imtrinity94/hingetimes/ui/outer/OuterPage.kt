package com.imtrinity94.hingetimes.ui.outer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.imtrinity94.hingetimes.R
import com.imtrinity94.hingetimes.ui.front.toRoman
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.ui.theme.Masthead
import com.imtrinity94.hingetimes.ui.theme.Paper
import com.imtrinity94.hingetimes.ui.theme.PaperTheme
import com.imtrinity94.hingetimes.ui.theme.Tinos
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * The front of the folded newspaper, for whoever sits opposite: the name, the logo and the date.
 * It never says what is being read.
 */
@Composable
fun OuterPage() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Once a minute: a new date after midnight, and a tiny shift so nothing burns into the screen.
    LaunchedEffect(Unit) {
        while (true) { delay(60_000L); now = System.currentTimeMillis() }
    }
    val minute = (now / 60_000L).toInt()
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    fun date(pattern: String) = SimpleDateFormat(pattern, Locale.ENGLISH).format(Date(now))

    BoxWithConstraints(Modifier.fillMaxSize().background(Paper).paperGrain()) {
        // Every size follows the screen, not the phone's text size: this page is a poster, not reading matter.
        val unit = min(maxWidth, maxHeight * 0.46f)
        Box(
            Modifier.fillMaxSize()
                .offset(x = (minute % 5 - 2).dp, y = (minute / 5 % 5 - 2).dp)
                .padding(unit * 0.07f)
                .border(2.dp, Ink).padding(5.dp).border(1.dp, Ink)
                .padding(horizontal = unit * 0.06f, vertical = unit * 0.09f),
        ) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                // The launcher picture has a wide empty margin, which is cropped off here.
                Box(Modifier.size(unit * 0.42f).clipToBounds(), contentAlignment = Alignment.Center) {
                    Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.requiredSize(unit * 0.66f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Line("The", unit * 0.16f, Masthead)
                    Line("Hinge", unit * 0.275f, Masthead)
                    Line("Times", unit * 0.275f, Masthead)
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    HorizontalDivider(color = Ink, thickness = 3.dp)
                    Spacer(Modifier.height(3.dp))
                    HorizontalDivider(color = Ink, thickness = 1.dp)
                    Spacer(Modifier.height(unit * 0.05f))
                    Line(date("EEEE"), unit * 0.12f, Tinos, bold = true)
                    Line(date("d MMMM yyyy"), unit * 0.078f, Tinos)
                    Spacer(Modifier.height(unit * 0.05f))
                    HorizontalDivider(color = Ink, thickness = 1.dp)
                    Spacer(Modifier.height(unit * 0.03f))
                    Line(
                        "Vol. ${toRoman(cal.get(Calendar.YEAR) - 2025)} · No. ${cal.get(Calendar.DAY_OF_YEAR)}",
                        unit * 0.05f, Tinos, italic = true, soft = true,
                    )
                }
            }
        }
    }
}

/** A faint paper grain in the ink's colour, with a little shade towards the bottom right corner. */
@Composable
private fun Modifier.paperGrain(): Modifier {
    val palette = LocalPalette.current
    val tile = ImageBitmap.imageResource(R.drawable.paper_grain)
    val grain = remember(tile) { ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated)) }
    val tint = remember(palette) { ColorFilter.tint(palette.ink) }
    val strength = when (palette.theme) {
        PaperTheme.SEPIA -> 0.7f
        PaperTheme.NIGHT -> 0.45f
        else -> 0.55f
    }
    return drawBehind {
        drawRect(grain, alpha = strength, colorFilter = tint)
        drawRect(
            Brush.linearGradient(
                0.6f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.06f),
                start = Offset.Zero, end = Offset(size.width, size.height),
            ),
        )
    }
}

@Composable
private fun Line(text: String, size: Dp, family: FontFamily, bold: Boolean = false, italic: Boolean = false, soft: Boolean = false) {
    val sp = with(LocalDensity.current) { size.toSp() }
    Text(
        text, fontFamily = family, fontSize = sp, lineHeight = sp * 1.08f, color = if (soft) InkSoft else Ink,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
    )
}
