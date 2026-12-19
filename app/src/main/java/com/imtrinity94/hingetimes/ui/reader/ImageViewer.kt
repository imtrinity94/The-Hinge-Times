package com.imtrinity94.hingetimes.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.ui.layout.ContentScale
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

private const val MAX_ZOOM = 5f

/**
 * Full-screen picture viewer on black: the picture whole and in its own colours, pinch or double-tap to zoom,
 * + and − buttons, ‹ › to move through the story's pictures, and the caption underneath. Back closes it.
 */
@Composable
fun ImageViewer(pictures: List<Block.Image>, start: Int, onClose: () -> Unit) {
    var index by remember { mutableIntStateOf(start.coerceIn(0, pictures.lastIndex)) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    fun go(to: Int) {
        index = to.coerceIn(0, pictures.lastIndex)
        scale = 1f
        offset = Offset.Zero
    }
    fun zoomTo(s: Float) {
        scale = s.coerceIn(1f, MAX_ZOOM)
        if (scale == 1f) offset = Offset.Zero
    }
    val picture = pictures[index]

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            key(index) {
                AsyncImage(
                    model = picture.url,
                    contentDescription = picture.caption.ifBlank { "Picture ${index + 1} of ${pictures.size}" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                zoomTo(scale * zoom)
                                if (scale > 1f) offset += pan
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = { zoomTo(if (scale > 1f) 1f else 2.5f) })
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                )
            }

            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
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
                    Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (picture.caption.isNotBlank()) {
                        Text(
                            picture.caption, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 14.sp,
                            color = Color.White, textAlign = TextAlign.Center,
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

@Composable
private fun ViewerButton(symbol: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, fontFamily = Tinos, fontSize = 26.sp, color = Color.White)
    }
}
