package com.imtrinity94.hingetimes.ui.sources

import androidx.compose.runtime.LaunchedEffect
import com.imtrinity94.hingetimes.ui.Nameplate
import com.imtrinity94.hingetimes.BulkState
import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import com.imtrinity94.hingetimes.data.Profile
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
    onSubscribe: (Feed, PictureTone?, Boolean) -> Unit,
    onUnsubscribe: (Feed) -> Unit,
    onUpdate: (Feed, String, String, PictureTone?, Boolean) -> Unit,
    onTone: (PictureTone) -> Unit,
    onRead: () -> Unit,
    onReadOnly: (Feed) -> Unit,
    bulk: BulkState,
    onBulk: (String) -> Unit,
    onBulkReset: () -> Unit,
    profiles: List<Profile> = emptyList(),
    /** Id (null for a new profile), name and the feed addresses in it. */
    onSaveProfile: (String?, String, Set<String>) -> Unit = { _, _, _ -> },
    onDeleteProfile: (String) -> Unit = {},
) {
    val profileList = @Composable { ProfileList(profiles, feeds, onSaveProfile, onDeleteProfile) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onRead, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("‹ Back to the paper", fontFamily = Tinos, fontSize = 15.sp, color = Ink, maxLines = 1)
            }
        }
        HorizontalDivider(color = Ink, thickness = 1.dp)
        if (spread) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxSize()) {
                    SourceList(feeds, tone, profiles, profileList, onUnsubscribe, onUpdate, onRead, onReadOnly)
                }
                VerticalDivider(color = Rule, modifier = Modifier.padding(vertical = 24.dp))
                Box(Modifier.weight(1f).fillMaxSize()) {
                    AddSource(discover, tone, onDiscover, onSubscribe, onTone, bulk, onBulk, onBulkReset)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                SourceList(feeds, tone, profiles, profileList, onUnsubscribe, onUpdate, onRead, onReadOnly, scroll = false)
                HorizontalDivider(color = Ink, modifier = Modifier.padding(horizontal = 24.dp))
                AddSource(discover, tone, onDiscover, onSubscribe, onTone, bulk, onBulk, onBulkReset, scroll = false)
            }
        }
    }
}

@Composable
private fun SourceList(
    feeds: List<Feed>,
    defaultTone: PictureTone,
    profiles: List<Profile>,
    profileList: @Composable () -> Unit,
    onUnsubscribe: (Feed) -> Unit,
    onUpdate: (Feed, String, String, PictureTone?, Boolean) -> Unit,
    onRead: () -> Unit,
    onReadOnly: (Feed) -> Unit,
    scroll: Boolean = true,
) {
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val mod = if (scroll) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxWidth()
    Column(mod.padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Nameplate("The Hinge Times", 38.dp)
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
            if (editing == f.feedUrl) {
                EditSource(
                    feed = f,
                    defaultTone = defaultTone,
                    onSave = { title, url, t, full -> onUpdate(f, title, url, t, full); editing = null },
                    onRemove = { onUnsubscribe(f); editing = null },
                    onCancel = { editing = null },
                )
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(f.title, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(f.feedUrl.removePrefix("https://").removePrefix("http://"), fontFamily = Tinos, fontSize = 13.sp, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val notes = listOfNotNull(
                            f.tone?.let { "Pictures: ${it.label.lowercase()}" },
                            if (f.fullText) "Full articles" else null,
                            profiles.filter { f.feedUrl in it.feeds }.joinToString(", ") { it.name }.ifBlank { null },
                        )
                        if (notes.isNotEmpty()) {
                            Text(notes.joinToString(" · "), fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 12.sp, color = InkSoft)
                        }
                    }
                    SmallAction("Read") { onReadOnly(f) }
                    SmallAction("Edit") { editing = f.feedUrl }
                }
            }
            HorizontalDivider(color = Rule)
        }
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = onRead, enabled = feeds.isNotEmpty(), shape = square,
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Read today's edition", fontFamily = Tinos, fontSize = 16.sp) }
        if (feeds.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            profileList()
        }
    }
}

