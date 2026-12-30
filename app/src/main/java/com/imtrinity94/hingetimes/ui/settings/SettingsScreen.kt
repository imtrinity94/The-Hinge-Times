package com.imtrinity94.hingetimes.ui.settings

import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.ReadingSettings
import com.imtrinity94.hingetimes.ui.theme.BodyFont
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.ui.theme.PaperTheme
import com.imtrinity94.hingetimes.ui.theme.Rule
import com.imtrinity94.hingetimes.ui.theme.Tinos
import com.imtrinity94.hingetimes.ui.theme.familyFor
import com.imtrinity94.hingetimes.ui.theme.opticalScale
import com.imtrinity94.hingetimes.ui.theme.paletteFor
import kotlin.math.roundToInt

private const val MIN_SCALE = 0.85f
private const val MAX_SCALE = 1.35f

@Composable
fun SettingsScreen(
    settings: ReadingSettings,
    spread: Boolean,
    onTheme: (PaperTheme) -> Unit,
    onFont: (BodyFont) -> Unit,
    onTextScale: (Float) -> Unit,
    onBack: () -> Unit,
    onKeepAwake: (Boolean) -> Unit = {},
    /** What the outer screen can do on this phone; null on phones without one. */
    outerNote: String? = null,
    onOuterPage: (Boolean) -> Unit = {},
    starredCount: Int = 0,
    onOpenStarred: () -> Unit = {},
    /** The switches for the parts of the paper. */
    parts: @Composable () -> Unit = {},
) {
    // The slider moves a local value; the pages are only re-set when the finger lifts.
    var scale by remember { mutableFloatStateOf(settings.textScale) }
    LaunchedEffect(settings.textScale) { scale = settings.textScale }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("‹ Back to the paper", fontFamily = Tinos, fontSize = 15.sp, color = Ink, maxLines = 1)
            }
        }
        HorizontalDivider(color = Ink, thickness = 1.dp)
        if (spread) {
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
                    Controls(settings, scale, { scale = it }, onTheme, onFont, onTextScale, onKeepAwake, outerNote, onOuterPage)
                    parts()
                    StarredLink(starredCount, onOpenStarred)
                }
                VerticalDivider(color = Rule, modifier = Modifier.padding(vertical = 24.dp))
                Box(Modifier.weight(1f).fillMaxSize().padding(24.dp)) { Preview(settings.font, scale) }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp)) {
                Controls(settings, scale, { scale = it }, onTheme, onFont, onTextScale, onKeepAwake, outerNote, onOuterPage)
                Spacer(Modifier.height(20.dp))
                Preview(settings.font, scale)
                parts()
                StarredLink(starredCount, onOpenStarred)
            }
        }
    }
}

/** Quiet link to the starred stories. */
@Composable
private fun StarredLink(count: Int, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        HorizontalDivider(color = Ink, thickness = 1.dp)
        TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(
                "\u2605 Starred stories" + (if (count > 0) " ($count)" else "") + "  \u203a",
                fontFamily = Tinos, fontSize = 16.sp, color = Ink, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Controls(
    settings: ReadingSettings,
    scale: Float,
    onScaleDrag: (Float) -> Unit,
    onTheme: (PaperTheme) -> Unit,
    onFont: (BodyFont) -> Unit,
    onTextScale: (Float) -> Unit,
    onKeepAwake: (Boolean) -> Unit,
    outerNote: String?,
    onOuterPage: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Reading", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Ink)
        HorizontalDivider(color = Ink, thickness = 2.dp)

        Label("Paper")
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PaperTheme.entries.forEach { t ->
                val pick = Modifier.weight(1f)
                if (t == PaperTheme.AUTO) AutoSwatch(selected = settings.theme == t, onClick = { onTheme(t) }, modifier = pick)
                else ThemeSwatch(t, selected = settings.theme == t, onClick = { onTheme(t) }, modifier = pick)
            }
        }
        Text(
            "Auto follows your phone: Light in light mode, Dark in dark mode.",
            fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 14.sp, color = InkSoft,
        )
        Text(
            "Light is the developer's pick: white paper and black ink, as a newspaper should be. " +
                "Dark and Sepia are just as good — choose whichever you like reading.",
            fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = InkSoft,
        )

        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("Text size", Modifier.weight(1f))
            Text("${(scale * 100).roundToInt()}%", fontFamily = Tinos, fontSize = 15.sp, color = InkSoft)
            if ((scale - 1f) * (scale - 1f) > 0.0001f) {
                TextButton(onClick = { onScaleDrag(1f); onTextScale(1f) }) { Text("Reset", fontFamily = Tinos, color = Ink) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("A", fontFamily = Tinos, fontSize = 14.sp, color = Ink, modifier = Modifier.semantics { contentDescription = "Smaller" })
            Slider(
                value = scale,
                onValueChange = onScaleDrag,
                onValueChangeFinished = { onTextScale(scale) },
                valueRange = MIN_SCALE..MAX_SCALE,
                steps = 9,
                colors = SliderDefaults.colors(
                    thumbColor = Ink, activeTrackColor = Ink, inactiveTrackColor = Rule,
                    activeTickColor = LocalPalette.current.paper, inactiveTickColor = InkSoft,
                ),
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp).semantics { contentDescription = "Text size" },
            )
            Text("A", fontFamily = Tinos, fontSize = 26.sp, color = Ink, modifier = Modifier.semantics { contentDescription = "Larger" })
        }

        Spacer(Modifier.height(4.dp))
        SwitchRow(
            "Keep the screen on while reading",
            "The screen won't dim or turn off while the paper is open. It goes back to the phone's own setting after 10 minutes without a touch.",
            settings.keepAwake, onKeepAwake,
        )
        if (outerNote != null) SwitchRow("Front page on the outer screen", outerNote, settings.outerPage, onOuterPage)

        Spacer(Modifier.height(4.dp))
        Label("Typeface")
        Column(Modifier.selectableGroup()) {
            BodyFont.entries.forEach { f ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .selectable(selected = settings.font == f, onClick = { onFont(f) }, role = Role.RadioButton),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = settings.font == f, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Ink))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(f.label, fontFamily = familyFor(f), fontSize = (19f * opticalScale(f)).sp, color = Ink)
                        Text(f.note, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = InkSoft)
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, note: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(value = on, onValueChange = onChange, role = Role.Switch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Label(title)
            Text(note, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = InkSoft)
        }
        Switch(
            checked = on, onCheckedChange = null,
            modifier = Modifier.padding(start = 12.dp),
            colors = SwitchDefaults.colors(
                checkedThumbColor = LocalPalette.current.paper, checkedTrackColor = Ink,
                uncheckedThumbColor = InkSoft, uncheckedTrackColor = LocalPalette.current.paper, uncheckedBorderColor = InkSoft,
            ),
        )
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink, modifier = modifier)
}

