package com.imtrinity94.hingetimes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.imtrinity94.hingetimes.R
import com.imtrinity94.hingetimes.data.PictureTone

/** The paper the edition is printed on. */
enum class PaperTheme(val label: String) {
    /** Follows the phone: Paper in light mode, Night in dark mode. Sepia is only ever chosen by hand. */
    AUTO("Auto"),
    PAPER("Paper"),
    SEPIA("Sepia"),
    NIGHT("Night"),
    ;

    /** The paper to print on now: Auto becomes Paper or Night, every other choice stays as it is. */
    fun resolve(systemDark: Boolean): PaperTheme = if (this == AUTO) (if (systemDark) NIGHT else PAPER) else this
}

/** Typefaces for the printed pages. */
enum class BodyFont(val label: String, val note: String) {
    TIMES("Times", "Tinos, the classic newspaper serif"),
    PT_SERIF("PT Serif", "Sturdy, very clear on screens"),
    CRIMSON("Crimson", "Old-style book face, light and elegant"),
    PT_SANS("PT Sans", "A plain sans-serif"),
}

/** Colours for one paper theme. */
data class Palette(
    val paper: Color,
    val ink: Color,
    val inkSoft: Color,
    val rule: Color,
    val codeBg: Color,
    val pictureBg: Color,
    val dark: Boolean,
    val theme: PaperTheme,
)

/** Colours for a theme. Call [PaperTheme.resolve] first; an unresolved Auto gets the light paper. */
fun paletteFor(theme: PaperTheme): Palette = when (theme) {
    PaperTheme.AUTO, PaperTheme.PAPER -> Palette(
        paper = Color(0xFFFFFFFF), ink = Color(0xFF111111), inkSoft = Color(0xFF4A4A4A),
        rule = Color(0xFFD6D3CC), codeBg = Color(0xFFF2F2F2), pictureBg = Color(0xFFE8E8E8), dark = false, theme = PaperTheme.PAPER,
    )
    PaperTheme.SEPIA -> Palette(
        paper = Color(0xFFF4ECD8), ink = Color(0xFF3B2F22), inkSoft = Color(0xFF6B5A45),
        rule = Color(0xFFD9CAAA), codeBg = Color(0xFFEADFC6), pictureBg = Color(0xFFE6DBC1), dark = false, theme = PaperTheme.SEPIA,
    )
    PaperTheme.NIGHT -> Palette(
        paper = Color(0xFF141414), ink = Color(0xFFE6E1D6), inkSoft = Color(0xFFA6A196),
        rule = Color(0xFF3A3835), codeBg = Color(0xFF222222), pictureBg = Color(0xFF262626), dark = true, theme = PaperTheme.NIGHT,
    )
}

val LocalPalette = staticCompositionLocalOf { paletteFor(PaperTheme.PAPER) }

// Current colours, for use inside composables. Capture them in a val before using them in a draw lambda.
val Ink: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.ink
val InkSoft: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.inkSoft
val Paper: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.paper
val Rule: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.rule

/** Tinos is metric-compatible with Times New Roman. It is also the typeface for the app's own controls. */
val Tinos = FontFamily(
    Font(R.font.tinos_regular, FontWeight.Normal),
    Font(R.font.tinos_bold, FontWeight.Bold),
    Font(R.font.tinos_italic, FontWeight.Normal, FontStyle.Italic),
)

private val PtSerif = FontFamily(
    Font(R.font.ptserif_regular, FontWeight.Normal),
    Font(R.font.ptserif_bold, FontWeight.Bold),
    Font(R.font.ptserif_italic, FontWeight.Normal, FontStyle.Italic),
)

private val Crimson = FontFamily(
    Font(R.font.crimson_regular, FontWeight.Normal),
    Font(R.font.crimson_bold, FontWeight.Bold),
    Font(R.font.crimson_italic, FontWeight.Normal, FontStyle.Italic),
)

private val PtSans = FontFamily(
    Font(R.font.ptsans_regular, FontWeight.Normal),
    Font(R.font.ptsans_bold, FontWeight.Bold),
    Font(R.font.ptsans_italic, FontWeight.Normal, FontStyle.Italic),
)

fun familyFor(font: BodyFont): FontFamily = when (font) {
    BodyFont.TIMES -> Tinos
    BodyFont.PT_SERIF -> PtSerif
    BodyFont.CRIMSON -> Crimson
    BodyFont.PT_SANS -> PtSans
}

/**
 * Crimson has small letters for its size, so it is set a little larger to read at the same size as the others.
 * Line spacing follows the same factor.
 */
fun opticalScale(font: BodyFont): Float = if (font == BodyFont.CRIMSON) 1.1f else 1f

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

@Composable
fun HingeTimesTheme(theme: PaperTheme, content: @Composable () -> Unit) {
    val p = paletteFor(theme)
    val colors = if (p.dark) {
        darkColorScheme(
            primary = p.ink, onPrimary = p.paper, secondary = p.inkSoft, onSecondary = p.paper,
            background = p.paper, onBackground = p.ink, surface = p.paper, onSurface = p.ink,
            surfaceVariant = p.codeBg, onSurfaceVariant = p.inkSoft, outline = p.ink,
        )
    } else {
        lightColorScheme(
            primary = p.ink, onPrimary = p.paper, secondary = p.inkSoft, onSecondary = p.paper,
            background = p.paper, onBackground = p.ink, surface = p.paper, onSurface = p.ink,
            surfaceVariant = p.codeBg, onSurfaceVariant = p.inkSoft, outline = p.ink,
        )
    }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = colors, typography = typography, content = content)
    }
}

/**
 * Colour matrix for article pictures. Soft grey is warmed to brown on sepia paper, and every picture is
 * dimmed a little on night paper so it doesn't glare.
 */
fun toneMatrix(tone: PictureTone, theme: PaperTheme): ColorMatrix? {
    val dim = if (theme == PaperTheme.NIGHT) 0.82f else 1f
    if (tone == PictureTone.ORIGINAL || tone == PictureTone.HIDDEN) {
        if (dim == 1f) return null
        return ColorMatrix(
            floatArrayOf(
                dim, 0f, 0f, 0f, 0f,
                0f, dim, 0f, 0f, 0f,
                0f, 0f, dim, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    }
    val (contrast, lift) = if (tone == PictureTone.BW) 1.5f to 0.05f else 0.92f to 0.04f
    // Per-channel tint applied to the grey value.
    val (tr, tg, tb) = if (theme == PaperTheme.SEPIA && tone == PictureTone.SOFT) Triple(1.06f, 0.97f, 0.82f) else Triple(1f, 1f, 1f)
    val k = contrast * dim
    val offset = ((1f - contrast) * 128f + lift * 255f) * dim
    fun row(t: Float) = floatArrayOf(0.2126f * k * t, 0.7152f * k * t, 0.0722f * k * t, 0f, offset * t)
    return ColorMatrix(row(tr) + row(tg) + row(tb) + floatArrayOf(0f, 0f, 0f, 1f, 0f))
}
