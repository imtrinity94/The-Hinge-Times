package com.imtrinity94.hingetimes.ui.sources

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.DiscoverState
import com.imtrinity94.hingetimes.data.Feed
import com.imtrinity94.hingetimes.data.PictureTone
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.Masthead
import com.imtrinity94.hingetimes.ui.theme.Paper
import com.imtrinity94.hingetimes.ui.theme.Rule
import com.imtrinity94.hingetimes.ui.theme.Tinos

private val square = RoundedCornerShape(0.dp)

@Composable
fun SourcesScreen(
    feeds: List<Feed>,
    discover: DiscoverState,
    tone: PictureTone,
    spread: Boolean,
    onDiscover: (String) -> Unit,
    onSubscribe: (Feed) -> Unit,
    onUnsubscribe: (Feed) -> Unit,
    onTone: (PictureTone) -> Unit,
    onRead: () -> Unit,
) {
    if (spread) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxSize()) { SourceList(feeds, onUnsubscribe, onRead) }
            VerticalDivider(color = Rule, modifier = Modifier.padding(vertical = 24.dp))
            Box(Modifier.weight(1f).fillMaxSize()) { AddSource(discover, tone, onDiscover, onSubscribe, onTone) }
        }
    } else {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            AddSource(discover, tone, onDiscover, onSubscribe, onTone, scroll = false)
            HorizontalDivider(color = Ink, modifier = Modifier.padding(horizontal = 24.dp))
            SourceList(feeds, onUnsubscribe, onRead, scroll = false)
        }
    }
}

@Composable
private fun SourceList(feeds: List<Feed>, onUnsubscribe: (Feed) -> Unit, onRead: () -> Unit, scroll: Boolean = true) {
    val mod = if (scroll) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxWidth()
    Column(mod.padding(horizontal = 28.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("The Hinge Times", fontFamily = Masthead, fontSize = 38.sp, color = Ink)
            Text(
                "YOUR SOURCES · ${feeds.size}", fontFamily = Tinos, fontSize = 12.sp, letterSpacing = 1.6.sp, color = Ink,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        HorizontalDivider(color = Ink, thickness = 3.dp)
        if (feeds.isEmpty()) {
            Text(
                "No sources yet. Add a blog or website to start your paper.",
                fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = InkSoft,
            )
        }
        feeds.forEach { f ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(f.title, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(f.feedUrl.removePrefix("https://").removePrefix("http://"), fontFamily = Tinos, fontSize = 13.sp, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = { onUnsubscribe(f) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Remove", fontFamily = Tinos, color = Ink)
                }
            }
            HorizontalDivider(color = Rule)
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onRead, enabled = feeds.isNotEmpty(), shape = square,
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Read today's edition", fontFamily = Tinos, fontSize = 17.sp) }
    }
}

@Composable
private fun AddSource(
    discover: DiscoverState,
    tone: PictureTone,
    onDiscover: (String) -> Unit,
    onSubscribe: (Feed) -> Unit,
    onTone: (PictureTone) -> Unit,
    scroll: Boolean = true,
) {
    var address by rememberSaveable { mutableStateOf("") }
    val mod = if (scroll) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxWidth()
    Column(mod.padding(horizontal = 28.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Add a source", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = Ink)
        HorizontalDivider(color = Ink, thickness = 2.dp)
        Text(
            "Paste a blog or website address. The paper finds its feed for you.",
            fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = InkSoft,
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Website or feed address", fontFamily = Tinos) },
            singleLine = true,
            shape = square,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onDiscover(address) }),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Ink, unfocusedBorderColor = Ink, focusedLabelColor = Ink, cursorColor = Ink),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = { onDiscover(address) }, shape = square, border = BorderStroke(1.dp, Ink),
                enabled = discover !is DiscoverState.Searching,
            ) { Text(if (discover is DiscoverState.Searching) "Looking…" else "Find feed", fontFamily = Tinos, color = Ink) }
            TextButton(onClick = { address = "cloudblogger.co.in"; onDiscover("cloudblogger.co.in") }) {
                Text("Try: Cloud Blogger", fontFamily = Tinos, fontStyle = FontStyle.Italic, color = InkSoft)
            }
        }

        when (discover) {
            is DiscoverState.Failed -> Text(discover.message, fontFamily = Tinos, fontSize = 14.sp, color = Ink)
            is DiscoverState.Found -> {
                val r = discover.result
                Column(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("FEED FOUND", fontFamily = Tinos, fontSize = 11.sp, letterSpacing = 1.6.sp, color = Ink)
                    Text(r.feed.title, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink)
                    Text(r.feed.feedUrl, fontFamily = Tinos, fontSize = 12.sp, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    r.latestTitles.forEach { title ->
                        HorizontalDivider(color = Rule)
                        Text(title, fontFamily = Tinos, fontSize = 15.sp, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onSubscribe(r.feed); address = "" }, shape = square,
                        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) { Text("Subscribe", fontFamily = Tinos, fontSize = 17.sp) }
                }
            }
            else -> Unit
        }

        Spacer(Modifier.height(6.dp))
        Text("Pictures", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
        Column(Modifier.selectableGroup()) {
            listOf(
                PictureTone.SOFT to "Soft grayscale",
                PictureTone.BW to "Black and white",
                PictureTone.ORIGINAL to "Original colour",
                PictureTone.HIDDEN to "Hide pictures",
            ).forEach { (value, label) ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected = tone == value, onClick = { onTone(value) }, role = Role.RadioButton),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = tone == value, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Ink))
                    Spacer(Modifier.width(8.dp))
                    Text(label, fontFamily = Tinos, fontSize = 16.sp, color = Ink)
                }
            }
        }
    }
}
