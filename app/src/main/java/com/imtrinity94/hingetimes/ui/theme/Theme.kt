package com.imtrinity94.hingetimes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.imtrinity94.hingetimes.R
import com.imtrinity94.hingetimes.data.PictureTone

val Ink = Color(0xFF111111)
val InkSoft = Color(0xFF444444)
val Paper = Color(0xFFFFFFFF)
val Rule = Color(0xFFD6D3CC)

/** Tinos is metric-compatible with Times New Roman. */
val Tinos = FontFamily(
    Font(R.font.tinos_regular, FontWeight.Normal),
    Font(R.font.tinos_bold, FontWeight.Bold),
    Font(R.font.tinos_italic, FontWeight.Normal, FontStyle.Italic),
)

val Masthead = FontFamily(Font(R.font.unifraktur))

private val base = Typography()

private fun TextStyle.serif() = copy(fontFamily = Tinos)

private val typography = Typography(
    displayLarge = base.displayLarge.serif(), displayMedium = base.displayMedium.serif(), displaySmall = base.displaySmall.serif(),
    headlineLarge = base.headlineLarge.serif(), headlineMedium = base.headlineMedium.serif(), headlineSmall = base.headlineSmall.serif(),
    titleLarge = base.titleLarge.serif(), titleMedium = base.titleMedium.serif(), titleSmall = base.titleSmall.serif(),
    bodyLarge = base.bodyLarge.serif(), bodyMedium = base.bodyMedium.serif(), bodySmall = base.bodySmall.serif(),
    labelLarge = base.labelLarge.serif(), labelMedium = base.labelMedium.serif(), labelSmall = base.labelSmall.serif(),
)

private val colors = lightColorScheme(
    primary = Ink, onPrimary = Paper,
    secondary = InkSoft, onSecondary = Paper,
    background = Paper, onBackground = Ink,
    surface = Paper, onSurface = Ink,
    surfaceVariant = Color(0xFFF2F2F0), onSurfaceVariant = InkSoft,
    outline = Ink,
)

@Composable
fun HingeTimesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

/** Grey-tone colour matrix for article pictures. */
fun toneMatrix(tone: PictureTone): ColorMatrix? {
    val (contrast, lift) = when (tone) {
        PictureTone.SOFT -> 0.92f to 0.04f
        PictureTone.BW -> 1.5f to 0.05f
        PictureTone.ORIGINAL, PictureTone.HIDDEN -> return null
    }
    val r = 0.2126f * contrast
    val g = 0.7152f * contrast
    val b = 0.0722f * contrast
    val offset = (1f - contrast) * 128f + lift * 255f
    return ColorMatrix(
        floatArrayOf(
            r, g, b, 0f, offset,
            r, g, b, 0f, offset,
            r, g, b, 0f, offset,
            0f, 0f, 0f, 1f, 0f,
        )
    )
}
