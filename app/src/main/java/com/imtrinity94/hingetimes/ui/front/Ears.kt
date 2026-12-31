package com.imtrinity94.hingetimes.ui.front

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.data.Almanac
import com.imtrinity94.hingetimes.data.City
import com.imtrinity94.hingetimes.data.Weather
import com.imtrinity94.hingetimes.data.skyFor
import com.imtrinity94.hingetimes.ui.MoonDrawing
import com.imtrinity94.hingetimes.ui.SkyDrawing
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.LocalPalette
import com.imtrinity94.hingetimes.ui.theme.Rule
import com.imtrinity94.hingetimes.ui.theme.Tinos
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** The weather, sun and moon printed beside the paper's name. */
data class AlmanacNote(val city: City?, val weather: Weather?, val sun: Pair<LocalTime, LocalTime>?, val moon: Almanac.Moon)

fun almanacFor(today: LocalDate, city: City?, days: List<Weather>): AlmanacNote {
    val zone = runCatching { java.time.ZoneId.of(city?.zone ?: "UTC") }.getOrDefault(java.time.ZoneId.systemDefault())
    // The city's own date, which can be a day away from the phone's.
    val there = if (city == null) today else LocalDate.now(zone)
    return AlmanacNote(
        city, days.firstOrNull { it.date == there },
        city?.let { Almanac.sun(there, it.lat, it.lon, zone) }, Almanac.moon(today),
    )
}

/** One line of "Inside today". */
data class InsideLine(val title: String, val page: Int)

private val clock = DateTimeFormatter.ofPattern("H:mm")

@Composable
private fun Moon(n: AlmanacNote, modifier: Modifier) {
    val pal = LocalPalette.current
    // South of the equator the moon fills from the other side.
    val age = n.moon.age.let { if ((n.city?.lat ?: 0.0) < 0) 1 - it else it }
    MoonDrawing(age, pal.ink, lit = if (pal.dark) pal.ink else pal.paper, shade = if (pal.dark) pal.paper else pal.ink, modifier = modifier)
}

@Composable
private fun Line(text: String, size: Float = 13f, bold: Boolean = false, italic: Boolean = false, end: Boolean = false, modifier: Modifier = Modifier, lines: Int = 1) = Text(
    text, fontFamily = Tinos, fontSize = size.sp, lineHeight = (size * 1.2f).sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, color = if (italic) InkSoft else Ink, maxLines = lines,
    overflow = TextOverflow.Ellipsis, textAlign = if (end) TextAlign.End else TextAlign.Start, modifier = modifier,
)

/** Open-Meteo asks for this link wherever its forecast is shown. */
@Composable
private fun Credit(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Text(
        "Weather by Open-Meteo.com", fontFamily = Tinos, fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = 0.2.sp, color = InkSoft, textDecoration = TextDecoration.Underline,
        maxLines = 1, softWrap = false,
        modifier = modifier.clickable(onClickLabel = "Open Open-Meteo") {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }.padding(vertical = 3.dp),
    )
}

/** Left of the name on a wide page: the weather. */
@Composable
fun WeatherEar(n: AlmanacNote, onChooseCity: () -> Unit, modifier: Modifier) {
    Column(modifier) {
        if (n.city == null) {
            Line("Your weather", bold = true, size = 15f)
            Line("Choose a city ›", italic = true, modifier = Modifier.clickable(role = Role.Button, onClick = onChooseCity).padding(vertical = 8.dp))
            return@Column
        }
        val w = n.weather
        if (w == null) {
            Line(n.city.name, bold = true, size = 15f)
            Line("No forecast yet", italic = true)
            return@Column
        }
        val (sky, words) = skyFor(w.code)
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkyDrawing(sky, Ink, Modifier.size(34.dp))
            Column(Modifier.padding(start = 8.dp)) {
                Line("${w.high}°", bold = true, size = 20f)
                Line("Low ${w.low}°", size = 12f)
            }
        }
        Line("${n.city.name}, $words", italic = true, lines = 2)
        Credit()
    }
}

/** Right of the name on a wide page: sunrise, sunset and the moon. */
@Composable
fun SunEar(n: AlmanacNote, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.End) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            n.sun?.let { (rise, set) ->
                Column(Modifier.padding(end = 10.dp), horizontalAlignment = Alignment.End) {
                    Line("Sun ${clock.format(rise)}")
                    Line("to ${clock.format(set)}")
                }
            }
            Moon(n, Modifier.size(26.dp))
        }
        Line("Moon: ${n.moon.name}", italic = true, end = true, lines = 2)
    }
}

/** Under the date on a narrow page: all of it on one line. */
@Composable
fun AlmanacRow(n: AlmanacNote, onChooseCity: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val w = n.weather
            if (n.city == null) {
                Line("Choose a city for the weather ›", size = 14f, italic = true, modifier = Modifier.weight(1f).clickable(role = Role.Button, onClick = onChooseCity).padding(vertical = 12.dp))
            } else {
                if (w != null) {
                    val (sky, words) = skyFor(w.code)
                    SkyDrawing(sky, Ink, Modifier.size(22.dp))
                    Line("${w.high}°", bold = true, size = 15f)
                    Line("${n.city.name}, $words", size = 14f, italic = true, modifier = Modifier.weight(1f))
                } else Line("${n.city.name}, no forecast yet", size = 14f, italic = true, modifier = Modifier.weight(1f))
                n.sun?.let { (rise, set) -> Line("${clock.format(rise)} to ${clock.format(set)}", size = 14f, italic = true) }
            }
            Moon(n, Modifier.size(18.dp))
        }
        if (n.weather != null) Credit()
    }
}

/** A ruled box of stories and pages further in. */
@Composable
fun InsideToday(lines: List<InsideLine>, family: FontFamily, k: Float, onOpen: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().border(1.dp, Ink).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(
            "INSIDE TODAY", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.4.sp, color = Ink,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        )
        lines.forEachIndexed { i, line ->
            if (i > 0) HorizontalDivider(color = Rule)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp).clickable(enabled = line.page > 0, role = Role.Button) { onOpen(line.page) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    line.title, fontFamily = family, fontSize = (14.5f * k).sp, lineHeight = (18.5f * k).sp, color = Ink,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                Text(if (line.page > 0) "${line.page}" else "", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = (14.5f * k).sp, color = Ink, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}
