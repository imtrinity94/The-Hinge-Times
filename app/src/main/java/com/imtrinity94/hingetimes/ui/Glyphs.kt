package com.imtrinity94.hingetimes.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import com.imtrinity94.hingetimes.data.Sign
import com.imtrinity94.hingetimes.data.Sky
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/** Small line drawings for the paper: the weather, the moon and the signs of the zodiac, on a 24 by 24 grid. */
@Composable
private fun LineDrawing(data: String, color: Color, modifier: Modifier, weight: Float = 1.6f) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(modifier) {
        scale(size.minDimension / 24f, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(weight, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private const val CLOUD = "M7 18.5a4 4 0 0 1 0-8 5.5 5.5 0 0 1 10.6-1.2A4.6 4.6 0 0 1 17.5 18.5Z"
private const val HIGH_CLOUD = "M7 15a4 4 0 0 1 0-8 5.5 5.5 0 0 1 10.6-1.2A4.6 4.6 0 0 1 17.5 15Z"

@Composable
fun SkyDrawing(sky: Sky, color: Color, modifier: Modifier) = LineDrawing(
    when (sky) {
        Sky.SUN -> "M16.5 12a4.5 4.5 0 1 1-9 0 4.5 4.5 0 1 1 9 0M12 2v2.5M12 19.5V22M2 12h2.5M19.5 12H22M4.9 4.9l1.8 1.8M17.3 17.3l1.8 1.8M4.9 19.1l1.8-1.8M17.3 6.7l1.8-1.8"
        Sky.SUN_AND_CLOUD -> "M8 1.5v2M2 8h2M3.6 3.6l1.4 1.4M12.6 3.6l-1.4 1.4M4.9 10.9A4 4 0 1 1 11.9 7.5M10 21a3.5 3.5 0 0 1 0-7 4.8 4.8 0 0 1 9.2-1A4 4 0 0 1 19 21Z"
        Sky.CLOUD -> CLOUD
        Sky.FOG -> "$HIGH_CLOUD M4 18.5h16M7 22h10"
        Sky.RAIN -> "$HIGH_CLOUD M8.5 18l-1 3.5M12.5 18l-1 3.5M16.5 18l-1 3.5"
        Sky.SNOW -> "$HIGH_CLOUD M8 19v.1M12 18.5v.1M16 19v.1M10 22v.1M14 22v.1"
        Sky.THUNDER -> "$HIGH_CLOUD M12.5 15.5l-2.5 4h4l-2.5 4"
    },
    color, modifier,
)

@Composable
fun SignDrawing(sign: Sign, color: Color, modifier: Modifier) = LineDrawing(
    when (sign) {
        Sign.ARIES -> "M12 21V9M12 9C12 5 10 3 7.5 3S4 5 4 7s1.5 3 3 3M12 9c0-4 2-6 4.5-6S20 5 20 7s-1.5 3-3 3"
        Sign.TAURUS -> "M17.5 15.5a5.5 5.5 0 1 1-11 0 5.5 5.5 0 1 1 11 0M4 3c1 5 4 7 8 7s7-2 8-7"
        Sign.GEMINI -> "M5 3c4 2.5 10 2.5 14 0M5 21c4-2.5 10-2.5 14 0M9 4.6v14.8M15 4.6v14.8"
        Sign.CANCER -> "M10 9a3 3 0 1 1-6 0 3 3 0 1 1 6 0M20 15a3 3 0 1 1-6 0 3 3 0 1 1 6 0M4 8.5C5.5 4.5 14 3 20.5 6.5M20 15.5C18.5 19.5 10 21 3.5 17.5"
        Sign.LEO -> "M9.5 14.5a2.8 2.8 0 1 1-5.6 0 2.8 2.8 0 1 1 5.6 0M8.8 12.8C7.5 10 6 7.5 8 5s7.5-2 8 1.5c.5 4-3 7.5-3 11 0 3 3.5 4 5.5 1.5"
        Sign.VIRGO -> "M3 5c2 0 2.5 1 2.5 3v10M5.5 8c0-3 5-4 5 0v10M10.5 8c0-3 5-4 5 0v9c0 2 2 4 4.5 4M15.5 10c3-3 6-1 5 2.5S17 19 13 21"
        Sign.LIBRA -> "M3 20.5h18M3 16h6c-2.5-1.5-4-3.5-4-6a7 7 0 0 1 14 0c0 2.5-1.5 4.5-4 6h6"
        Sign.SCORPIO -> "M3 5c2 0 2.5 1 2.5 3v10M5.5 8c0-3 5-4 5 0v10M10.5 8c0-3 5-4 5 0v9c0 2 1.5 3 5 3M18.5 17.5l2.5 2.5-2.5 2.5"
        Sign.SAGITTARIUS -> "M4 20L20 4M12.5 4H20v7.5M6 11l7 7"
        Sign.CAPRICORN -> "M3 5c2 0 3 1.5 3 4v7M6 9c0-5 6.5-6 6.5 0v7c0 3-1 5-4 6M12.5 16c0-4 7.5-4.5 7.5 0s-6.5 4-7.5 0"
        Sign.AQUARIUS -> "M3 10.5l4-4 3.5 4 4-4 3.5 4 3-3.5M3 17.5l4-4 3.5 4 4-4 3.5 4 3-3.5"
        Sign.PISCES -> "M6 3c4 5 4 13 0 18M18 3c-4 5-4 13 0 18M4 12h16"
    },
    color, modifier,
)

/** The moon as it looks tonight, seen from the north. [age]: 0 new, 0.5 full. */
@Composable
fun MoonDrawing(age: Double, line: Color, lit: Color, shade: Color, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f * 0.9f
        val c = center
        val waxing = age < 0.5
        // From +1 (new) through 0 (a quarter) to -1 (full): where the shadow's edge crosses the middle.
        val edge = cos(2 * PI * age).toFloat()
        val box = androidx.compose.ui.geometry.Rect(c.x - r, c.y - r, c.x + r, c.y + r)
        val half = abs(edge) * r
        val inner = androidx.compose.ui.geometry.Rect(c.x - half, c.y - r, c.x + half, c.y + r)
        val path = Path().apply {
            // The bright edge, top to bottom, then back up along the shadow.
            arcTo(box, -90f, if (waxing) 180f else -180f, forceMoveTo = true)
            val back = if ((edge > 0) == waxing) -180f else 180f
            if (half < 0.5f) lineTo(c.x, c.y - r) else arcTo(inner, 90f, back, forceMoveTo = false)
            close()
        }
        drawCircle(shade, r, c)
        drawPath(path, lit)
        drawCircle(line, r, c, style = Stroke(size.minDimension * 0.06f))
    }
}
