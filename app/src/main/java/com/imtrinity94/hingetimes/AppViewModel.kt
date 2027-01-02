package com.imtrinity94.hingetimes

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.BulkList
import com.imtrinity94.hingetimes.data.Discovered
import com.imtrinity94.hingetimes.data.Edition
import com.imtrinity94.hingetimes.data.Feed
import com.imtrinity94.hingetimes.data.FeedRepository
import com.imtrinity94.hingetimes.data.PictureTone
import com.imtrinity94.hingetimes.data.Profile
import com.imtrinity94.hingetimes.data.Updater
import com.imtrinity94.hingetimes.ui.theme.BodyFont
import com.imtrinity94.hingetimes.ui.theme.PaperTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How the pages look: paper colour, typeface and text size (1.0 = normal). */
data class ReadingSettings(
    val theme: PaperTheme = PaperTheme.AUTO,
    val font: BodyFont = BodyFont.TIMES,
    val textScale: Float = 1f,
    /** Keep the screen from dimming or turning off while reading (until 10 minutes without a touch). */
    val keepAwake: Boolean = true,
    /** Show today's front page on a foldable's outer screen while the inner one is in use. */
    val outerPage: Boolean = false,
    /** Chosen among the paper's parts (see [Part]); here because they change how a story is set. */
    val dropCaps: Boolean = false,
    val pullQuotes: Boolean = false,
)

/** Progress and result of adding several sources at once. */
/** Value of the reader filter that means "the starred stories" rather than one source. */
const val STARRED = "starred:"

/** The same for the Sunday edition. */
const val SUNDAY = "sunday:"

/** A fetched edition waiting for the reader. [fresh] is how many of its stories the open edition doesn't have. */
data class Waiting(val articles: List<Article>, val fetchedAt: Long, val fresh: Int)

sealed interface BulkState {
    data object Idle : BulkState
    data class Working(val done: Int, val total: Int) : BulkState
    data class Done(val added: List<String>, val already: Int, val failed: List<String>) : BulkState
}

sealed interface DiscoverState {
    data object Idle : DiscoverState
    data object Searching : DiscoverState
    data class Found(val result: Discovered) : DiscoverState
    data class Failed(val message: String) : DiscoverState
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = FeedRepository(app)
    private val prefs = app.getSharedPreferences("hinge_times", Context.MODE_PRIVATE)

    private val _feeds = MutableStateFlow<List<Feed>>(emptyList())
    val feeds: StateFlow<List<Feed>> = _feeds.asStateFlow()

    private val _articles = MutableStateFlow<List<Article>>(emptyList())
    val articles: StateFlow<List<Article>> = _articles.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    /**
     * New stories are never put under the reader's eyes: while a story is open they wait here, and a small
     * notice offers them. The paper only changes when the reader asks for it.
     */
    private val _waiting = MutableStateFlow<Waiting?>(null)
    val waiting: StateFlow<Waiting?> = _waiting.asStateFlow()

    /** True while the pages are open, also behind Sources or Settings. */
    private var readerOpen = false
    private var touchedAt = 0L

    fun noteTouch() { touchedAt = System.currentTimeMillis() }

    fun setReaderOpen(open: Boolean) {
        readerOpen = open
        // Small corrections to stories already in the paper need no notice; they go in once the pages are closed.
        if (!open) _waiting.value?.takeIf { it.fresh == 0 }?.let(::print)
    }

    /** Puts the waiting stories in the paper, starting from its first page. */
    fun showWaiting() {
        val w = _waiting.value ?: return
        showAll()
        print(w)
    }

    /** Makes a fetched edition the current one. [Updater] has saved it already. */
    private fun print(w: Waiting) {
        val sameStories = w.articles.map { it.id } == _articles.value.map { it.id }
        _waiting.value = null
        _articles.value = w.articles
        if (!sameStories) {
            profilePages.clear()
            mainEditionPage = 0
            setPage(0)
        }
        _updatedAt.value = w.fetchedAt
    }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _discover = MutableStateFlow<DiscoverState>(DiscoverState.Idle)
    val discover: StateFlow<DiscoverState> = _discover.asStateFlow()

