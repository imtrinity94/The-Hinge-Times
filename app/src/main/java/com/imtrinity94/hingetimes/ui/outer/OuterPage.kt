package com.imtrinity94.hingetimes.ui.outer

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.imtrinity94.hingetimes.R
import com.imtrinity94.hingetimes.ui.front.toRoman
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.ui.theme.Masthead
import com.imtrinity94.hingetimes.ui.theme.Paper
import com.imtrinity94.hingetimes.ui.theme.PaperTheme
import com.imtrinity94.hingetimes.ui.theme.Tinos
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The front of the folded newspaper, for whoever sits opposite: the name, the logo and the date.
 * It never says what is being read.
 *
 * The letters are raised with gold sides. Light runs along the gold as the phone tilts, and a tap on the logo turns its page.
 */
@Composable
fun OuterPage() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Once a minute: a new date after midnight, and a tiny shift so nothing burns into the screen.
    LaunchedEffect(Unit) {
        while (true) { delay(60_000L); now = System.currentTimeMillis() }
    }
    val tilt = rememberTilt()
    val turn = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    OuterFace(
        now = now,
        tilt = { tilt.value },
        turn = { turn.value },
        onLogo = {
            if (!turn.isRunning) scope.launch {
                turn.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
                turn.snapTo(0f)
            }
        },
    )
}

/**
 * The page itself. [tilt] runs from -1 to 1 each way and [turn] from 0 to 1. Both are only read while drawing,
 * so a moving phone redraws the page without composing or measuring it again.
 *
 * Positions are written for a page 360 wide and 840 tall, then scaled to the screen.
 */
@Composable
internal fun OuterFace(now: Long, tilt: () -> Offset, turn: () -> Float, onLogo: () -> Unit) {
    val palette = LocalPalette.current
    val gold = when (palette.theme) {
        PaperTheme.NIGHT -> GOLD_ON_DARK
        PaperTheme.SEPIA -> GOLD_ON_SEPIA
        else -> GOLD_ON_LIGHT
    }
    val logo = painterResource(R.drawable.ic_launcher_foreground)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val day = remember(now / 60_000L) { date("EEEE", now) }
    val date = remember(now / 60_000L) { date("d MMMM yyyy", now) }
    val issue = remember(now / 60_000L) {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        "Vol. ${toRoman(cal.get(Calendar.YEAR) - 2025)} · No. ${cal.get(Calendar.DAY_OF_YEAR)}"
    }
    val minute = (now / 60_000L).toInt()

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Paper).paperGrain()
            .semantics { contentDescription = "The Hinge Times. $day, $date" },
    ) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        // Every size follows the screen, not the phone's text size: this page is a poster, not reading matter.
        val u = min(w / 360f, h / 740f)
        val lines = remember(day, date, issue, u, density) {
            fun line(text: String, size: Float, baseline: Float, part: Part, depth: Float, family: FontFamily, bold: Boolean = false, italic: Boolean = false): Line {
                fun measure(s: Float) = measurer.measure(
                    text,
                    TextStyle(
                        fontFamily = family, fontSize = with(density) { (s * u).toSp() },
                        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                    ),
                    softWrap = false, maxLines = 1,
                )
                val full = measure(size)
                val room = 256f * u
                return Line(if (full.size.width > room) measure(size * room / full.size.width) else full, baseline, part, depth)
            }
            listOf(
                line("The", 57.6f, 352f, Part.MIDDLE, 1.33f, Masthead),
                line("Hinge", 99f, 444f, Part.MIDDLE, 1.33f, Masthead),
                line("Times", 99f, 541f, Part.MIDDLE, 1.33f, Masthead),
                line(day, 44f, 690f, Part.BOTTOM, 0.67f, Tinos, bold = true),
                line(date, 26.5f, 722f, Part.BOTTOM, 0.33f, Tinos),
                line(issue, 18f, 769f, Part.BOTTOM, 0.33f, Tinos, italic = true),
            )
        }
        Box(
            Modifier.fillMaxSize().drawBehind {
                val lean = tilt()
                val extra = size.height / u - 840f // How much taller (or shorter) this screen is than the drawing.
                translate((minute % 5 - 2).dp.toPx() / 2f, (minute / 5 % 5 - 2).dp.toPx() / 2f) {
                    val leaf = Leaf(gold, lean, size)
                    rules(leaf, u, extra)
                    lines.forEach { raised(it, leaf, lean, u, extra) }
                    logo(logo, turn(), u)
                }
            },
        )
        Box(
            Modifier.align(Alignment.TopCenter).padding(top = with(density) { (62f * u).toDp() })
                .size(with(density) { (154f * u).toDp() })
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Turn the page", onClick = onLogo),
        )
    }
}