/** Profiles: named groups of sources, switched between on the front page. */
@Composable
private fun ProfileList(
    profiles: List<Profile>,
    feeds: List<Feed>,
    onSave: (String?, String, Set<String>) -> Unit,
    onDelete: (String) -> Unit,
) {
    // The id of the profile being edited; NEW_PROFILE while adding one.
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Profiles", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink)
        HorizontalDivider(color = Ink, thickness = 2.dp)
        Text(
            "Group sources, such as Tech, Work or My blog, and switch between them at the top of the front page. All shows everything.",
            fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 14.sp, color = InkSoft,
        )
        profiles.forEach { p ->
            if (editing == p.id) {
                EditProfile(
                    profile = p, feeds = feeds,
                    onSave = { name, urls -> onSave(p.id, name, urls); editing = null },
                    onDelete = { onDelete(p.id); editing = null },
                    onCancel = { editing = null },
                )
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            feeds.filter { it.feedUrl in p.feeds }.joinToString(", ") { it.title }.ifBlank { "No sources yet" },
                            fontFamily = Tinos, fontSize = 13.sp, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    SmallAction("Edit") { editing = p.id }
                }
            }
            HorizontalDivider(color = Rule)
        }
        if (editing == NEW_PROFILE) {
            EditProfile(
                profile = null, feeds = feeds,
                onSave = { name, urls -> onSave(null, name, urls); editing = null },
                onDelete = null,
                onCancel = { editing = null },
            )
        } else {
            OutlinedButton(onClick = { editing = NEW_PROFILE }, shape = square, border = BorderStroke(1.dp, Ink)) {
                Text("New profile", fontFamily = Tinos, color = Ink)
            }
        }
    }
}

private const val NEW_PROFILE = "new"

@Composable
private fun EditProfile(
    profile: Profile?,
    feeds: List<Feed>,
    onSave: (String, Set<String>) -> Unit,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit,
) {
    var name by rememberSaveable(profile?.id) { mutableStateOf(profile?.name.orEmpty()) }
    // A list, because it has to survive folding and unfolding.
    var chosen by rememberSaveable(profile?.id) { mutableStateOf(ArrayList(profile?.feeds.orEmpty())) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name, onValueChange = { name = it.take(30) }, singleLine = true, shape = square,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Ink, unfocusedBorderColor = Ink, focusedLabelColor = Ink, cursorColor = Ink),
            label = { Text("Profile name", fontFamily = Tinos) }, modifier = Modifier.fillMaxWidth(),
        )
        Text("Sources in this profile", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ink)
        feeds.forEach { f ->
            val on = f.feedUrl in chosen
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                    value = on,
                    onValueChange = { add -> chosen = ArrayList(if (add) chosen + f.feedUrl else chosen - f.feedUrl) },
                    role = Role.Checkbox,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = on, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = Ink, checkmarkColor = Paper))
                Spacer(Modifier.width(8.dp))
                Text(f.title, fontFamily = Tinos, fontSize = 16.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onSave(name, chosen.toSet()) }, enabled = name.isNotBlank() && chosen.isNotEmpty(), shape = square,
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
            ) { Text("Save", fontFamily = Tinos) }
            OutlinedButton(onClick = onCancel, shape = square, border = BorderStroke(1.dp, Ink)) {
                Text("Cancel", fontFamily = Tinos, color = Ink)
            }
            if (onDelete != null) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Delete", fontFamily = Tinos, color = Ink)
                }
            }
        }
    }
}

@Composable
private fun SmallAction(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 10.dp), modifier = Modifier.heightIn(min = 48.dp)) {
        Text(label, fontFamily = Tinos, fontSize = 15.sp, color = Ink, maxLines = 1, softWrap = false)
    }
}

