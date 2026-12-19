package com.imtrinity94.hingetimes.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.imtrinity94.hingetimes.data.Block
import com.imtrinity94.hingetimes.ui.theme.Tinos
import kotlin.math.abs
import kotlin.math.max

private const val MAX_ZOOM = 5f

/**
 * Full-screen picture viewer on black: the picture whole and in its own colours. Swipe left or right (or use
 * ‹ ›) to move through the story's pictures, pinch or double-tap to zoom, + and − buttons, caption underneath.
 * Back closes it. The controls are kept clear of the status bar, navigation bar and camera cut-out.
 */
@Composable
fun ImageViewer(pictures: List<Block.Image>, start: Int, onClose: () -> Unit) {
    var index by remember { mutableIntStateOf(start.coerceIn(0, pictures.lastIndex)) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var swipeX by remember { mutableFloatStateOf(0f) }
    fun go(to: Int) {
        index = to.coerceIn(0, pictures.lastIndex)
        scale = 1f
        offset = Offset.Zero
        swipeX = 0f
    }
    fun zoomTo(s: Float) {
        scale = s.coerceIn(1f, MAX_ZOOM)
        if (scale == 1f) offset = Offset.Zero
    }
    val picture = pictures[index]

    // The app's safe area in screen pixels, read from the app window (a dialog window doesn't always get insets).
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val appView = LocalView.current.rootView
    val appPos = IntArray(2).also { appView.getLocationOnScreen(it) }
    val insets = WindowInsets.safeDrawing
    val safeLeft = appPos[0] + insets.getLeft(density, direction)
    val safeTop = appPos[1] + insets.getTop(density)
    val safeRight = appPos[0] + appView.width - insets.getRight(density, direction)
    val safeBottom = appPos[1] + appView.height - insets.getBottom(density)
    // Padding needed inside the viewer so its controls sit within that safe area, wherever the dialog window lands.
    var pad by remember { mutableStateOf(listOf(0, 0, 0, 0)) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onGloballyPositioned { c ->
                    val p = c.positionOnScreen()
                    val l = p.x.toInt()
                    val t = p.y.toInt()
                    val r = l + c.size.width
                    val b = t + c.size.height
                    val next = listOf(max(0, safeLeft - l), max(0, safeTop - t), max(0, r - safeRight), max(0, b - safeBottom))
                    if (next != pad) pad = next
                },
        ) {
            key(index) {
                AsyncImage(
                    model = picture.url,
                    contentDescription = picture.caption.ifBlank { "Picture ${index + 1} of ${pictures.size}" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            val threshold = 64.dp.toPx()
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var pinched = false
                                var dx = 0f
                                do {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } > 1) pinched = true
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    if (pinched || scale > 1f) {
                                        zoomTo(scale * zoom)
                                        if (scale > 1f) {
                                            // Keep the zoomed picture from being dragged off the screen.
                                            val maxX = size.width * (scale - 1f) / 2f
                                            val maxY = size.height * (scale - 1f) / 2f
                                            val o = offset + pan
                                            offset = Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
                                        }
                                    } else if (pictures.size > 1) {
                                        // Not zoomed: one finger sideways moves to the next or previous picture.
                                        dx += pan.x
                                        swipeX = dx
                                    }
                                    if (zoom != 1f || pan != Offset.Zero) {
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                                if (!pinched && scale == 1f && abs(dx) > threshold) {
                                    if (dx < 0 && index < pictures.lastIndex) go(index + 1)
                                    else if (dx > 0 && index > 0) go(index - 1)
                                }
                                swipeX = 0f
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = { zoomTo(if (scale > 1f) 1f else 2.5f) })
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x + swipeX
                            translationY = offset.y
                        },
                )
            }

            val padding = with(density) {
                Modifier.padding(start = pad[0].toDp(), top = pad[1].toDp(), end = pad[2].toDp(), bottom = pad[3].toDp())
            }
            Column(Modifier.fillMaxSize().then(padding)) {
                // Top bar: counter and close.
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (pictures.size > 1) "${index + 1} / ${pictures.size}" else "",
                        fontFamily = Tinos, fontSize = 15.sp, color = Color.White,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                    )
                    ViewerButton("✕", "Close", onClose)
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (index > 0) {
                        Box(Modifier.align(Alignment.CenterStart).padding(8.dp)) { ViewerButton("‹", "Previous picture") { go(index - 1) } }
                    }
                    if (index < pictures.lastIndex) {
                        Box(Modifier.align(Alignment.CenterEnd).padding(8.dp)) { ViewerButton("›", "Next picture") { go(index + 1) } }
                    }
                }
                // Bottom: caption and zoom controls.
                Column(
                    Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (picture.caption.isNotBlank()) {
                        Text(
                            picture.caption, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 14.sp,
                            color = Color.White, textAlign = TextAlign.Center, maxLines = 4,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        ViewerButton("−", "Zoom out") { zoomTo(scale / 1.5f) }
                        Text("${(scale * 100).toInt()}%", fontFamily = Tinos, fontSize = 14.sp, color = Color.White)
                        ViewerButton("+", "Zoom in") { zoomTo(scale * 1.5f) }
                    }
                }
            }
        }
    }
}

/** Round button that stays visible on any picture: dark fill, light outline, white symbol. */
@Composable
private fun ViewerButton(symbol: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.6f))
            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, fontFamily = Tinos, fontSize = 26.sp, color = Color.White)
    }
}