private fun date(pattern: String, at: Long) = SimpleDateFormat(pattern, Locale.ENGLISH).format(Date(at))

/** Which end of the page a line keeps its distance from when the screen is taller or shorter than the drawing. */
private enum class Part(val share: Float) { MIDDLE(0.5f), BOTTOM(1f) }

private class Line(val text: TextLayoutResult, val baseline: Float, val part: Part, val depth: Float)

/** Each gold as it is, then where the light falls on it. */
private class Gold(
    val face: Color, val shadow: Float,
    val bright: Pair<Color, Color>, val middle: Pair<Color, Color>, val deep: Pair<Color, Color>,
)

private fun gold(face: Long, shadow: Float, bright: Long, brightLit: Long, middle: Long, middleLit: Long, deep: Long) =
    Gold(Color(face), shadow, Color(bright) to Color(brightLit), Color(middle) to Color(middleLit), Color(deep) to Color(0xFFD9A53C))

private val GOLD_ON_LIGHT = gold(0xFF141414, 0.10f, 0xFFD9AE4E, 0xFFFFF3C4, 0xFFB07D24, 0xFFFFE08A, 0xFF7A500C)
private val GOLD_ON_SEPIA = gold(0xFF17130E, 0.12f, 0xFFD9AE4E, 0xFFFFF6D2, 0xFFB07D24, 0xFFFFE08A, 0xFF7A500C)
private val GOLD_ON_DARK = gold(0xFFF6F3EC, 0.30f, 0xFFE0B55A, 0xFFFFF6D2, 0xFFB9862F, 0xFFFFE59A, 0xFF7C5719)

/** Gold with one band of light across the whole page. The band moves with the tilt. */
private class Leaf(val gold: Gold, tilt: Offset, private val page: Size) {
    private val at = (0.52f + tilt.x * 0.42f + tilt.y * 0.16f).coerceIn(0.03f, 0.97f)

    /** [origin] is where the painted thing starts on the page, so the band lines up from one thing to the next. */
    fun brush(tone: Pair<Color, Color>, origin: Offset = Offset.Zero): Brush = Brush.linearGradient(
        0f to tone.first, max(0f, at - 0.17f) to tone.first, at to tone.second, min(1f, at + 0.17f) to tone.first, 1f to tone.first,
        start = Offset(0f, page.height * 0.18f) - origin,
        end = Offset(page.width, page.height * 0.93f) - origin,
    )
}

/** Raises a shape off the paper: its shadow, then its gold sides from the lowest up, then its face. */
private fun DrawScope.raise(depth: Float, leaf: Leaf, tilt: Offset, origin: Offset, face: Brush, shape: DrawScope.(Brush) -> Unit) {
    val shadow = SolidColor(Color.Black.copy(alpha = leaf.gold.shadow))
    for (i in 1..3) {
        translate(depth * (0.4f + i * 0.45f - tilt.x * i * 0.5f), depth * (0.6f + i * 0.45f - tilt.y * i * 0.4f)) { shape(shadow) }
    }
    val bright = leaf.brush(leaf.gold.bright, origin)
    val middle = leaf.brush(leaf.gold.middle, origin)
    val deep = leaf.brush(leaf.gold.deep, origin)
    // Thick letters need a step in between, or their corners show gaps.
    val steps = if (depth > 1.dp.toPx()) listOf(1f, 0.5f) else listOf(1f)
    for (s in steps) {
        val d = depth * s
        translate(d, d) { shape(deep) }
        translate(d, 0f) { shape(deep) }
        translate(0f, d) { shape(deep) }
        translate(d, -d) { shape(middle) }
        translate(-d, d) { shape(middle) }
        translate(-d, 0f) { shape(bright) }
        translate(0f, -d) { shape(bright) }
        translate(-d, -d) { shape(bright) }
    }
    shape(face)
}

private fun DrawScope.raised(line: Line, leaf: Leaf, tilt: Offset, u: Float, extra: Float) {
    val origin = Offset((size.width - line.text.size.width) / 2f, (line.baseline + extra * line.part.share) * u - line.text.firstBaseline)
    // Without an alpha of its own, text keeps the alpha it was last drawn with: the shadow's.
    raise(line.depth * u, leaf, tilt, origin, SolidColor(leaf.gold.face)) { drawText(line.text, it, topLeft = origin, alpha = 1f) }
}

