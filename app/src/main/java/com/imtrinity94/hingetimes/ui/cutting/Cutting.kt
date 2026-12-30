package com.imtrinity94.hingetimes.ui.cutting

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.Block
import com.imtrinity94.hingetimes.ui.theme.BodyFont
import com.imtrinity94.hingetimes.ui.theme.Masthead
import com.imtrinity94.hingetimes.ui.theme.PaperTheme
import com.imtrinity94.hingetimes.ui.theme.Tinos
import com.imtrinity94.hingetimes.ui.theme.familyFor
import com.imtrinity94.hingetimes.ui.theme.opticalScale
import com.imtrinity94.hingetimes.ui.theme.paletteFor
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.Random

/** At most this many paragraphs, so a cutting stays a quotation and not a copy of the story. */
const val MOST_PARAGRAPHS = 3

/** The paragraphs of a story that can be cut out. */
fun cuttable(a: Article): List<String> = a.blocks.mapNotNull {
    when (it) {
        is Block.Para -> it.text
        is Block.Bullet -> it.text
        else -> null
    }?.trim()?.takeIf(String::isNotEmpty)
}

private val sentenceEnd = Regex("(?<=[.!?\u201d\u2019\"])\\s+(?=[\\p{Lu}\u201c\u2018\"])")

/** Start and end of the sentence at [offset] in [text]. */
fun sentenceAt(text: String, offset: Int): IntRange {
    var start = 0
    for (m in sentenceEnd.findAll(text)) {
        if (offset < m.range.first) return start until m.range.first
        start = m.range.last + 1
    }
    return start until text.length
}

/** A sentence marked with the highlighter: which of the chosen paragraphs, and where in it. */
data class Highlight(val paragraph: Int, val range: IntRange)

/**
 * A piece torn out of the paper, measured once at a fixed size so the preview and the shared picture are the same.
 * Always on cream paper, whatever paper the reader uses.
 */
class Cutting(tm: TextMeasurer, a: Article, private val paragraphs: List<String>, private val mark: Highlight?, font: BodyFont, today: LocalDate) {
    private val pal = paletteFor(PaperTheme.SEPIA)
    private val family = familyFor(font)
    private val k = opticalScale(font)
    private val seed = a.id.hashCode().toLong()

    private fun measure(tm: TextMeasurer, text: androidx.compose.ui.text.AnnotatedString, style: TextStyle, width: Float = TEXT_W, lines: Int = Int.MAX_VALUE) =
        tm.measure(text, style, overflow = TextOverflow.Ellipsis, maxLines = lines, constraints = Constraints(maxWidth = width.toInt()), density = Density(1f))

    private fun plain(s: String) = androidx.compose.ui.text.AnnotatedString(s)

