package com.imtrinity94.hingetimes.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.imtrinity94.hingetimes.ui.Nameplate
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.Masthead
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.ui.theme.Tinos
import com.imtrinity94.hingetimes.ui.theme.toneMatrix
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateFormat = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH)

/**
 * Draws one printed page. With a null spec it draws the end-of-edition page when [endNote] is given,
 * otherwise a blank sheet (the empty right-hand page after an odd end page).
 */
@Composable
fun NewsPage(
    page: PaperPage?,
    m: PageMetrics,
    totalPages: Int,
    endNote: String? = null,
    starred: Boolean = false,
    areas: PageAreas = remember { PageAreas() },
    back: BackContent? = null,
) {
    val d = LocalDensity.current
    val pal = LocalPalette.current
    val ink = pal.ink
    val pageW = with(d) { m.pageW.toDp() }
    val pageH = with(d) { m.pageH.toDp() }
    Box(Modifier.size(pageW, pageH).background(pal.paper)) {
        if (page == null) {
            if (endNote != null) EndPage(totalPages, endNote)
            return@Box
        }
        val spec = page as? PageSpec
        if (spec == null) {
            SpecialPage(page, m, areas, back)
            return@Box
        }
        val padX = with(d) { m.padX.toDp() }
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = padX, end = padX, top = with(d) { m.padTop.toDp() }, bottom = with(d) { m.padBottom.toDp() })
        ) {
            // Top strip: source and date, over a heavy rule.
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(with(d) { m.stripH.toDp() })
                    .drawBehind { drawRect(ink, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx())) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    spec.article.source.uppercase(), fontFamily = Tinos, fontWeight = FontWeight.Bold,
                    fontSize = 11.sp, letterSpacing = 1.4.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val date = if (spec.article.dateMillis > 0) dateFormat.format(Date(spec.article.dateMillis)).uppercase() else ""
                Text(date, fontFamily = Tinos, fontSize = 11.sp, letterSpacing = 1.4.sp, color = Ink)
                // Tap the scissors for a cutting, or the star to keep the story (the reader handles the taps).
                Scissors(pal.inkSoft, Modifier.padding(start = 14.dp).size(17.dp))
                Text(
                    if (starred) "\u2605" else "\u2606", fontFamily = Tinos, fontSize = 16.sp,
                    color = if (starred) Ink else InkSoft, modifier = Modifier.padding(start = 22.dp),
                )
            }
            Spacer(Modifier.height(with(d) { m.stripGap.toDp() }))

            Column(
                Modifier.fillMaxWidth().height(with(d) { m.contentH.toDp() }).clipToBounds(),
                verticalArrangement = Arrangement.spacedBy(with(d) { m.gap.toDp() }),
            ) {
                spec.pieces.forEach { piece ->
                    val h = with(d) { piece.height.toDp() }
                    when (piece) {
                        is TextPiece -> TextSlice(piece, m, Modifier.fillMaxWidth().height(h))
                        is RulePiece -> Box(
                            Modifier.fillMaxWidth().height(h).drawBehind {
                                drawRect(ink, Offset(0f, size.height / 2f), Size(size.width, 1.dp.toPx()))
                            }
                        )
                        is ImagePiece -> Picture(piece, m, Modifier.fillMaxWidth().height(h))
                        is DropCapPiece -> Canvas(Modifier.fillMaxWidth().height(h)) {
                            // The letter stands on the third line.
                            drawText(piece.cap, topLeft = Offset(0f, piece.beside.getLineBaseline(DropCapPiece.LINES - 1) - piece.cap.firstBaseline))
                            clipRect(bottom = piece.besideH) { drawText(piece.beside, topLeft = Offset(piece.indent, 0f)) }
                            if (piece.rest != null && piece.restH > 0f) {
                                clipRect(top = piece.besideH, bottom = piece.height) { drawText(piece.rest, topLeft = Offset(0f, piece.besideH)) }
                            }
                        }
                        is PullQuotePiece -> Canvas(Modifier.fillMaxWidth().height(h)) {
                            drawRect(ink, size = Size(size.width, 3.dp.toPx()))
                            drawRect(ink, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx()))
                            drawText(piece.layout, topLeft = Offset((size.width - piece.layout.size.width) / 2f, piece.pad))
                        }
                    }
                }
            }

            Spacer(Modifier.height(with(d) { m.stripGap.toDp() }))
            // Footer: source and folio.
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(with(d) { m.footerH.toDp() })
                    .drawBehind { drawRect(ink, Offset.Zero, Size(size.width, 1.dp.toPx())) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (spec.continues) "Continued overleaf ›" else spec.article.source,
                    fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 11.sp, color = pal.inkSoft,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                Text("— ${spec.number} —", fontFamily = Tinos, fontSize = 11.sp, color = pal.inkSoft)
            }
        }
    }
}

@Composable
private fun TextSlice(p: TextPiece, m: PageMetrics, modifier: Modifier) {
    val pal = LocalPalette.current
    val ink = pal.ink
    val codeBg = pal.codeBg
    Canvas(modifier) {
        val pad = if (p.boxed) m.boxPad else 0f
        if (p.boxed) {
            drawRect(codeBg)
            drawRect(ink, size = Size(3.dp.toPx(), size.height))
        }
        clipRect(top = pad, bottom = size.height - pad) {
            drawText(p.layout, topLeft = Offset(pad, pad - p.startY))
        }
    }
}

@Composable
private fun Picture(p: ImagePiece, m: PageMetrics, modifier: Modifier) {
    val d = LocalDensity.current
    val pal = LocalPalette.current
    val matrix = toneMatrix(p.tone, pal.theme)
    Column(modifier) {
        AsyncImage(
            model = p.url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = matrix?.let { ColorFilter.colorMatrix(it) },
            modifier = Modifier.fillMaxWidth().height(with(d) { p.imageH.toDp() }),
        )
        val cap = p.caption
        if (cap != null) {
            Spacer(Modifier.height(with(d) { m.captionGap.toDp() }))
            Canvas(Modifier.fillMaxWidth().height(with(d) { cap.size.height.toDp() })) {
                drawText(cap)
            }
        }
    }
}

@Composable
private fun EndPage(totalPages: Int, note: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Nameplate("The Hinge Times", 32.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            note,
            fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = InkSoft,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "$totalPages pages · tap Update for new stories",
            fontFamily = Tinos, fontSize = 13.sp, color = InkSoft, textAlign = TextAlign.Center,
        )
    }
}

/** A pair of scissors, open, drawn in lines. */
@Composable
internal fun Scissors(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val u = size.width / 24f
        val line = 1.7f * u
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        drawCircle(color, 3f * u, p(6f, 6f), style = Stroke(line))
        drawCircle(color, 3f * u, p(6f, 18f), style = Stroke(line))
        drawLine(color, p(8.2f, 7.9f), p(21f, 19f), line, StrokeCap.Round)
        drawLine(color, p(8.2f, 16.1f), p(21f, 5f), line, StrokeCap.Round)
    }
}
