package com.imtrinity94.hingetimes

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.imtrinity94.hingetimes.data.Article
import com.imtrinity94.hingetimes.data.City
import com.imtrinity94.hingetimes.data.Extras
import com.imtrinity94.hingetimes.data.PastEvent
import com.imtrinity94.hingetimes.data.Sign
import com.imtrinity94.hingetimes.data.SudokuLevel
import com.imtrinity94.hingetimes.data.Sunday
import com.imtrinity94.hingetimes.data.SundayEdition
import com.imtrinity94.hingetimes.data.Weather
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** The parts of the paper that can be switched on and off under Aa. */
enum class Part(val label: String, val on: Boolean) {
    WEATHER("Weather, sun and moon", true),
    INSIDE("Inside today", true),
    SECTIONS("Sections", false),
    SUNDAY("Sunday edition", true),
    HOROSCOPE("Horoscope", true),
    SUDOKU("Sudoku", true),
    CROSSWORD("Mini crossword", true),
    ON_THIS_DAY("On this day", true),
    DROP_CAPS("Drop caps", true),
    PULL_QUOTES("Pull quotes", false),
}

data class PaperParts(
    val on: Set<Part> = Part.entries.filter { it.on }.toSet(),
    val sign: Sign? = null,
    val level: SudokuLevel = SudokuLevel.MEDIUM,
    val city: City? = null,
) {
    operator fun contains(p: Part) = p in on
}

sealed interface CitySearch {
    data object Idle : CitySearch
    data object Searching : CitySearch
    data class Found(val cities: List<City>) : CitySearch
    data object Failed : CitySearch
}

/** Weather, the back page, the Sunday edition and the reader's choices for them. */
class ExtrasViewModel(app: Application) : AndroidViewModel(app) {

    private val extras = Extras(app)
    private val prefs = app.getSharedPreferences("hinge_times", Context.MODE_PRIVATE)
    /** One writer at a time, so quick taps in a puzzle are saved in order. */
    private val saving = Mutex()

    private val _parts = MutableStateFlow(
        PaperParts(
            on = Part.entries.filter { prefs.getBoolean("part.$it", it.on) }.toSet(),
            sign = Sign.entries.firstOrNull { it.name == prefs.getString("sign", null) },
            level = SudokuLevel.entries.firstOrNull { it.name == prefs.getString("sudokuLevel", null) } ?: SudokuLevel.MEDIUM,
            city = prefs.getString("city", null)?.split('\t')?.takeIf { it.size == 6 }?.let { c ->
                runCatching { City(c[0], c[1], c[2], c[3].toDouble(), c[4].toDouble(), c[5]) }.getOrNull()
            },
        )
    )
    val parts: StateFlow<PaperParts> = _parts.asStateFlow()

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    private val _weather = MutableStateFlow<List<Weather>>(emptyList())
    val weather: StateFlow<List<Weather>> = _weather.asStateFlow()

    private val _events = MutableStateFlow<List<PastEvent>>(emptyList())
    val events: StateFlow<List<PastEvent>> = _events.asStateFlow()

    private val _filled = MutableStateFlow<Map<String, String>>(emptyMap())
    /** What the reader has filled in, by puzzle key. */
    val filled: StateFlow<Map<String, String>> = _filled.asStateFlow()

    private var read: Map<String, Long> = emptyMap()
    private var starTimes: Map<String, Long> = emptyMap()

    private val _sunday = MutableStateFlow<SundayEdition?>(null)
    val sunday: StateFlow<SundayEdition?> = _sunday.asStateFlow()
    private var sundayMade: LocalDate? = null

