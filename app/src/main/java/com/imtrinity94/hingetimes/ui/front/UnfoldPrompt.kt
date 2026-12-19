package com.imtrinity94.hingetimes.ui.front

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.ui.theme.Tinos

/**
 * A card at the foot of the folded front page, shown only on foldables: a small phone opens twice, then stops.
 */
@Composable
fun UnfoldPrompt(reduceMotion: Boolean, onNotNow: () -> Unit, onNever: () -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    val angle = remember { Animatable(if (reduceMotion) 0f else -178f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            repeat(2) {
                angle.snapTo(-178f)
                kotlinx.coroutines.delay(250)
                angle.animateTo(0f, tween(1100, easing = FastOutSlowInEasing))
                kotlinx.coroutines.delay(600)
            }
        }
    }
    val density = LocalDensity.current
    Column(
        modifier.fillMaxWidth().background(pal.paper),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(color = Ink, thickness = 2.dp)
        Column(
            Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.clearAndSetSemantics { }) {
                Box(Modifier.size(40.dp, 56.dp).border(BorderStroke(2.dp, Ink), RoundedCornerShape(5.dp)).background(pal.codeBg, RoundedCornerShape(5.dp)))
                Spacer(Modifier.width(2.dp))
                Box(
                    Modifier
                        .size(40.dp, 56.dp)
                        .graphicsLayer {
                            rotationY = angle.value
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            cameraDistance = 12f * density.density
                        }
                        .border(BorderStroke(2.dp, Ink), RoundedCornerShape(5.dp))
                        .background(pal.paper, RoundedCornerShape(5.dp))
                )
            }
            Text("Unfold for the full front page", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Ink, textAlign = TextAlign.Center)
            Text(
                "The Hinge Times is set for your foldable: open it and the paper spreads across both pages.",
                fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 14.sp, color = InkSoft, textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onNotNow, shape = RoundedCornerShape(0.dp), border = BorderStroke(1.dp, Ink),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) { Text("Not now", fontFamily = Tinos, color = Ink) }
                TextButton(onClick = onNever, modifier = Modifier.heightIn(min = 44.dp)) {
                    Text("Don't show again", fontFamily = Tinos, color = InkSoft)
                }
            }
        }
    }
}
