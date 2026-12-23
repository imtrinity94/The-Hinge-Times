package com.imtrinity94.hingetimes.ui.reader

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.setFrom
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.hypot

private data class Turn(val base: Int, val cornerY: Float)

/**
 * A book of pages with a paper page turn.
 *
 * Each visible page is composed off screen and recorded into a [GraphicsLayer]; the canvas then
 * draws those layers, clipped and reflected across the fold line, so the turning sheet shows its
 * front, its back (the next left-hand page in a spread) and the page underneath.
 *
 * spread = true: two pages side by side with the fold at the hinge (unfolded foldable).
 * spread = false: one page, turned over its left edge (cover screen or normal phone).
 */
@Composable
fun BookView(
    pageCount: Int,
    spread: Boolean,
    page: Int,
    onPageChange: (Int) -> Unit,
    reduceMotion: Boolean,
    /** A long press on page [Int] at a point in that page's coordinates. */
    onLongPress: (Int, Offset) -> Unit,
    modifier: Modifier = Modifier,
    paper: Color = Color.White,
    /** A tap on page [Int] at a point in that page's coordinates. Return true if it was used (the star), so the page does not turn. */
    onTap: (Int, Offset) -> Boolean = { _, _ -> false },
    content: @Composable (Int) -> Unit,
) {
    BoxWithConstraints(modifier) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val step = if (spread) 2 else 1
        val pageW = if (spread) w / 2f else w
        val hinge = if (spread) w / 2f else 0f
        val lastPos = when {
            pageCount <= 0 -> 0
            spread -> (pageCount - 1) - (pageCount - 1) % 2
            else -> pageCount - 1
        }
        val requested = (if (spread) page - page % 2 else page).coerceIn(0, lastPos)
        // Read through this inside gestures, so a re-paginated edition never leaves a gesture with a stale page count.
        val lastPosState = rememberUpdatedState(lastPos)
        val onTapState = rememberUpdatedState(onTap)
        val onLongPressState = rememberUpdatedState(onLongPress)
        val haptics = LocalHapticFeedback.current

        var localPos by remember { mutableIntStateOf(requested) }
        var turn by remember { mutableStateOf<Turn?>(null) }
        var dragCorner by remember { mutableStateOf<Offset?>(null) }
        val corner = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
        val scope = rememberCoroutineScope()
        val layers = remember { HashMap<Int, GraphicsLayer>() }

        LaunchedEffect(requested) {
            if (turn == null) localPos = requested
        }

        fun clampCorner(p: Offset, cy: Float): Offset {
            var c = p
            val spine = Offset(hinge, cy)
            val v = c - spine
            val d = v.getDistance()
            if (d > pageW) c = spine + v / d * pageW
            val spine2 = Offset(hinge, h - cy)
            val v2 = c - spine2
            val d2 = v2.getDistance()
            val max2 = hypot(pageW, h)
            if (d2 > max2) c = spine2 + v2 / d2 * max2
            return c
        }

        fun flat(cy: Float) = Offset(hinge + pageW, cy)
        fun turned(cy: Float) = Offset(hinge - pageW, cy)

        fun settle(t: Turn, from: Offset, to: Offset, newPos: Int) {
            scope.launch {
                try {
                    corner.snapTo(from)
                    dragCorner = null
                    if (reduceMotion) corner.snapTo(to)
                    else corner.animateTo(to, tween(durationMillis = 460, easing = FastOutSlowInEasing))
                    val changed = newPos != localPos
                    localPos = newPos
                    turn = null
                    if (changed) onPageChange(newPos)
                } catch (e: CancellationException) {
                    // Never leave a half-turned sheet behind: it would block every later tap and swipe.
                    dragCorner = null
                    turn = null
                    throw e
                }
            }
        }

        /** Starts and finishes a full turn, as for a tap. */
        fun turnBy(forward: Boolean, cy: Float) {
            if (turn != null) return
            val base = if (forward) localPos else localPos - step
            if (base < 0 || (forward && localPos + step > lastPosState.value)) return
            val t = Turn(base, cy)
            turn = t
            if (forward) settle(t, flat(cy), turned(cy), base + step)
            else settle(t, turned(cy), flat(cy), base)
        }

        // Pages that need to exist right now.
        val t = turn
        val needed = if (t == null) {
            if (spread) listOf(localPos, localPos + 1) else listOf(localPos)
        } else {
            if (spread) listOf(t.base, t.base + 1, t.base + 2, t.base + 3) else listOf(t.base, t.base + 1)
        }

        val density = LocalDensity.current
        val pageWdp = with(density) { pageW.toDp() }
        val pageHdp = with(density) { h.toDp() }

        for (idx in needed) {
            key(idx) {
                val layer = rememberGraphicsLayer()
                layers[idx] = layer
                DisposableEffect(idx) { onDispose { layers.remove(idx) } }
                Box(
                    Modifier
                        .size(pageWdp, pageHdp)
                        .drawWithContent { layer.record { this@drawWithContent.drawContent() } }
                ) { content(idx) }
            }
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = "Newspaper, page ${localPos + 1} of $pageCount"
                    customActions = listOf(
                        CustomAccessibilityAction("Next page") { turnBy(true, h); true },
                        CustomAccessibilityAction("Previous page") { turnBy(false, h); true },
                    )
                }
                .pointerInput(spread, w, h, reduceMotion) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        if (turn != null) return@awaitEachGesture
                        val slop = viewConfiguration.touchSlop
                        val outcome = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            var r = 0
                            while (r == 0) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id }
                                r = when {
                                    ch == null || !ch.pressed -> 1
                                    (ch.position - down.position).getDistance() > slop -> 2
                                    else -> 0
                                }
                            }
                            r
                        }
                        val cy = if (down.position.y > h / 2f) h else 0f
                        val onRight = spread && down.position.x >= hinge
                        val idx = if (onRight) localPos + 1 else localPos
                        val local = Offset(down.position.x - (if (onRight) hinge else 0f), down.position.y)
                        when (outcome) {
                            null -> {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPressState.value(idx, local)
                                do {
                                    val ev = awaitPointerEvent()
                                    ev.changes.forEach { it.consume() }
                                } while (ev.changes.any { it.pressed })
                            }
                            1 -> {
                                if (!onTapState.value(idx, local)) {
                                    val forward = if (spread) down.position.x >= hinge else down.position.x >= w / 2f
                                    turnBy(forward, cy)
                                }
                            }
                            else -> {
                                // Drag: the corner follows the finger.
                                var moved = down.position
                                val ev0 = currentEvent.changes.firstOrNull { it.id == down.id }
                                if (ev0 != null) moved = ev0.position
                                val forward = moved.x - down.position.x < 0
                                val base = if (forward) localPos else localPos - step
                                val valid = base >= 0 && !(forward && localPos + step > lastPosState.value)
                                if (!valid) {
                                    do {
                                        val ev = awaitPointerEvent()
                                    } while (ev.changes.any { it.pressed })
                                    return@awaitEachGesture
                                }
                                var settled = false
                                try {
                                    val start = if (forward) flat(cy) else turned(cy)
                                    val tr = Turn(base, cy)
                                    turn = tr
                                    val tracker = VelocityTracker()
                                    tracker.addPosition(down.uptimeMillis, down.position)
                                    dragCorner = clampCorner(start + (moved - down.position), cy)
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        tracker.addPosition(ch.uptimeMillis, ch.position)
                                        if (!ch.pressed) break
                                        dragCorner = clampCorner(start + (ch.position - down.position), cy)
                                        ch.consume()
                                    }
                                    val c = dragCorner ?: start
                                    val vx = tracker.calculateVelocity().x
                                    if (forward) {
                                        val commit = c.x < hinge || vx < -1200f
                                        settle(tr, c, if (commit) turned(cy) else flat(cy), if (commit) base + step else localPos)
                                    } else {
                                        val commit = c.x > hinge || vx > 1200f
                                        settle(tr, c, if (commit) flat(cy) else turned(cy), if (commit) base else localPos)
                                    }
                                    settled = true
                                } finally {
                                    // The gesture was cut short (for example, the edition re-paginated mid-drag).
                                    if (!settled) { dragCorner = null; turn = null }
                                }
                            }
                        }
                    }
                }
        ) {
            fun DrawScope.pageAt(idx: Int, left: Float) {
                val l = layers[idx]
                translate(left, 0f) {
                    if (l != null) drawLayer(l) else drawRect(paper, size = Size(pageW, h))
                }
            }

            fun DrawScope.hingeShadow() {
                if (!spread) return
                val sw = 22.dp.toPx()
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.07f), Color.Transparent),
                        startX = hinge - sw, endX = hinge + sw,
                    ),
                    topLeft = Offset(hinge - sw, 0f), size = Size(2 * sw, h),
                )
            }

            val tt = turn
            if (tt == null) {
                pageAt(localPos, 0f)
                if (spread) pageAt(localPos + 1, hinge)
                hingeShadow()
                return@Canvas
            }

            val b = tt.base
            val cy = tt.cornerY
            val c = dragCorner ?: corner.value
            val o = flat(cy)
            val diff = o - c
            val len = diff.getDistance()
            val frontIdx = if (spread) b + 1 else b

            // Underneath: the left page that stays put, and the page the turn uncovers.
            if (spread) pageAt(b, 0f)
            pageAt(if (spread) b + 3 else b + 1, hinge)

            if (len < 1f) {
                pageAt(frontIdx, hinge)
                hingeShadow()
                return@Canvas
            }

            val n = diff / len
            val mid = (o + c) / 2f
            val sheet = listOf(Offset(hinge, 0f), Offset(hinge + pageW, 0f), Offset(hinge + pageW, h), Offset(hinge, h))
            val frontPoly = clipHalf(sheet, mid, n, keepPositive = false)
            val liftedPoly = clipHalf(sheet, mid, n, keepPositive = true)
            val backPoly = liftedPoly.map { reflect(it, mid, n) }
            val lift = (len / (2f * pageW)).coerceIn(0f, 1f)
            val shadowW = 36.dp.toPx() * (0.4f + lift)

            // Front of the turning sheet, still flat on the near side of the fold.
            if (frontPoly.size >= 3) clipPath(polyPath(frontPoly)) { pageAt(frontIdx, hinge) }

            // Shadow the lifted sheet casts on the uncovered page.
            if (liftedPoly.size >= 3) clipPath(polyPath(liftedPoly)) {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Black.copy(alpha = 0.30f * (1f - lift * 0.5f)), Color.Transparent),
                        start = mid, end = mid + n * shadowW,
                    )
                )
            }
            hingeShadow()

            // Back of the sheet, reflected across the fold line.
            if (backPoly.size >= 3) {
                val backPath = polyPath(backPoly)
                translate(-n.x * 3.dp.toPx(), -n.y * 3.dp.toPx()) {
                    drawPath(backPath, Color.Black.copy(alpha = 0.10f))
                }
                val k = 2f * (mid.x * n.x + mid.y * n.y)
                val am = android.graphics.Matrix()
                am.setValues(
                    floatArrayOf(
                        1f - 2f * n.x * n.x, -2f * n.x * n.y, k * n.x,
                        -2f * n.x * n.y, 1f - 2f * n.y * n.y, k * n.y,
                        0f, 0f, 1f,
                    )
                )
                am.preTranslate(hinge + pageW, 0f)
                am.preScale(-1f, 1f)
                val cm = Matrix().apply { setFrom(am) }
                clipPath(backPath) {
                    withTransform({ transform(cm) }) {
                        if (spread) {
                            pageAt(b + 2, 0f)
                        } else {
                            // Single page: plain paper with the front showing faintly through.
                            pageAt(frontIdx, 0f)
                            drawRect(paper.copy(alpha = 0.9f), size = Size(pageW, h))
                        }
                    }
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Black.copy(alpha = 0.12f), Color.Transparent),
                            start = mid, end = mid - n * shadowW,
                        )
                    )
                }
            }
        }
    }
}

private fun dot(a: Offset, b: Offset) = a.x * b.x + a.y * b.y

private fun reflect(p: Offset, m: Offset, n: Offset): Offset = p - n * (2f * dot(p - m, n))

/** Keeps the part of a convex polygon on one side of the line through [m] with normal [n]. */
private fun clipHalf(poly: List<Offset>, m: Offset, n: Offset, keepPositive: Boolean): List<Offset> {
    val sign = if (keepPositive) 1f else -1f
    fun side(p: Offset) = dot(p - m, n) * sign
    val out = ArrayList<Offset>(poly.size + 2)
    for (i in poly.indices) {
        val cur = poly[i]
        val prev = poly[(i + poly.size - 1) % poly.size]
        val sc = side(cur)
        val sp = side(prev)
        if (sc >= 0f) {
            if (sp < 0f) out += prev + (cur - prev) * (sp / (sp - sc))
            out += cur
        } else if (sp >= 0f) {
            out += prev + (cur - prev) * (sp / (sp - sc))
        }
    }
    return out
}

private fun polyPath(pts: List<Offset>) = Path().apply {
    moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
    close()
}