/** The double border, and the lines above and below the date. All gold. */
private fun DrawScope.rules(leaf: Leaf, u: Float, extra: Float) {
    val right = size.width / u
    val bottom = size.height / u
    val left = right / 2f - 128f
    val bars = listOf(
        Rect(25f, 39f, right - 25f, 41f), Rect(25f, bottom - 27f, right - 25f, bottom - 25f),
        Rect(25f, 39f, 27f, bottom - 25f), Rect(right - 27f, 39f, right - 25f, bottom - 25f),
        Rect(30f, 44f, right - 30f, 45f), Rect(30f, bottom - 31f, right - 30f, bottom - 30f),
        Rect(30f, 44f, 31f, bottom - 30f), Rect(right - 31f, 44f, right - 30f, bottom - 30f),
        Rect(left, 633f + extra, left + 256f, 636f + extra), Rect(left, 639f + extra, left + 256f, 640f + extra),
        Rect(left, 740f + extra, left + 256f, 741f + extra),
    )
    raise(0.33f * u, leaf, tilt = Offset.Zero, origin = Offset.Zero, face = leaf.brush(leaf.gold.middle)) { brush ->
        bars.forEach { drawRect(brush, Offset(it.left * u, it.top * u), Size(it.width * u, it.height * u)) }
    }
}

/** The app's little newspaper. While [turn] goes from 0 to 1 its right page lifts, crosses the spine and lands on the left. */
private fun DrawScope.logo(painter: Painter, turn: Float, u: Float) {
    val whole = 2.2f * 108f * u
    val spine = Offset(size.width / 2f, 139f * u)

    fun page(rightSide: Boolean, width: Float = 1f, slant: Float = 0f, shade: Float = 0f, lift: Float = 0f) {
        val m = Matrix().apply {
            values[Matrix.ScaleX] = width * (1f + lift)
            values[Matrix.SkewY] = slant * (1f + lift)
            values[Matrix.ScaleY] = 1f + lift
        }
        withTransform({
            translate(spine.x, spine.y)
            transform(m)
            translate(-whole / 2f, -whole / 2f)
            if (rightSide) clipRect(left = whole / 2f, top = 0f, right = whole, bottom = whole)
            else clipRect(left = 0f, top = 0f, right = whole / 2f, bottom = whole)
        }) {
            val filter = if (shade > 0f) ColorFilter.tint(Color(0xFF3C280F).copy(alpha = shade.coerceAtMost(1f)), BlendMode.SrcAtop) else null
            with(painter) { draw(Size(whole, whole), colorFilter = filter) }
        }
    }

    val turning = turn > 0f && turn < 1f
    val across = cos(turn * PI.toFloat())
    val up = sin(turn * PI.toFloat())
    page(rightSide = false, shade = if (turning && across < 0f) 0.28f * up else 0f)
    page(rightSide = true, shade = if (turning && across > 0f) 0.4f * (1f - turn * 1.4f) else 0f)
    if (!turning) return
    if (across > 0f) page(rightSide = true, width = max(across, 0.02f), slant = -0.3f * up, shade = 0.12f * up, lift = 0.1f * up)
    else page(rightSide = false, width = max(-across, 0.02f), slant = 0.3f * up, shade = 0.2f * up, lift = 0.1f * up)
}

/**
 * How far the phone leans from the way it is usually being held, -1 to 1 each way.
 * Stays at rest where there is no sensor, or where the phone is set to remove animations.
 */
@Composable
private fun rememberTilt(): State<Offset> {
    val context = LocalContext.current
    val tilt = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(context) {
        val still = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        val sensors = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            private var rest: Offset? = null
            private var smooth = Offset.Zero

            override fun onSensorChanged(event: SensorEvent) {
                val pull = Offset(event.values[0], event.values[1])
                // The resting position follows slowly, so the light comes back to the middle in any reading position.
                val from = rest ?: pull
                rest = from + (pull - from) * 0.008f
                val lean = (pull - from) / 3.5f
                smooth += (Offset(lean.x.coerceIn(-1f, 1f), -lean.y.coerceIn(-1f, 1f)) - smooth) * 0.15f
                // A phone held still doesn't redraw the page.
                if (abs(smooth.x - tilt.value.x) + abs(smooth.y - tilt.value.y) > 0.012f) tilt.value = smooth
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null && !still) sensors?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensors?.unregisterListener(listener) }
    }
    return tilt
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