@Composable
private fun ThemeSwatch(theme: PaperTheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val p = paletteFor(theme)
    val current = LocalPalette.current
    Column(
        modifier
            .heightIn(min = 88.dp)
            .border(if (selected) BorderStroke(3.dp, current.ink) else BorderStroke(1.dp, current.rule))
            .background(p.paper)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Aa", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = p.ink)
        Text(theme.label, fontFamily = Tinos, fontSize = 14.sp, color = p.ink)
    }
}

/** Auto: half Light, half Dark, with the lettering changing colour where they meet. */
@Composable
private fun AutoSwatch(selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val day = paletteFor(PaperTheme.PAPER)
    val night = paletteFor(PaperTheme.NIGHT)
    val current = LocalPalette.current
    Column(
        modifier
            .heightIn(min = 88.dp)
            .border(if (selected) BorderStroke(3.dp, current.ink) else BorderStroke(1.dp, current.rule))
            .drawBehind {
                val half = size.width / 2f
                drawRect(day.paper, size = Size(half, size.height))
                drawRect(night.paper, topLeft = Offset(half, 0f), size = Size(size.width - half, size.height))
            }
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .semantics { contentDescription = "Auto, follows your phone" }
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
            Text("A", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = day.ink, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            Text("a", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = night.ink, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
            Text("Au", fontFamily = Tinos, fontSize = 14.sp, color = day.ink, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            Text("to", fontFamily = Tinos, fontSize = 14.sp, color = night.ink, modifier = Modifier.weight(1f))
        }
    }
}

/** A small sample of a printed page in the chosen typeface and size. */
@Composable
private fun Preview(font: BodyFont, scale: Float) {
    val family = familyFor(font)
    val k = scale * opticalScale(font)
    val pal = LocalPalette.current
    Column(
        Modifier.fillMaxWidth().border(1.dp, pal.rule).background(pal.paper).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row {
            Text("FIELD NOTES", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.4.sp, color = pal.ink, modifier = Modifier.weight(1f))
            Text("PREVIEW", fontFamily = Tinos, fontSize = 11.sp, letterSpacing = 1.4.sp, color = pal.inkSoft)
        }
        HorizontalDivider(color = pal.ink, thickness = 2.dp)
        Text(
            "Folding screens are finally good for reading",
            fontFamily = family, fontWeight = FontWeight.Bold, fontSize = (25f * k).sp, lineHeight = (28f * k).sp, color = pal.ink,
        )
        Text(
            "Open the phone and a narrow strip becomes a spread with two pages, side by side.",
            fontFamily = family, fontStyle = FontStyle.Italic, fontSize = (15f * k).sp, lineHeight = (21f * k).sp, color = pal.inkSoft,
        )
        HorizontalDivider(color = pal.ink, thickness = 1.dp)
        Text(
            "Print settled long ago that a comfortable line holds around sixty characters. Split the screen at the " +
                "hinge and each half becomes a page of the right width, with the fold as the spine of the book.",
            fontFamily = family, fontSize = (16.5f * k).sp, lineHeight = (24.5f * k).sp, color = pal.ink, textAlign = TextAlign.Justify,
        )
    }
}