    private var weatherAt = 0L
    private var eventsFor: LocalDate? = null
    private var fetching: Job? = null

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val oldest = LocalDate.now().minusDays(8).toString()
                // Keys are "sudoku 2026-12-30 MEDIUM" and "crossword 2026-12-30".
                _filled.value = extras.loadPuzzles().filterKeys { (it.split(' ').getOrNull(1) ?: "") >= oldest }
                val month = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
                read = extras.loadRead().filterValues { it > month } + read
                starTimes = extras.loadStarTimes() + starTimes
                _parts.value.city?.let { c -> extras.savedWeather(c).let { (days, at) -> _weather.value = days; weatherAt = at } }
                extras.savedEvents(_today.value).let { if (it.isNotEmpty()) { _events.value = it; eventsFor = _today.value } }
            }
            refresh()
            while (true) {
                delay(60_000)
                if (LocalDate.now() != _today.value) refresh()
            }
        }
    }

    /** Brings the date, weather and history up to date when they need it. Quiet when there is no connection. */
    fun refresh() {
        val now = LocalDate.now()
        if (now != _today.value) {
            _today.value = now
            _events.value = emptyList()
        }
        if (fetching?.isActive == true) return
        val p = _parts.value
        fetching = viewModelScope.launch {
            val city = p.city
            if (city != null && Part.WEATHER in p && System.currentTimeMillis() - weatherAt > 60 * 60 * 1000L) quietly {
                val days = extras.weather(city)
                if (_parts.value.city == city) { _weather.value = days; weatherAt = System.currentTimeMillis() }
            }
            if (Part.ON_THIS_DAY in p && eventsFor != now) quietly {
                _events.value = extras.events(now)
                eventsFor = now
            }
        }
    }

    private suspend fun quietly(block: suspend () -> Unit) {
        try { block() } catch (e: CancellationException) { throw e } catch (_: Exception) { }
    }

    fun setPart(part: Part, on: Boolean) {
        _parts.value = _parts.value.let { it.copy(on = if (on) it.on + part else it.on - part) }
        prefs.edit().putBoolean("part.$part", on).apply()
        if (on) refresh()
    }

    fun setSign(s: Sign) {
        _parts.value = _parts.value.copy(sign = s)
        prefs.edit().putString("sign", s.name).apply()
    }

    fun setLevel(l: SudokuLevel) {
        _parts.value = _parts.value.copy(level = l)
        prefs.edit().putString("sudokuLevel", l.name).apply()
    }

    private val _search = MutableStateFlow<CitySearch>(CitySearch.Idle)
    val search: StateFlow<CitySearch> = _search.asStateFlow()

    fun findCity(name: String) {
        if (name.trim().length < 2) return
        viewModelScope.launch {
            _search.value = CitySearch.Searching
            _search.value = runCatching { CitySearch.Found(extras.findCity(name)) }.getOrDefault(CitySearch.Failed)
        }
    }

    fun searchDone() { _search.value = CitySearch.Idle }

    fun setCity(c: City) {
        _parts.value = _parts.value.copy(city = c)
        prefs.edit().putString("city", listOf(c.name, c.region, c.country, c.lat, c.lon, c.zone).joinToString("\t")).apply()
        _weather.value = emptyList()
        weatherAt = 0L
        fetching?.cancel()
        fetching = null
        refresh()
    }

    fun fill(key: String, value: String) {
        _filled.value = _filled.value + (key to value)
        viewModelScope.launch(Dispatchers.IO) { saving.withLock { extras.savePuzzles(_filled.value) } }
    }

    /** A story whose page stayed open for a few seconds. */
    fun noteRead(ids: Collection<String>) {
        val fresh = ids.filter { it !in read }
        if (fresh.isEmpty()) return
        val now = System.currentTimeMillis()
        read = read + fresh.associateWith { now }
        viewModelScope.launch(Dispatchers.IO) { saving.withLock { extras.saveRead(read) } }
    }

    fun noteStar(id: String, starred: Boolean) {
        starTimes = if (starred) starTimes + (id to System.currentTimeMillis()) else starTimes - id
        viewModelScope.launch(Dispatchers.IO) { saving.withLock { extras.saveStarTimes(starTimes) } }
    }

    /** Makes the Sunday edition, once a day, so it doesn't change while it is being read. False when there is nothing for it. */
    fun makeSunday(articles: List<Article>, starred: List<Article>): Boolean {
        if (_sunday.value == null || sundayMade != LocalDate.now()) {
            _sunday.value = Sunday.build(articles, starred, read, starTimes, System.currentTimeMillis())
            sundayMade = LocalDate.now()
        }
        return _sunday.value != null
    }
}
