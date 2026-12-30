package com.imtrinity94.hingetimes

import com.imtrinity94.hingetimes.ui.sources.ShareDialog
import android.content.Intent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.platform.LocalView
import android.graphics.Color as AndroidColor
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.compose.ui.Alignment
import com.imtrinity94.hingetimes.ui.front.FrontEdition
import com.imtrinity94.hingetimes.ui.front.FrontPage
import com.imtrinity94.hingetimes.ui.front.FrontPicker
import com.imtrinity94.hingetimes.ui.front.NewStoriesNotice
import com.imtrinity94.hingetimes.ui.front.UnfoldPrompt
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import com.imtrinity94.hingetimes.ui.outer.OuterOffer
import com.imtrinity94.hingetimes.ui.outer.OuterPage
import com.imtrinity94.hingetimes.ui.outer.OuterScreen
import com.imtrinity94.hingetimes.ui.reader.PreloadStories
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

    /** Today's front page, for the outer screen. */
    private var front by mutableStateOf<FrontEdition?>(null)
    private var frontStories by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) { handleShare(intent); handleStory(intent) }
        val layoutInfo = WindowInfoTracker.getOrCreate(this).windowLayoutInfo(this)
        // A hinge sensor means a foldable, even while it's folded (when no fold is reported).
        val isFoldable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE)
        val outer = OuterScreen(this) {
            val reading by vm.reading.collectAsStateWithLifecycle()
            HingeTimesTheme(reading.theme.resolve(isSystemInDarkTheme())) {
                OuterPage(front, frontStories, reading.font)
            }
        }
        if (isFoldable) outer.start()
        setContent {
            val reading by vm.reading.collectAsStateWithLifecycle()
            // Auto follows the phone's light or dark mode, also while the app is open.
            val theme = reading.theme.resolve(isSystemInDarkTheme())
            // Status and navigation bar icons follow the paper: dark icons on light paper, light icons at night.
            LaunchedEffect(theme) {
                val bg = paletteFor(theme).paper.toArgb()
                val style = if (theme == PaperTheme.NIGHT) SystemBarStyle.dark(bg) else SystemBarStyle.light(bg, bg)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            HingeTimesTheme(theme) {
                val info by layoutInfo.collectAsStateWithLifecycle(initialValue = null)
                val fold = info?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull()
                // A fold is only reported while the phone is open.
                val unfolded = fold != null
                LaunchedEffect(reading.outerPage, unfolded) { outer.show(reading.outerPage && unfolded) }
                val offer by outer.offer.collectAsStateWithLifecycle()
                val outerNote = when {
                    !isFoldable -> null
                    offer == OuterOffer.READY -> OUTER_NOTE
                    !unfolded -> "$OUTER_NOTE Unfold the phone to see it."
                    offer == OuterOffer.MAYBE -> "$OUTER_NOTE Your phone doesn't offer its outer screen the usual way, so the app tries another one. If the outer screen stays dark, your phone doesn't allow it."
                    offer == OuterOffer.NOT_NOW -> "Your phone isn't lending its outer screen to apps right now."
                    else -> "Your phone doesn't let apps use the outer screen while it's open."
                }
                App(vm, reading, outerNote = outerNote, foldIsVertical = fold?.orientation == FoldingFeature.Orientation.VERTICAL, isFoldable = isFoldable, onFront = { page, stories -> front = page; frontStories = stories })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
        handleStory(intent)
    }

    /** A headline tapped on the Uppermost home screen. */
    private fun handleStory(intent: Intent?) {
        intent?.getStringExtra("open_story")?.let(vm::openArticle)
    }

    /** A page shared from another app: look for its feed and ask before subscribing. */
    private fun handleShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("text/") != true) return
        vm.receiveShare(intent.getStringExtra(Intent.EXTRA_TEXT))
    }
}

private const val OUTER_NOTE = "While the phone is open, the outer screen shows today's front page, not the page you're on. After 30 seconds only the name and date stay; tap it to bring the page back. Uses a little more battery."