    private val source = measure(tm, plain(a.source.uppercase()), TextStyle(fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 29.sp, letterSpacing = 3.6.sp, color = pal.ink), lines = 1)
    private val title = measure(tm, plain(a.title), TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = (66 * k).sp, lineHeight = (74 * k).sp, color = pal.ink), lines = 5)
    private val body = paragraphs.mapIndexed { i, p ->
        val text = buildAnnotatedString {
            append(p)
            if (mark != null && mark.paragraph == i && !mark.range.isEmpty()) {
                addStyle(SpanStyle(background = Color(0xFFE6CF97)), mark.range.first, (mark.range.last + 1).coerceAtMost(p.length))
            }
        }
        measure(
            tm, text,
            TextStyle(
                fontFamily = family, fontSize = (39 * k).sp, lineHeight = (55 * k).sp, color = pal.ink,
                textAlign = TextAlign.Justify, hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph,
            ),
            lines = 14,
        )
    }
    private val name = measure(tm, plain("The Hinge Times"), TextStyle(fontFamily = Masthead, fontSize = 48.sp, color = pal.ink), lines = 1)
    private val date = measure(
        tm, plain(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH).format(today)),
        TextStyle(fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 31.sp, color = pal.inkSoft), lines = 1,
    )

    private val tops = mutableListOf<Float>()
    private val footTop: Float
    private val paperH: Float

    init {
        var y = PAD + source.size.height + 18f + title.size.height + 26f
        body.forEach { tops += y; y += it.size.height + 26f }
        footTop = y + 6f
        paperH = footTop + 24f + maxOf(name.size.height, date.size.height) + PAD * 0.7f
    }

    val width: Float get() = WIDTH
    val height: Float get() = paperH + 2 * MARGIN

    /** The chosen paragraph and the letter under a point in the picture, or null outside the text. */
    fun letterAt(at: Offset): Pair<Int, Int>? {
        // Undo the slight turn of the paper.
        val rad = Math.toRadians(-TILT.toDouble())
        val dx = at.x - WIDTH / 2
        val dy = at.y - height / 2
        val x = (dx * Math.cos(rad) - dy * Math.sin(rad)).toFloat() + WIDTH / 2 - MARGIN - PAD
        val y = (dx * Math.sin(rad) + dy * Math.cos(rad)).toFloat() + height / 2 - MARGIN
        val i = body.indices.firstOrNull { y >= tops[it] - 13f && y <= tops[it] + body[it].size.height + 13f } ?: return null
        return i to body[i].getOffsetForPosition(Offset(x, y - tops[i]))
    }

    private fun tornEdge(): Path {
        val rnd = Random(seed)
        val w = WIDTH - 2 * MARGIN
        fun jag() = (rnd.nextFloat() - 0.5f) * 13f
        return Path().apply {
            moveTo(jag(), jag())
            var x = 0f
            while (x < w - 40f) { x += 14f + rnd.nextFloat() * 24f; lineTo(x, jag()) }
            lineTo(w + jag(), jag())
            var y = 0f
            while (y < paperH - 40f) { y += 14f + rnd.nextFloat() * 24f; lineTo(w + jag(), y) }
            lineTo(w + jag(), paperH + jag())
            while (x > 40f) { x -= 14f + rnd.nextFloat() * 24f; lineTo(x, paperH + jag()) }
            lineTo(jag(), paperH + jag())
            while (y > 40f) { y -= 14f + rnd.nextFloat() * 24f; lineTo(jag(), y) }
            close()
        }
    }

    fun draw(scope: DrawScope) = with(scope) {
        drawRect(Color(0xFF6F7A71), size = Size(WIDTH, height))
        rotate(TILT, Offset(WIDTH / 2, this@Cutting.height / 2)) {
            translate(MARGIN, MARGIN) {
                val edge = tornEdge()
                for (i in 6 downTo 1) translate(i * 1.5f, i * 4f) { drawPath(edge, Color.Black.copy(alpha = 0.045f)) }
                drawPath(edge, pal.paper)
                fun text(t: TextLayoutResult, x: Float, y: Float) = drawText(t, topLeft = Offset(x, y))
                text(source, PAD, PAD)
                text(title, PAD, PAD + source.size.height + 18f)
                body.forEachIndexed { i, t -> text(t, PAD, tops[i]) }
                drawRect(pal.ink, Offset(PAD, footTop), Size(TEXT_W, 2.5f))
                text(name, PAD, footTop + 24f)
                text(date, PAD + TEXT_W - date.size.width, footTop + 24f + (name.size.height - date.size.height) / 2f)
            }
        }
    }

    fun picture(): ImageBitmap {
        val image = ImageBitmap(WIDTH.toInt(), height.toInt())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(WIDTH, height.toInt().toFloat())) { draw(this) }
        return image
    }

    companion object {
        private const val WIDTH = 1080f
        private const val MARGIN = 84f
        private const val PAD = 66f
        private const val TEXT_W = WIDTH - 2 * MARGIN - 2 * PAD
        private const val TILT = -1.6f
    }
}

/** Writes the picture and opens Android's share menu with it, and with the story's address as text. */
fun shareCutting(context: Context, image: ImageBitmap, a: Article) {
    val dir = File(context.cacheDir, "cuttings").apply { mkdirs() }
    // Older cuttings have been handed over by now.
    dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 60 * 60 * 1000L }?.forEach { it.delete() }
    val file = File(dir, "cutting-${System.currentTimeMillis()}.png")
    file.outputStream().use { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "com.imtrinity94.hingetimes.cuttings", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, listOf(a.title, a.link).filter { it.isNotBlank() }.joinToString("\n"))
        clipData = ClipData.newRawUri(a.title, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Share the cutting"))
}
