package com.imtrinity94.hingetimes.ui.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.CitySearch
import com.imtrinity94.hingetimes.PaperParts
import com.imtrinity94.hingetimes.Part
import com.imtrinity94.hingetimes.data.City
import com.imtrinity94.hingetimes.data.Sign
import com.imtrinity94.hingetimes.data.SudokuLevel
import com.imtrinity94.hingetimes.ui.SignDrawing
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.ui.theme.Paper
import com.imtrinity94.hingetimes.ui.theme.Rule
import com.imtrinity94.hingetimes.ui.theme.Tinos

/** Everything the switches for the paper's parts can do. */
class PartActions(
    val set: (Part, Boolean) -> Unit,
    val sign: (Sign) -> Unit,
    val level: (SudokuLevel) -> Unit,
    val findCity: (String) -> Unit,
    val city: (City) -> Unit,
    val searchDone: () -> Unit,
    val openSunday: () -> Unit,
)

@Composable
fun PaperPartsControls(parts: PaperParts, search: CitySearch, act: PartActions, askCity: Boolean) {
    var dialog by remember { mutableStateOf(if (askCity) "city" else null) }
    @Composable
    fun row(p: Part, note: String, link: String? = null, onLink: () -> Unit = {}) =
        PartRow(p.label, note, link.takeIf { p in parts }, p in parts, { act.set(p, it) }, onLink)

    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Group("In the paper", first = true)
        row(Part.WEATHER, parts.city?.name ?: "No city yet", if (parts.city == null) "Choose a city ›" else "Change city ›") { dialog = "city" }
        HorizontalDivider(color = Rule)
        row(Part.INSIDE, "Page numbers on the front page")
        HorizontalDivider(color = Rule)
        row(Part.SECTIONS, "A title page for each profile, when you read All")
        HorizontalDivider(color = Rule)
        row(Part.SUNDAY, "Starred and unread, every Sunday", "See this week’s now ›", act.openSunday)
        Group("The back page")
        row(Part.HOROSCOPE, parts.sign?.label ?: "No sign yet", if (parts.sign == null) "Choose your sign ›" else "Change sign ›") { dialog = "sign" }
        HorizontalDivider(color = Rule)
        row(Part.SUDOKU, parts.level.label, "Change level ›") { dialog = "level" }
        HorizontalDivider(color = Rule)
        row(Part.CROSSWORD, "A new one each day")
        HorizontalDivider(color = Rule)
        row(Part.ON_THIS_DAY, "From Wikipedia. Needs the internet")
        Group("On the page")
        row(Part.DROP_CAPS, "A large first letter")
        HorizontalDivider(color = Rule)
        row(Part.PULL_QUOTES, "In long stories only")
    }

    val close = { dialog = null; act.searchDone() }
    when (dialog) {
        "sign" -> Choose("Your sign", close) {
            Sign.entries.forEach { s ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button) { act.sign(s); close() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SignDrawing(s, Ink, Modifier.size(24.dp))
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(s.label, fontFamily = Tinos, fontSize = 17.sp, color = Ink, fontWeight = if (s == parts.sign) FontWeight.Bold else FontWeight.Normal)
                        Note(s.dates)
                    }
                }
            }
        }
        "level" -> Choose("Sudoku level", close) {
            SudokuLevel.entries.forEach { l ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button) { act.level(l); close() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = l == parts.level, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Ink))
                    Text(l.label, fontFamily = Tinos, fontSize = 17.sp, color = Ink, modifier = Modifier.padding(start = 10.dp))
                }
            }
        }
        "city" -> Choose("Your city", close) { CityPicker(search, act.findCity) { act.city(it); close() } }
    }
}

@Composable
private fun CityPicker(search: CitySearch, onFind: (String) -> Unit, onPick: (City) -> Unit) {
    var name by remember { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            name, { name = it }, singleLine = true, textStyle = TextStyle(fontFamily = Tinos, fontSize = 18.sp, color = Ink), cursorBrush = SolidColor(Ink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onFind(name) }),
            modifier = Modifier.weight(1f).border(1.dp, InkSoft).padding(12.dp).semantics { contentDescription = "City name" },
        )
        TextButton(onClick = { onFind(name) }, enabled = name.trim().length >= 2) { Text("Find", fontFamily = Tinos, fontSize = 16.sp, color = Ink) }
    }
    when (search) {
        CitySearch.Idle -> Note("The app never asks for your location. It sends the name you type to Open-Meteo, which looks it up.", Modifier.padding(top = 8.dp))
        CitySearch.Searching -> Note("Looking…", Modifier.padding(top = 8.dp))
        CitySearch.Failed -> Note("Couldn’t look it up. Check the connection and try again.", Modifier.padding(top = 8.dp))
        is CitySearch.Found -> {
            if (search.cities.isEmpty()) Note("No city by that name.", Modifier.padding(top = 8.dp))
            search.cities.forEach { c ->
                Column(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button) { onPick(c) }.padding(vertical = 8.dp)) {
                    Text(c.name, fontFamily = Tinos, fontSize = 17.sp, color = Ink)
                    if (c.region.isNotBlank()) Note(c.region)
                }
            }
            if (search.cities.isNotEmpty()) Note("Places from GeoNames, through Open-Meteo.")
        }
    }
}

@Composable
private fun Choose(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Close", fontFamily = Tinos, fontSize = 16.sp, color = Ink) } },
        title = { Text(title, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { content() } },
        containerColor = Paper,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
        modifier = Modifier.border(1.dp, Ink),
    )
}

@Composable
private fun Group(title: String, first: Boolean = false) {
    HorizontalDivider(color = Ink, thickness = if (first) 2.dp else 1.dp)
    Text(
        title.uppercase(), fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.4.sp, color = Ink,
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
    )
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) =
    Text(text, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = InkSoft, modifier = modifier)

@Composable
private fun PartRow(title: String, note: String, link: String?, on: Boolean, onChange: (Boolean) -> Unit, onLink: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(value = on, onValueChange = onChange, role = Role.Switch),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontFamily = Tinos, fontSize = 18.sp, color = Ink)
                Note(note)
            }
            Switch(
                checked = on, onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = LocalPalette.current.paper, checkedTrackColor = Ink,
                    uncheckedThumbColor = InkSoft, uncheckedTrackColor = LocalPalette.current.paper, uncheckedBorderColor = InkSoft,
                ),
            )
        }
        if (link != null) Box(Modifier.heightIn(min = 40.dp).clickable(role = Role.Button, onClick = onLink), contentAlignment = Alignment.CenterStart) {
            Text(link, fontFamily = Tinos, fontSize = 15.sp, color = Ink)
        }
    }
}
