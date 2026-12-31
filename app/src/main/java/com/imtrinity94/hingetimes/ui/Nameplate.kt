package com.imtrinity94.hingetimes.ui

import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.imtrinity94.hingetimes.R
import com.imtrinity94.hingetimes.ui.theme.Ink
import kotlin.math.ceil

/** The outline of a name in the masthead letters, measured at a size of [EM] pixels. */
private class Outline(name: String, val paint: Paint) {
    val box = Rect().also { paint.getTextBounds(name, 0, name.length, it) }
}

private const val EM = 1000f

/** Space above and below the letters, as a part of their size, so it shrinks and grows with them. */
private const val AIR = 0.14f

/**
 * A name in the masthead letters that is never cut off: it is drawn at [size], or smaller where there is less room.
 * It goes by the real outline of the letters, not the line the font reserves for them, so the space around it
 * follows its size. It is a drawing more than a text, so the phone's text size doesn't change it.
 */
@Composable
fun Nameplate(name: String, size: Dp, modifier: Modifier = Modifier, color: Color = Ink) {
    val context = LocalContext.current
    val outline = remember(name) {
        Outline(name, Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = ResourcesCompat.getFont(context, R.font.unifraktur)
            textSize = EM
        })
    }
    val box = outline.box
    Spacer(
        modifier
            .semantics { text = AnnotatedString(name) }
            .layout { measurable, c ->
                var em = size.toPx()
                if (c.maxWidth != Constraints.Infinity) em = minOf(em, (c.maxWidth - 2).coerceAtLeast(0) * EM / box.width())
                if (c.maxHeight != Constraints.Infinity) em = minOf(em, c.maxHeight / (box.height() / EM + 2 * AIR))
                val w = c.constrainWidthTo(ceil(box.width() * em / EM).toInt() + 2)
                val h = c.constrainHeightTo(ceil((box.height() / EM + 2 * AIR) * em).toInt())
                val p = measurable.measure(Constraints.fixed(w, h))
                layout(w, h) { p.place(0, 0) }
            }
            .drawBehind {
                val em = minOf(size.toPx(), (this.size.width - 2) * EM / box.width(), this.size.height / (box.height() / EM + 2 * AIR))
                if (em <= 0f) return@drawBehind
                val k = em / EM
                drawIntoCanvas {
                    val paint = Paint(outline.paint).apply { textSize = em; this.color = color.toArgb() }
                    it.nativeCanvas.drawText(
                        name, (this.size.width - box.width() * k) / 2f - box.left * k, (this.size.height - box.height() * k) / 2f - box.top * k, paint,
                    )
                }
            }
    )
}

private fun Constraints.constrainWidthTo(w: Int) = w.coerceIn(minWidth, maxWidth)
private fun Constraints.constrainHeightTo(h: Int) = h.coerceIn(minHeight, maxHeight)

/** The size of the paper's name on a front page that is [width] wide: about seven tenths of the page. */
fun nameSizeFor(width: Dp): Dp = (width * 0.72f / 7f).coerceAtMost(84.dp)
