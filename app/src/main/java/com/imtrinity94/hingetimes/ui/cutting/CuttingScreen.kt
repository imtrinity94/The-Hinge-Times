package com.imtrinity94.hingetimes.ui.cutting

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.ui.theme.BodyFont
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.ui.theme.Tinos
import com.imtrinity94.hingetimes.ui.theme.familyFor
import com.imtrinity94.hingetimes.ui.theme.opticalScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Cuts a few lines out of a story to share as a picture. First choose the paragraphs, then look at the cutting,
 * mark a sentence if wanted, and share. [near] is some text from the open page, so the list starts there.
 */
@Composable
fun CuttingScreen(article: Article, near: String?, font: BodyFont, today: LocalDate, onClose: () -> Unit) {
    val paragraphs = remember(article) { cuttable(article) }
    var chosen by remember(article) { mutableStateOf(IntRange.EMPTY) }
    var looking by remember(article) { mutableStateOf(false) }
    var mark by remember(article) { mutableStateOf<Highlight?>(null) }
    BackHandler { if (looking) looking = false else onClose() }

    fun choose(i: Int) {
        mark = null
        chosen = when {
            chosen.isEmpty() -> i..i
            // Tapping an end takes it off again; tapping a neighbour adds it; anything else starts over.
            chosen.first == chosen.last && i == chosen.first -> IntRange.EMPTY
            i == chosen.first -> i + 1..chosen.last
            i == chosen.last -> chosen.first..i - 1
            i in chosen -> i..i
            chosen.last - chosen.first + 1 < MOST_PARAGRAPHS && i == chosen.first - 1 -> i..chosen.last
            chosen.last - chosen.first + 1 < MOST_PARAGRAPHS && i == chosen.last + 1 -> chosen.first..i
            else -> i..i
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Action(if (looking) "‹ Choose again" else "‹ Back to the paper", true) { if (looking) looking = false else onClose() }
            Spacer(Modifier.weight(1f))
            if (!looking) Action("Make the cutting ›", !chosen.isEmpty()) { looking = true }
        }
        HorizontalDivider(color = Ink, thickness = 1.dp)
        if (looking && !chosen.isEmpty()) {
            Look(article, paragraphs.slice(chosen), mark, { mark = it }, font, today)
        } else {
            val start = remember(paragraphs, near) { near?.let { n -> paragraphs.indexOfFirst { it.contains(n) } }?.coerceAtLeast(0) ?: 0 }
            Text(
                if (paragraphs.isEmpty()) "There is no text to cut out of this story." else "Tap a paragraph to cut it out. Tap the one above or below to add it, up to three.",
                fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = InkSoft, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            val pal = LocalPalette.current
            val k = opticalScale(font)
            LazyColumn(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().weight(1f).align(Alignment.CenterHorizontally),
                state = rememberLazyListState(start), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
            ) {
                itemsIndexed(paragraphs) { i, p ->
                    val on = i in chosen
                    Text(
                        p, fontFamily = familyFor(font), fontSize = (16.5f * k).sp, lineHeight = (24f * k).sp, color = Ink,
                        modifier = Modifier.fillMaxWidth().toggleable(value = on, onValueChange = { choose(i) })
                            .drawBehind {
                                if (on) {
                                    drawRect(pal.codeBg)
                                    drawRect(pal.ink, size = Size(3.dp.toPx(), size.height))
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Look(article: Article, paragraphs: List<String>, mark: Highlight?, onMark: (Highlight?) -> Unit, font: BodyFont, today: LocalDate) {
    val tm = rememberTextMeasurer(cacheSize = 0)
    val cutting = remember(tm, article, paragraphs, mark, font, today) { Cutting(tm, article, paragraphs, mark, font, today) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Tap a sentence to highlight it.", fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = InkSoft,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        BoxWithConstraints(Modifier.weight(1f).widthIn(max = 520.dp).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            val zoom = with(LocalDensity.current) { minOf(maxWidth, 520.dp).toPx() } / cutting.width
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                Canvas(
                    Modifier.size(with(LocalDensity.current) { (cutting.width * zoom).toDp() }, with(LocalDensity.current) { (cutting.height * zoom).toDp() })
                        .semantics { contentDescription = "The cutting: ${article.title}. ${paragraphs.joinToString(" ")}" }
                        .pointerInput(cutting, zoom) {
                            detectTapGestures { at ->
                                val (i, letter) = cutting.letterAt(Offset(at.x / zoom, at.y / zoom)) ?: return@detectTapGestures
                                val next = Highlight(i, sentenceAt(paragraphs[i], letter))
                                onMark(if (next == mark) null else next)
                            }
                        }
                ) { scale(zoom, Offset.Zero) { cutting.draw(this) } }
            }
        }
        Box(
            Modifier.padding(vertical = 12.dp).widthIn(max = 520.dp).fillMaxWidth().background(Ink),
            contentAlignment = Alignment.Center,
        ) {
            TextButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val image = withContext(Dispatchers.Default) { cutting.picture() }
                            shareCutting(context, image, article)
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Toast.makeText(context, "Couldn’t share the cutting", Toast.LENGTH_SHORT).show()
                        } finally {
                            busy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("SHARE", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 1.4.sp, color = LocalPalette.current.paper) }
        }
    }
}

@Composable
private fun Action(label: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled, contentPadding = PaddingValues(horizontal = 10.dp), modifier = Modifier.heightIn(min = 48.dp)) {
        Text(label, fontFamily = Tinos, fontSize = 15.sp, color = if (enabled) Ink else InkSoft, maxLines = 1, softWrap = false)
    }
}
