package com.imtrinity94.hingetimes.ui.front

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.hingetimes.ui.theme.Ink
import com.imtrinity94.hingetimes.ui.theme.Paper
import com.imtrinity94.hingetimes.ui.theme.Tinos

/**
 * Says that new stories have arrived, without touching the page being read. Tapping it brings them in;
 * [onClose] (null = no close button) puts it away.
 */
@Composable
fun NewStoriesNotice(count: Int, onShow: () -> Unit, onClose: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(
        modifier
            .padding(bottom = 14.dp)
            .background(Ink)
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = "Show the new stories", role = Role.Button, onClick = onShow)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (count == 1) "1 new story" else "$count new stories",
            fontFamily = Tinos, fontSize = 15.sp, color = Paper, maxLines = 1, modifier = Modifier.padding(start = 18.dp),
        )
        Text(
            "Show", fontFamily = Tinos, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Paper, maxLines = 1,
            modifier = Modifier.padding(start = 14.dp, end = if (onClose == null) 18.dp else 4.dp),
        )
        if (onClose != null) {
            TextButton(onClick = onClose, modifier = Modifier.semantics { contentDescription = "Later" }) {
                Text("\u2715", fontSize = 15.sp, color = Paper)
            }
        }
    }
}