/** Picture choices for one source. null means "use the default for all sources". */
@Composable
private fun PictureChoice(selected: PictureTone?, defaultTone: PictureTone, onSelect: (PictureTone?) -> Unit) {
    val options: List<Pair<PictureTone?, String>> =
        listOf<Pair<PictureTone?, String>>(null to "Default (${defaultTone.label.lowercase()})") +
            PictureTone.entries.map { it to it.label }
    Column(Modifier.selectableGroup()) {
        options.forEach { (value, label) ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp)
                    .selectable(selected = selected == value, onClick = { onSelect(value) }, role = Role.RadioButton),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == value, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Ink))
                Spacer(Modifier.width(8.dp))
                Text(label, fontFamily = Tinos, fontSize = 16.sp, color = Ink)
            }
        }
    }
}

/** Opt-in: read whole articles from the website when this source's feed only has summaries. */
@Composable
private fun FullTextOption(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .toggleable(value = checked, onValueChange = onChange, role = Role.Checkbox),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = Ink, checkmarkColor = Paper))
        Spacer(Modifier.width(8.dp))
        Column {
            Text("Read full articles from the website", fontFamily = Tinos, fontSize = 16.sp, color = Ink)
            Text(
                "Only for sites whose feed gives just a summary. Off by default; long-press a page to open the story instead.",
                fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 12.sp, color = InkSoft,
            )
        }
    }
}

@Composable
private fun EditSource(
    feed: Feed,
    defaultTone: PictureTone,
    onSave: (String, String, PictureTone?, Boolean) -> Unit,
    onRemove: () -> Unit,
    onCancel: () -> Unit,
) {
    var title by rememberSaveable(feed.feedUrl) { mutableStateOf(feed.title) }
    var url by rememberSaveable(feed.feedUrl) { mutableStateOf(feed.feedUrl) }
    var tone by rememberSaveable(feed.feedUrl) { mutableStateOf(feed.tone) }
    var full by rememberSaveable(feed.feedUrl) { mutableStateOf(feed.fullText) }
    val fieldColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Ink, unfocusedBorderColor = Ink, focusedLabelColor = Ink, cursorColor = Ink)
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = title, onValueChange = { title = it }, singleLine = true, shape = square, colors = fieldColors,
            label = { Text("Name shown on the page", fontFamily = Tinos) }, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = url, onValueChange = { url = it }, singleLine = true, shape = square, colors = fieldColors,
            label = { Text("Feed address", fontFamily = Tinos) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Pictures from this source", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ink)
        PictureChoice(tone, defaultTone) { tone = it }
        FullTextOption(full) { full = it }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onSave(title, url, tone, full) }, shape = square,
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
            ) { Text("Save", fontFamily = Tinos) }
            OutlinedButton(onClick = onCancel, shape = square, border = BorderStroke(1.dp, Ink)) {
                Text("Cancel", fontFamily = Tinos, color = Ink)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onRemove, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Unsubscribe", fontFamily = Tinos, color = Ink)
            }
        }
    }
}

