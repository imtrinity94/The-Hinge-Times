package com.imtrinity94.hingetimes.ui.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.imtrinity94.hingetimes.DiscoverState
import com.imtrinity94.hingetimes.data.Feed
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.InkSoft
import com.imtrinity94.hingetimes.ui.theme.Paper
import com.imtrinity94.hingetimes.ui.theme.Rule
import com.imtrinity94.hingetimes.ui.theme.Tinos

/**
 * Shown when a page is shared to the app (e.g. Chrome → Share → Add to The Hinge Times): the site's feed is
 * looked up and the reader confirms before it's added. Pictures and full articles can be set later with Edit.
 */
@Composable
fun ShareDialog(
    address: String,
    discover: DiscoverState,
    already: Boolean,
    onSubscribe: (Feed) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.widthIn(max = 460.dp).fillMaxWidth()
                .background(Paper, RoundedCornerShape(2.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("ADD A SOURCE", fontFamily = Tinos, fontSize = 12.sp, letterSpacing = 1.6.sp, color = Ink)
            HorizontalDivider(color = Ink, thickness = 2.dp)
            Text(
                address.removePrefix("https://").removePrefix("http://"),
                fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 14.sp, color = InkSoft,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            when (discover) {
                is DiscoverState.Found -> {
                    val r = discover.result
                    Text(r.feed.title, fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink)
                    r.latestTitles.take(3).forEach { t ->
                        HorizontalDivider(color = Rule)
                        Text(t, fontFamily = Tinos, fontSize = 15.sp, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    HorizontalDivider(color = Rule)
                    if (already) {
                        Text("Already in your sources.", fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = Ink)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onClose) { Text("Close", fontFamily = Tinos, color = Ink) }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onClose) { Text("Cancel", fontFamily = Tinos, color = Ink) }
                            Button(
                                onClick = { onSubscribe(r.feed) }, shape = RoundedCornerShape(2.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
                            ) { Text("Subscribe", fontFamily = Tinos, fontSize = 16.sp) }
                        }
                    }
                }
                is DiscoverState.Failed -> {
                    Text(discover.message, fontFamily = Tinos, fontSize = 15.sp, color = Ink)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onClose) { Text("Close", fontFamily = Tinos, color = Ink) }
                        TextButton(onClick = onRetry) { Text("Try again", fontFamily = Tinos, color = Ink) }
                    }
                }
                else -> {
                    Text("Looking for this site\u2019s feed\u2026", fontFamily = Tinos, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = Ink)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onClose) { Text("Cancel", fontFamily = Tinos, color = Ink) }
                    }
                }
            }
        }
    }
}
