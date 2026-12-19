package com.imtrinity94.hingetimes

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.imtrinity94.hingetimes.ui.reader.ReaderScreen
import com.imtrinity94.hingetimes.ui.sources.SourcesScreen
import com.imtrinity94.hingetimes.ui.theme.HingeTimesTheme
import com.imtrinity94.hingetimes.ui.theme.Paper
import com.imtrinity94.hingetimes.ui.theme.PaperTheme
import com.imtrinity94.hingetimes.ui.theme.paletteFor
import com.imtrinity94.hingetimes.ui.settings.SettingsScreen
import androidx.compose.ui.graphics.toArgb

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
        )
        super.onCreate(savedInstanceState)
        val layoutInfo = WindowInfoTracker.getOrCreate(this).windowLayoutInfo(this)
        setContent {
            val reading by vm.reading.collectAsStateWithLifecycle()
            // Status and navigation bar icons follow the paper: dark icons on light paper, light icons at night.
            LaunchedEffect(reading.theme) {
                val bg = paletteFor(reading.theme).paper.toArgb()
                val style = if (reading.theme == PaperTheme.NIGHT) SystemBarStyle.dark(bg) else SystemBarStyle.light(bg, bg)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            HingeTimesTheme(reading.theme) {
                val info by layoutInfo.collectAsStateWithLifecycle(initialValue = null)
                val fold = info?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull()
                App(vm, reading, foldIsVertical = fold?.orientation == FoldingFeature.Orientation.VERTICAL)
            }
        }
    }
}

@Composable
private fun App(vm: AppViewModel, reading: ReadingSettings, foldIsVertical: Boolean) {
    val feeds by vm.feeds.collectAsStateWithLifecycle()
    val articles by vm.articles.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val tone by vm.tone.collectAsStateWithLifecycle()
    val page by vm.page.collectAsStateWithLifecycle()
    val discover by vm.discover.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val onlySource by vm.onlySource.collectAsStateWithLifecycle()
    val feedTones = remember(feeds) { feeds.mapNotNull { f -> f.tone?.let { f.feedUrl to it } }.toMap() }
    val shown = remember(articles, onlySource) {
        val only = onlySource
        if (only == null) articles.take(60) else articles.filter { it.feedUrl == only }
    }
    val onlyTitle = feeds.firstOrNull { it.feedUrl == onlySource }?.title
    var screen by rememberSaveable { mutableStateOf("reader") }
    val context = LocalContext.current

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.clearMessage()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Paper).safeDrawingPadding()) {
        // Two pages when unfolded (a vertical hinge) or on any screen wide enough for two columns.
        val spread = foldIsVertical || maxWidth >= 600.dp
        Box(Modifier.fillMaxSize()) {
            if (screen == "settings") {
                BackHandler { screen = "reader" }
                SettingsScreen(
                    settings = reading,
                    spread = spread,
                    onTheme = vm::setTheme,
                    onFont = vm::setFont,
                    onTextScale = vm::setTextScale,
                    onBack = { screen = "reader" },
                )
            } else if (screen == "sources") {
                BackHandler { screen = "reader" }
                SourcesScreen(
                    feeds = feeds,
                    discover = discover,
                    tone = tone,
                    spread = spread,
                    onDiscover = vm::discover,
                    onSubscribe = vm::subscribe,
                    onUnsubscribe = vm::unsubscribe,
                    onUpdate = vm::updateFeed,
                    onTone = vm::setTone,
                    onRead = { vm.resetDiscover(); vm.showAll(); screen = "reader" },
                    onReadOnly = { f -> vm.resetDiscover(); vm.readOnly(f); screen = "reader" },
                )
            } else {
                // Back from a single source returns to Sources, where its Read button was tapped.
                BackHandler(enabled = onlySource != null) { vm.showAll(); screen = "sources" }
                ReaderScreen(
                    articles = shown,
                    hasFeeds = feeds.isNotEmpty(),
                    refreshing = refreshing,
                    defaultTone = tone,
                    feedTones = feedTones,
                    onlySource = onlyTitle,
                    spread = spread,
                    page = page,
                    onPageChange = vm::setPage,
                    onOpenSources = { screen = "sources" },
                    onRefresh = vm::refresh,
                    onShowAll = vm::showAll,
                    onOpenSettings = { screen = "settings" },
                    reading = reading,
                )
            }
        }
    }
}