    private val _tone = MutableStateFlow(
        runCatching { PictureTone.valueOf(prefs.getString("tone", PictureTone.SOFT.name)!!) }.getOrDefault(PictureTone.SOFT)
    )
    val tone: StateFlow<PictureTone> = _tone.asStateFlow()

    private val _reading = MutableStateFlow(
        ReadingSettings(
            theme = runCatching { PaperTheme.valueOf(prefs.getString("theme", PaperTheme.AUTO.name)!!) }.getOrDefault(PaperTheme.AUTO),
            font = runCatching { BodyFont.valueOf(prefs.getString("font", BodyFont.TIMES.name)!!) }.getOrDefault(BodyFont.TIMES),
            textScale = prefs.getFloat("textScale", 1f).coerceIn(0.8f, 1.5f),
            keepAwake = prefs.getBoolean("keepAwake", true),
            outerPage = prefs.getBoolean("outerPage", false),
        )
    )
    val reading: StateFlow<ReadingSettings> = _reading.asStateFlow()

    fun setTheme(t: PaperTheme) {
        _reading.value = _reading.value.copy(theme = t)
        prefs.edit().putString("theme", t.name).apply()
    }

    fun setFont(f: BodyFont) {
        _reading.value = _reading.value.copy(font = f)
        prefs.edit().putString("font", f.name).apply()
    }

    fun setTextScale(scale: Float) {
        val v = scale.coerceIn(0.8f, 1.5f)
        _reading.value = _reading.value.copy(textScale = v)
        prefs.edit().putFloat("textScale", v).apply()
    }

    fun setOuterPage(on: Boolean) {
        _reading.value = _reading.value.copy(outerPage = on)
        prefs.edit().putBoolean("outerPage", on).apply()
    }

    fun setKeepAwake(on: Boolean) {
        _reading.value = _reading.value.copy(keepAwake = on)
        prefs.edit().putBoolean("keepAwake", on).apply()
    }

    /** When the edition was last fetched, shown as "Edition of 08:30" on the front page. */
    private val _updatedAt = MutableStateFlow(prefs.getLong("updatedAt", 0L))
    val updatedAt: StateFlow<Long> = _updatedAt.asStateFlow()

    /** A story tapped on the front page; the reader opens at its first page, then clears this. */
    private val _jumpTo = MutableStateFlow<String?>(null)
    val jumpTo: StateFlow<String?> = _jumpTo.asStateFlow()

    fun openArticle(id: String) {
        showAll()
        // A story tapped on the home screen can be one of those still waiting here.
        if (_articles.value.none { it.id == id }) _waiting.value?.takeIf { w -> w.articles.any { it.id == id } }?.let(::print)
        showInProfile(id)
        _jumpTo.value = id
    }

    fun jumpDone() { _jumpTo.value = null }

    /** The "Unfold for the full front page" card: at most once a day, never again once declined. */
    private val today: String get() = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(java.util.Date())
    private val _unfoldTip = MutableStateFlow(!prefs.getBoolean("unfoldNever", false) && prefs.getString("unfoldDay", "") != today)
    val unfoldTip: StateFlow<Boolean> = _unfoldTip.asStateFlow()

    fun unfoldNotNow() {
        _unfoldTip.value = false
        prefs.edit().putString("unfoldDay", today).apply()
    }

    fun unfoldNever() {
        _unfoldTip.value = false
        prefs.edit().putBoolean("unfoldNever", true).apply()
    }

    /** Index of the page the reader is on, kept across folding and unfolding. */
    private val _page = MutableStateFlow(prefs.getInt("page", 0))
    val page: StateFlow<Int> = _page.asStateFlow()

    /** When set, the reader shows only this source (its feed address). */
    private val _onlySource = MutableStateFlow<String?>(null)
    val onlySource: StateFlow<String?> = _onlySource.asStateFlow()
    private var mainEditionPage = 0

    /** The reader's groups of sources, and the one being read (its id; null = all sources). */
    private val _profiles = MutableStateFlow<List<Profile>>(emptyList())
    val profiles: StateFlow<List<Profile>> = _profiles.asStateFlow()
    private val _profile = MutableStateFlow(prefs.getString("profile", null))
    val profile: StateFlow<String?> = _profile.asStateFlow()

    /** The page reached in each profile's edition, until the next update brings new stories. */
    private val profilePages = HashMap<String?, Int>()