@Composable
private fun App(vm: AppViewModel, reading: ReadingSettings, outerNote: String?, foldIsVertical: Boolean, isFoldable: Boolean, onFront: (FrontEdition, Int) -> Unit) {
    val feeds by vm.feeds.collectAsStateWithLifecycle()
    val articles by vm.articles.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val tone by vm.tone.collectAsStateWithLifecycle()
    val page by vm.page.collectAsStateWithLifecycle()
    val discover by vm.discover.collectAsStateWithLifecycle()
    val shared by vm.shared.collectAsStateWithLifecycle()
    shared?.let { address ->
        ShareDialog(
            address = address,
            discover = discover,
            already = (discover as? DiscoverState.Found)?.result?.feed?.feedUrl?.let { u -> feeds.any { it.feedUrl == u } } == true,
            onSubscribe = { feed -> vm.subscribe(feed, null, false); vm.shareDone() },
            onRetry = { vm.discover(address) },
            onClose = vm::shareDone,
        )
    }
    val bulk by vm.bulk.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val onlySource by vm.onlySource.collectAsStateWithLifecycle()
    val starred by vm.starred.collectAsStateWithLifecycle()
    val starredIds = remember(starred) { starred.map { it.id }.toSet() }
    // Where the starred stories were opened from, so Back returns there.
    var starredFrom by rememberSaveable { mutableStateOf("front") }
    val updatedAt by vm.updatedAt.collectAsStateWithLifecycle()
    val jumpTo by vm.jumpTo.collectAsStateWithLifecycle()
    val unfoldTip by vm.unfoldTip.collectAsStateWithLifecycle()
    val feedTones = remember(feeds) { feeds.mapNotNull { f -> f.tone?.let { f.feedUrl to it } }.toMap() }
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val profileId by vm.profile.collectAsStateWithLifecycle()
    val profile = profiles.firstOrNull { it.id == profileId }
    val edition = remember(articles, profile) { articles.filter { profile == null || it.feedUrl in profile.feeds }.take(60) }
    PreloadStories(edition, toneFor = { url -> feedTones[url] ?: tone })
    // A profile without stories still has its front page, so there is always a way to switch.
    val hasFront = edition.isNotEmpty() || (profile != null && articles.isNotEmpty())
    val shown = remember(articles, edition, onlySource, starred) {
        val only = onlySource
        when (only) {
            null -> edition
            STARRED -> starred
            else -> articles.filter { it.feedUrl == only }
        }
    }
    val front = remember(edition, feedTones, tone) { FrontPicker.build(edition, toneFor = { url -> feedTones[url] ?: tone }) }
    LaunchedEffect(front, edition.size) { onFront(front, edition.size) }
    val onlyTitle = feeds.firstOrNull { it.feedUrl == onlySource }?.title
    // "front" (the front page), "reader" (the paged paper), "sources", "settings".
    var screen by rememberSaveable { mutableStateOf("front") }
    var mainScreen by rememberSaveable { mutableStateOf("front") }
    val waiting by vm.waiting.collectAsStateWithLifecycle()
    // The update whose notice was closed (or timed out) over the pages; the front page still offers it.
    var noticeClosedFor by rememberSaveable { mutableLongStateOf(0L) }
    LaunchedEffect(mainScreen) { vm.setReaderOpen(mainScreen == "reader") }
    fun open(to: String) {
        if (to == "front" || to == "reader") mainScreen = to
        screen = to
    }
    // A story asked for from outside, once the edition is loaded. From the front page the reader is already opening.
    LaunchedEffect(jumpTo, edition) {
        if (jumpTo != null && screen != "reader" && edition.any { it.id == jumpTo }) open("reader")
    }
    val context = LocalContext.current
    val reduceMotion = remember {
        runCatching { android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.clearMessage()
        }
    }

    // Keep the screen on while the paper is open (front page or pages), until 10 minutes without a touch.
    val view = LocalView.current
    var lastTouch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val paperOpen = screen == "front" || screen == "reader"
    LaunchedEffect(reading.keepAwake, paperOpen, lastTouch) {
        if (reading.keepAwake && paperOpen) {
            view.keepScreenOn = true
            delay(10 * 60 * 1000L)
        }
        view.keepScreenOn = false
    }
    DisposableEffect(Unit) { onDispose { view.keepScreenOn = false } }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding()
            // Notes each touch without using it, so taps and page turns work as before.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        vm.noteTouch()
                        val now = System.currentTimeMillis()
                        if (now - lastTouch > 5_000L) lastTouch = now
                    }
                }
            },
    ) {
        // Two pages when unfolded (a vertical hinge) or on any screen wide enough for two columns.
        val spread = foldIsVertical || maxWidth >= 600.dp
        Box(Modifier.fillMaxSize()) {
            when {
                screen == "settings" -> {
                    BackHandler { open(mainScreen) }
                    SettingsScreen(
                        settings = reading,
                        spread = spread,
                        onTheme = vm::setTheme,
                        onFont = vm::setFont,
                        onTextScale = vm::setTextScale,
                        onKeepAwake = vm::setKeepAwake,
                        outerNote = outerNote,
                        onOuterPage = vm::setOuterPage,
                        onBack = { open(mainScreen) },
                        starredCount = starred.size,
                        onOpenStarred = { starredFrom = "settings"; vm.readStarred(); open("reader") },
                    )
                }
                screen == "sources" -> {
                    BackHandler { open(mainScreen) }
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
                        onRead = { vm.resetDiscover(); vm.showAll(); vm.showWaiting(); open("front") },
                        onReadOnly = { f -> vm.resetDiscover(); vm.readOnly(f); open("reader") },
                        bulk = bulk,
                        onBulk = vm::addBulk,
                        onBulkReset = vm::resetBulk,
                        profiles = profiles,
                        onSaveProfile = vm::saveProfile,
                        onDeleteProfile = vm::deleteProfile,
                    )
                }
                screen == "front" && hasFront -> {
                    FrontPage(
                        edition = front,
                        sourceNames = feeds.filter { profile == null || it.feedUrl in profile.feeds }.map { it.title },
                        profiles = profiles,
                        profile = profile?.id,
                        onProfile = vm::selectProfile,
                        totalStories = edition.size,
                        updatedAt = updatedAt,
                        refreshing = refreshing,
                        font = reading.font,
                        textScale = reading.textScale,
                        onOpen = { a -> vm.openArticle(a.id); open("reader") },
                        onRefresh = vm::update,
                        onOpenSources = { open("sources") },
                        onOpenSettings = { open("settings") },
                        onReadAll = { vm.showAll(); vm.setPage(0); open("reader") },
                        starredCount = starred.size,
                        onOpenStarred = { starredFrom = "front"; vm.readStarred(); open("reader") },
                    )
                    if (isFoldable && !spread && unfoldTip && (waiting?.fresh ?: 0) == 0) {
                        UnfoldPrompt(
                            reduceMotion = reduceMotion,
                            onNotNow = vm::unfoldNotNow,
                            onNever = vm::unfoldNever,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
                else -> {
                    // Back from a single source returns to Sources (where its Read button was tapped);
                    // back from the full paper returns to the front page.
                    BackHandler(enabled = onlySource != null && onlySource != STARRED) { vm.showAll(); open("sources") }
                    BackHandler(enabled = onlySource == STARRED) { vm.showAll(); open(starredFrom) }
                    BackHandler(enabled = onlySource == null && hasFront) { open("front") }
                    ReaderScreen(
                        articles = shown,
                        hasFeeds = feeds.isNotEmpty(),
                        refreshing = refreshing,
                        defaultTone = tone,
                        feedTones = feedTones,
                        onlySource = onlyTitle,
                        profileName = profile?.name,
                        spread = spread,
                        page = page,
                        onPageChange = vm::setPage,
                        onOpenSources = { open("sources") },
                        onRefresh = vm::update,
                        onShowAll = {
                            val wasStarred = onlySource == STARRED
                            vm.showAll()
                            if (wasStarred) open(starredFrom)
                        },
                        onOpenSettings = { open("settings") },
                        reading = reading,
                        jumpTo = jumpTo,
                        onJumped = vm::jumpDone,
                        starredIds = starredIds,
                        onToggleStar = vm::toggleStar,
                        starredView = onlySource == STARRED,
                    )
                }
            }
            // Laid over the page, never beside it: taking space from the page would re-set it under the reader.
            waiting?.takeIf { it.fresh > 0 && paperOpen }?.let { w ->
                val overPages = screen == "reader"
                if (!overPages || noticeClosedFor != w.fetchedAt) {
                    NewStoriesNotice(
                        count = w.fresh,
                        onShow = { vm.showWaiting(); open("front") },
                        onClose = if (overPages) ({ noticeClosedFor = w.fetchedAt }) else null,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                    if (overPages) LaunchedEffect(w.fetchedAt) { delay(10_000); noticeClosedFor = w.fetchedAt }
                }
            }
        }
    }
}
