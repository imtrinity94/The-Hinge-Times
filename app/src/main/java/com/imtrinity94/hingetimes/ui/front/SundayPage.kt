package com.imtrinity94.hingetimes.ui.front

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.ui.nameSizeFor
import com.imtrinity94.hingetimes.ui.Nameplate
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.PictureTone
import com.imtrinity94.hingetimes.data.SundayEdition
import com.imtrinity94.hingetimes.ui.theme.BodyFont
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.Masthead
import com.imtrinity94.hingetimes.ui.theme.Rule
import com.imtrinity94.hingetimes.ui.theme.Tinos
import com.imtrinity94.hingetimes.ui.theme.familyFor
import com.imtrinity94.hingetimes.ui.theme.opticalScale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun size(e: SundayEdition): String {
    val n = e.articles.size
    return "$n ${if (n == 1) "story" else "stories"} · about ${e.minutes} ${if (e.minutes == 1) "minute" else "minutes"}"
}

/** On Sundays, the front page offers the week's edition above the news. */
@Composable
fun SundayBanner(onOpen: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().border(1.dp, Ink).clickable(role = Role.Button, onClick = onOpen).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Nameplate("The Sunday Edition", 28.dp)
        Text("The stories you starred this week, and some you missed ›", fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = InkSoft, textAlign = TextAlign.Center)
    }
}

/** The front page of the Sunday edition: a lead, the stories starred this week, and unread ones worth a second look. */
@Composable
fun SundayPage(edition: SundayEdition, today: LocalDate, font: BodyFont, textScale: Float, toneFor: (String) -> PictureTone, onOpen: (Article) -> Unit, onBack: () -> Unit) {
    val family = familyFor(font)
    val k = textScale * opticalScale(font)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val name = nameSizeFor(maxWidth - if (wide) 56.dp else 32.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = if (wide) 28.dp else 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack, contentPadding = PaddingValues(end = 8.dp), modifier = Modifier.heightIn(min = 44.dp)) {
                        Text("‹ Today’s paper", fontFamily = Tinos, fontSize = 14.sp, color = Ink)
                    }
                    Small(size(edition), Modifier.weight(1f), end = true)
                }
                HorizontalDivider(color = Ink, thickness = 1.dp)
                Nameplate("The Hinge Times", name, Modifier.fillMaxWidth())
                Text("Sunday Edition", fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = if (wide) 24.sp else 19.sp, color = Ink)
                HorizontalDivider(color = Ink, thickness = 1.dp)
                Small(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH).format(today), Modifier)
                HorizontalDivider(color = Ink, thickness = 3.dp)
            }
            val lead = FrontPicker.build(listOf(edition.lead), toneFor).lead
            if (wide) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Column(Modifier.weight(7f)) { if (lead != null) Lead(lead, family, k, true, onOpen) }
                    VerticalDivider(color = Rule, modifier = Modifier.padding(horizontal = 14.dp))
                    Column(Modifier.weight(4f)) { Lists(edition, family, k, onOpen) }
                }
            } else {
                if (lead != null) Lead(lead, family, k, false, onOpen)
                HorizontalDivider(color = Ink)
                Lists(edition, family, k, onOpen)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Lead(s: FrontStory, family: FontFamily, k: Float, wide: Boolean, onOpen: (Article) -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(s.article) }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        s.picture?.let { Picture(it.url, it.w, it.h, s, maxH = if (wide) 380.dp else 240.dp) }
        Kicker(s.article.source)
        val size = leadSize(s.article.title, if (wide) 0.78f else 0.62f) * k
        Text(
            s.article.title, fontFamily = family, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.12f).sp,
            color = Ink, maxLines = 4, overflow = TextOverflow.Ellipsis,
        )
        if (s.summary.isNotBlank()) Body(s.summary, family, k, 16f)
    }
}

@Composable
private fun Lists(e: SundayEdition, family: FontFamily, k: Float, onOpen: (Article) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf("You starred" to e.starred, "You missed" to e.missed).filter { it.second.isNotEmpty() }.forEachIndexed { n, (label, stories) ->
            if (n > 0) HorizontalDivider(color = Ink, modifier = Modifier.padding(bottom = 10.dp))
            Kicker(label)
            stories.forEachIndexed { i, a ->
                if (i > 0) HorizontalDivider(color = Rule)
                Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(a) }.padding(vertical = 8.dp)) {
                    Text(
                        a.title, fontFamily = family, fontWeight = FontWeight.Bold, fontSize = (17f * k).sp, lineHeight = (21f * k).sp, color = Ink,
                        maxLines = 3, overflow = TextOverflow.Ellipsis,
                    )
                    Text(a.source, fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 12.sp, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