    /** Switches the paper to one profile, or to all sources with null. Each keeps its own place. */
    fun selectProfile(id: String?) {
        showAll()
        if (id == _profile.value) return
        profilePages[_profile.value] = _page.value
        _profile.value = id
        prefs.edit().putString("profile", id).apply()
        setPage(profilePages[id] ?: 0)
    }

    /** A story asked for from outside the paper may not be in the profile being read: then show all sources. */
    private fun showInProfile(articleId: String) {
        val current = _profiles.value.firstOrNull { it.id == _profile.value } ?: return
        val article = _articles.value.firstOrNull { it.id == articleId } ?: return
        if (article.feedUrl !in current.feeds) selectProfile(null)
    }

    /** Adds a profile ([id] null) or changes one. */
    fun saveProfile(id: String?, name: String, feeds: Set<String>) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val cur = _profiles.value
        storeProfiles(
            if (id == null) cur + Profile(java.util.UUID.randomUUID().toString(), clean, feeds)
            else cur.map { if (it.id == id) it.copy(name = clean, feeds = feeds) else it }
        )
        // The stories in it changed, so an old place in it no longer means anything.
        profilePages.remove(id)
        if (id != null && id == _profile.value) { showAll(); setPage(0) }
    }

    /** Removes the profile only; its sources stay. */
    fun deleteProfile(id: String) {
        if (_profile.value == id) selectProfile(null)
        profilePages.remove(id)
        storeProfiles(_profiles.value.filterNot { it.id == id })
    }

    /** A new source is in no profile yet, so show all sources or it would seem to be missing. Never while reading. */
    private fun showNewSources() {
        if (!readerOpen) selectProfile(null)
    }

    private fun storeProfiles(list: List<Profile>) {
        if (list == _profiles.value) return
        _profiles.value = list
        viewModelScope.launch(Dispatchers.IO) { repo.saveProfiles(list) }
    }

    /** Stories the reader starred, newest star first. */
    private val _starred = MutableStateFlow<List<Article>>(emptyList())
    val starred: StateFlow<List<Article>> = _starred.asStateFlow()

    init {
        viewModelScope.launch {
            val (f, a) = withContext(Dispatchers.IO) { repo.loadFeeds() to repo.loadArticles() }
            _starred.value = withContext(Dispatchers.IO) { repo.loadStarred() }
            _profiles.value = withContext(Dispatchers.IO) { repo.loadProfiles() }
            if (_profiles.value.none { it.id == _profile.value }) _profile.value = null
            _feeds.value = f
            _articles.value = a
            _jumpTo.value?.let(::showInProfile)
            if (f.isNotEmpty()) refresh(asked = false)
            // Updates a home screen asked for. The app's own are taken in by refresh.
            Updater.editions.collect { if (!_refreshing.value && it !== received) receive(it, asked = false) }
        }
    }

    fun setPage(p: Int) {
        _page.value = p
        if (_onlySource.value == null) prefs.edit().putInt("page", p).apply()
    }

    /** Opens an edition with only this source; the place in the full edition is kept. */
    fun readOnly(feed: Feed) {
        if (_onlySource.value == null) mainEditionPage = _page.value
        _onlySource.value = feed.feedUrl
        _page.value = 0
    }

    /** Opens the starred stories as their own little paper; the place in the full edition is kept. */
    fun readStarred() {
        if (_onlySource.value == null) mainEditionPage = _page.value
        _onlySource.value = STARRED
        _page.value = 0
    }

    /** Opens the Sunday edition at one of its stories; the place in the full edition is kept. */
    fun readSunday(articleId: String) {
        if (_onlySource.value == null) mainEditionPage = _page.value
        _onlySource.value = SUNDAY
        _page.value = 0
        _jumpTo.value = articleId
    }

    fun toggleStar(a: Article) {
        val cur = _starred.value
        val adding = cur.none { it.id == a.id }
        val list = if (adding) listOf(a) + cur else cur.filterNot { it.id == a.id }
        _starred.value = list
        viewModelScope.launch(Dispatchers.IO) { repo.saveStarred(list) }
        _message.value = if (adding) "Starred. Find it under \u2605 Starred on the front page" else "Removed from starred"
    }

    fun showAll() {
        if (_onlySource.value == null) return
        _onlySource.value = null
        _page.value = mainEditionPage
    }

    fun setTone(t: PictureTone) {
        _tone.value = t
        prefs.edit().putString("tone", t.name).apply()
    }

    fun clearMessage() { _message.value = null }

    /** The Update button. */
    fun update() = refresh(announce = true)

    /**
     * [asked]: the reader started this (Update, or a change to the sources), rather than the app opening.
     * [announce]: say so when there is nothing new.
     */
    private fun refresh(asked: Boolean = true, announce: Boolean = false) {
        if (_refreshing.value || _feeds.value.isEmpty()) return
        viewModelScope.launch {
            _refreshing.value = true
            try {
                val edition = Updater.start(getApplication(), _feeds.value).await()
                if (edition.articles.isNotEmpty()) {
                    val fresh = receive(edition, asked)
                    if (announce && fresh == 0 && edition.failed.isEmpty()) _message.value = "No new stories"
                }
                if (edition.failed.isNotEmpty()) _message.value = "Couldn't update: " + edition.failed.joinToString(", ") { it.title }
            } finally {
                _refreshing.value = false
            }
        }
    }

    private var received: Edition? = null

    /** Takes in a new edition, which is saved already. Returns how many of its stories the open one doesn't have. */
    private fun receive(edition: Edition, asked: Boolean): Int {
        received = edition
        val open = _articles.value
        val subscribed = _feeds.value.map { it.feedUrl }.toSet()
        val list = edition.articles.filter { it.feedUrl in subscribed }
        if (list.isEmpty()) return 0
        val have = open.map { it.id }.toSet()
        val w = Waiting(list, edition.fetchedAt, list.count { it.id !in have })
        // Straight into the paper only when nobody is reading: the front page is open, and the
        // reader asked for the update or hasn't touched the screen since it began.
        val undisturbed = !readerOpen && (asked || touchedAt < edition.startedAt)
        // Or when a story was tapped on the home screen that only the new edition has.
        val wanted = _jumpTo.value?.let { id -> id !in have && list.any { it.id == id } } == true
        if (open.isEmpty() || undisturbed || wanted) print(w) else _waiting.value = w
        return w.fresh
    }

    fun discover(address: String) {
        if (address.isBlank()) return
        viewModelScope.launch {
            _discover.value = DiscoverState.Searching
            _discover.value = runCatching { DiscoverState.Found(repo.discover(address)) }
                .getOrElse { DiscoverState.Failed(it.message ?: "Couldn't read that address") }
        }
    }

    fun resetDiscover() { _discover.value = DiscoverState.Idle }

    /** An address shared to the app (from Chrome's Share menu etc.), waiting for the reader to confirm. */
    private val _shared = MutableStateFlow<String?>(null)
    val shared: StateFlow<String?> = _shared.asStateFlow()

    /** Takes the first web address in shared text and starts looking for its feed. */
    fun receiveShare(text: String?) {
        val address = text?.let { BulkList.addresses(it).firstOrNull() }
        if (address == null) {
            if (!text.isNullOrBlank()) _message.value = "No web address in what was shared"
            return
        }
        _shared.value = address
        discover(address)
    }

    fun shareDone() {
        _shared.value = null
        resetDiscover()
    }

    fun subscribe(feed: Feed, tone: PictureTone?, fullText: Boolean) {
        if (_feeds.value.any { it.feedUrl == feed.feedUrl }) {
            _message.value = "Already subscribed to ${feed.title}"
            return
        }
        val list = _feeds.value + feed.copy(tone = tone, fullText = fullText)
        _feeds.value = list
        _discover.value = DiscoverState.Idle
        showNewSources()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.saveFeeds(list) }
            refresh()
        }
    }

    private val _bulk = MutableStateFlow<BulkState>(BulkState.Idle)
    val bulk: StateFlow<BulkState> = _bulk.asStateFlow()

    /**
     * Adds every address found in pasted text or an OPML file. Each one is looked up like a single
     * address (website or feed), four at a time; ones already subscribed are skipped, ones that can't
     * be read are listed. Everything found is added in one go, then the paper updates once.
     */
    fun addBulk(text: String) {
        val addresses = BulkList.addresses(text)
        if (addresses.isEmpty()) {
            _bulk.value = BulkState.Done(emptyList(), 0, listOf("No web addresses found in that text"))
            return
        }
        viewModelScope.launch {
            _bulk.value = BulkState.Working(0, addresses.size)
            var done = 0
            val found = mutableListOf<Feed>()
            val failed = mutableListOf<String>()
            addresses.chunked(4).forEach { chunk ->
                val results = chunk.map { a -> async { a to runCatching { repo.discover(a).feed }.getOrNull() } }.awaitAll()
                results.forEach { (a, feed) -> if (feed != null) found += feed else failed += a }
                done += chunk.size
                _bulk.value = BulkState.Working(done, addresses.size)
            }
            val have = _feeds.value.map { it.feedUrl }.toSet()
            val fresh = found.filter { it.feedUrl !in have }.distinctBy { it.feedUrl }
            val already = found.size - fresh.size
            if (fresh.isNotEmpty()) {
                val list = _feeds.value + fresh
                _feeds.value = list
                withContext(Dispatchers.IO) { repo.saveFeeds(list) }
                showNewSources()
                refresh()
            }
            _bulk.value = BulkState.Done(fresh.map { it.title }, already, failed)
        }
    }

    fun resetBulk() { _bulk.value = BulkState.Idle }

    /** Renames a subscription, changes its feed address and/or its picture setting (null = the default). */
    fun updateFeed(old: Feed, title: String, feedUrl: String, tone: PictureTone?, fullText: Boolean) {
        val newTitle = title.trim().ifBlank { old.title }
        var newUrl = feedUrl.trim().ifBlank { old.feedUrl }
        if (!newUrl.startsWith("http://") && !newUrl.startsWith("https://")) newUrl = "https://$newUrl"
        if (newUrl != old.feedUrl && _feeds.value.any { it.feedUrl == newUrl }) {
            _message.value = "Already subscribed to that address"
            return
        }
        val updated = old.copy(title = newTitle, feedUrl = newUrl, tone = tone, fullText = fullText)
        val list = _feeds.value.map { if (it.feedUrl == old.feedUrl) updated else it }
        _feeds.value = list
        val urlChanged = newUrl != old.feedUrl
        val arts = if (urlChanged) _articles.value.filterNot { it.feedUrl == old.feedUrl }
        else _articles.value.map { if (it.feedUrl == old.feedUrl) it.copy(source = newTitle) else it }
        _articles.value = arts
        _waiting.value = _waiting.value?.let { w ->
            w.copy(
                articles = if (urlChanged) w.articles.filterNot { it.feedUrl == old.feedUrl }
                else w.articles.map { if (it.feedUrl == old.feedUrl) it.copy(source = newTitle) else it }
            )
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repo.saveFeeds(list)
                repo.editArticles { saved ->
                    if (urlChanged) saved.filterNot { it.feedUrl == old.feedUrl }
                    else saved.map { if (it.feedUrl == old.feedUrl) it.copy(source = newTitle) else it }
                }
            }
            if (urlChanged || fullText != old.fullText) refresh()
        }
        if (urlChanged) storeProfiles(_profiles.value.map { p -> if (old.feedUrl in p.feeds) p.copy(feeds = p.feeds - old.feedUrl + newUrl) else p })
        if (urlChanged && _onlySource.value == old.feedUrl) _onlySource.value = newUrl
    }

    fun unsubscribe(feed: Feed) {
        val list = _feeds.value.filterNot { it.feedUrl == feed.feedUrl }
        _feeds.value = list
        val remaining = _articles.value.filterNot { it.feedUrl == feed.feedUrl }
        _articles.value = remaining
        _waiting.value = _waiting.value?.let { w ->
            val left = w.articles.filterNot { it.feedUrl == feed.feedUrl }
            val have = remaining.map { it.id }.toSet()
            w.copy(articles = left, fresh = left.count { it.id !in have }).takeIf { left.isNotEmpty() }
        }
        storeProfiles(_profiles.value.map { it.copy(feeds = it.feeds - feed.feedUrl) })
        if (_onlySource.value == feed.feedUrl) _onlySource.value = null
        setPage(0)
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveFeeds(list)
            repo.editArticles { saved -> saved.filterNot { it.feedUrl == feed.feedUrl } }
        }
    }
}