@Composable
private fun AddSource(
    discover: DiscoverState,
    tone: PictureTone,
    onDiscover: (String) -> Unit,
    onSubscribe: (Feed, PictureTone?, Boolean) -> Unit,
    onTone: (PictureTone) -> Unit,
    bulk: BulkState,
    onBulk: (String) -> Unit,
    onBulkReset: () -> Unit,
    scroll: Boolean = true,
) {
    var address by rememberSaveable { mutableStateOf("") }
    var newTone by rememberSaveable { mutableStateOf<PictureTone?>(null) }
    var newFull by rememberSaveable { mutableStateOf(false) }
    val mod = if (scroll) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxWidth()
    Column(mod.padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Add a source", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Ink)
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
                Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("FEED FOUND", fontFamily = Tinos, fontSize = 11.sp, letterSpacing = 1.6.sp, color = Ink)
                    Text(r.feed.title, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink)
                    Text(r.feed.feedUrl, fontFamily = Tinos, fontSize = 12.sp, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    r.latestTitles.forEach { title ->
                        HorizontalDivider(color = Rule)
                        Text(title, fontFamily = Tinos, fontSize = 15.sp, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    HorizontalDivider(color = Rule)
                    Text("Pictures from this source", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ink)
                    PictureChoice(newTone, tone) { newTone = it }
                    FullTextOption(newFull) { newFull = it }
                    Button(
                        onClick = { onSubscribe(r.feed, newTone, newFull); address = ""; newTone = null; newFull = false }, shape = square,
                        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) { Text("Subscribe", fontFamily = Tinos, fontSize = 17.sp) }
                }
            }
            else -> Unit
        }

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = Ink, thickness = 1.dp)
        BulkAdd(bulk, onBulk, onBulkReset)

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = Ink, thickness = 1.dp)
        Text("Default pictures for all sources", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
        Text(
            "Used by every source unless you pick something else for it.",
            fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = InkSoft,
        )
        Column(Modifier.selectableGroup()) {
            PictureTone.entries.forEach { value ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        .selectable(selected = tone == value, onClick = { onTone(value) }, role = Role.RadioButton),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = tone == value, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Ink))
                    Spacer(Modifier.width(8.dp))
                    Text(value.label, fontFamily = Tinos, fontSize = 16.sp, color = Ink)
                }
            }
        }
    }
}

/** Paste many addresses (or pick an OPML file from another reader) and add them all in one go. */
@Composable
private fun BulkAdd(bulk: BulkState, onBulk: (String) -> Unit, onReset: () -> Unit) {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    val working = bulk is BulkState.Working
    // Everything was added: clear the box (failures stay so they can be fixed and tried again).
    LaunchedEffect(bulk) {
        if (bulk is BulkState.Done && bulk.added.isNotEmpty() && bulk.failed.isEmpty()) text = ""
    }
    val pickOpml = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            }.getOrNull()
            if (!content.isNullOrBlank()) onBulk(content)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Add several at once", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
        Text(
            "Paste a list of blog, website or feed addresses, one per line. Text around them is ignored. " +
                "Or import an OPML file exported from another reader.",
            fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = InkSoft,
        )
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; if (bulk is BulkState.Done) onReset() },
            label = { Text("Addresses", fontFamily = Tinos) },
            minLines = 4,
            maxLines = 10,
            shape = square,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Ink, unfocusedBorderColor = Ink, focusedLabelColor = Ink, cursorColor = Ink),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { onBulk(text) }, enabled = !working && text.isNotBlank(), shape = square,
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
            ) { Text("Add all", fontFamily = Tinos, fontSize = 16.sp) }
            OutlinedButton(
                onClick = { pickOpml.launch(arrayOf("text/xml", "application/xml", "text/x-opml", "application/octet-stream", "*/*")) },
                enabled = !working, shape = square, border = BorderStroke(1.dp, Ink),
            ) { Text("Import OPML file", fontFamily = Tinos, color = Ink) }
        }
        when (bulk) {
            is BulkState.Working -> Text(
                "Looking up ${bulk.done} of ${bulk.total}\u2026", fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 14.sp, color = Ink,
            )
            is BulkState.Done -> {
                val lines = buildList {
                    if (bulk.added.isNotEmpty()) add("Added ${bulk.added.size}: " + bulk.added.joinToString(", "))
                    if (bulk.already > 0) add("${bulk.already} already in your sources")
                    if (bulk.failed.isNotEmpty()) add("Couldn't find a feed for: " + bulk.failed.joinToString(", "))
                }
                lines.forEach { Text(it, fontFamily = Tinos, fontSize = 14.sp, color = Ink) }
            }
            BulkState.Idle -> Unit
        }
    }
}
