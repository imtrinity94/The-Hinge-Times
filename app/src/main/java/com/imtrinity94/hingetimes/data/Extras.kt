package com.imtrinity94.hingetimes.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/** A place chosen for the weather, sunrise and sunset. */
data class City(val name: String, val region: String, val country: String, val lat: Double, val lon: Double, val zone: String) {
    /** The United States reads its weather in Fahrenheit. */
    val fahrenheit: Boolean get() = country == "US"
}

data class Weather(val date: LocalDate, val high: Int, val low: Int, val code: Int)

/** The kinds of weather the paper has a picture for. */
enum class Sky { SUN, SUN_AND_CLOUD, CLOUD, FOG, RAIN, SNOW, THUNDER }

/** The sky and its description for one of the World Meteorological Organization's weather codes. */
fun skyFor(code: Int): Pair<Sky, String> = when (code) {
    0 -> Sky.SUN to "clear sky"
    1 -> Sky.SUN to "mostly clear"
    2 -> Sky.SUN_AND_CLOUD to "some cloud"
    3 -> Sky.CLOUD to "overcast"
    45, 48 -> Sky.FOG to "fog"
    in 51..57 -> Sky.RAIN to "drizzle"
    in 61..67 -> Sky.RAIN to "rain"
    in 71..77 -> Sky.SNOW to "snow"
    in 80..82 -> Sky.RAIN to "showers"
    85, 86 -> Sky.SNOW to "snow showers"
    in 95..99 -> Sky.THUNDER to "thunderstorms"
    else -> Sky.CLOUD to "changeable"
}

/** One event in history. [url] is its Wikipedia article. */
data class PastEvent(val year: Int, val text: String, val url: String?)

/**
 * The parts of the paper that aren't stories: weather (Open-Meteo), On this day (Wikipedia), and what is kept
 * on the phone for them. Each answer is kept, so the paper opens with it and works without a connection.
 */
class Extras(context: Context) {

    private val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    private val weatherFile = File(context.filesDir, "weather.json")
    private val pastFile = File(context.filesDir, "onthisday.json")
    private val puzzlesFile = File(context.filesDir, "puzzles.json")
    private val readFile = File(context.filesDir, "read.json")
    private val starTimesFile = File(context.filesDir, "startimes.json")

    private fun get(url: String): String {
        val req = Request.Builder().url(url)
            .header("User-Agent", "TheHingeTimes/0.17 (Android feed reader; https://the-hinge-times.vercel.app)")
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            return resp.body?.string().orEmpty()
        }
    }

    // ---------- weather ----------

    suspend fun findCity(name: String): List<City> = withContext(Dispatchers.IO) {
        val o = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=8&language=en&format=json&name=" + Uri.encode(name.trim())))
        val arr = o.optJSONArray("results") ?: JSONArray()
        (0 until arr.length()).map { arr.getJSONObject(it) }.map {
            City(
                it.getString("name"), listOf(it.optString("admin1"), it.optString("country")).filter(String::isNotBlank).joinToString(", "),
                it.optString("country_code"), it.getDouble("latitude"), it.getDouble("longitude"), it.optString("timezone", "UTC"),
            )
        }
    }

    /** Two decimals place a city to about a kilometre, which is all a forecast needs. */
    private fun at(city: City) = String.format(Locale.ROOT, "latitude=%.2f&longitude=%.2f", city.lat, city.lon)

    fun savedWeather(city: City): Pair<List<Weather>, Long> = runCatching {
        val o = JSONObject(weatherFile.readText())
        if (o.getString("at") != at(city)) return emptyList<Weather>() to 0L
        parseWeather(o.getJSONObject("answer")) to o.getLong("time")
    }.getOrDefault(emptyList<Weather>() to 0L)

    suspend fun weather(city: City): List<Weather> = withContext(Dispatchers.IO) {
        val unit = if (city.fahrenheit) "&temperature_unit=fahrenheit" else ""
        val answer = JSONObject(
            get("https://api.open-meteo.com/v1/forecast?${at(city)}&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=3$unit")
        )
        val days = parseWeather(answer)
        weatherFile.writeText(JSONObject().put("at", at(city)).put("time", System.currentTimeMillis()).put("answer", answer).toString())
        days
    }

    private fun parseWeather(o: JSONObject): List<Weather> {
        val d = o.getJSONObject("daily")
        val time = d.getJSONArray("time")
        return (0 until time.length()).mapNotNull { i ->
            runCatching {
                Weather(
                    LocalDate.parse(time.getString(i)), d.getJSONArray("temperature_2m_max").getDouble(i).roundToInt(),
                    d.getJSONArray("temperature_2m_min").getDouble(i).roundToInt(), d.getJSONArray("weather_code").getInt(i),
                )
            }.getOrNull()
        }
    }

    // ---------- on this day ----------

    private fun dayKey(date: LocalDate) = String.format(Locale.ROOT, "%02d/%02d", date.monthValue, date.dayOfMonth)

    fun savedEvents(date: LocalDate): List<PastEvent> = runCatching {
        val o = JSONObject(pastFile.readText())
        if (o.getString("day") != dayKey(date)) return emptyList()
        val arr = o.getJSONArray("events")
        (0 until arr.length()).map { arr.getJSONObject(it) }.map { PastEvent(it.getInt("year"), it.getString("text"), it.optString("url").ifBlank { null }) }
    }.getOrDefault(emptyList())

    /** Wikipedia's own pick of events for the day: short ones first choice, spread over the years, oldest first. */
    suspend fun events(date: LocalDate): List<PastEvent> = withContext(Dispatchers.IO) {
        val arr = JSONObject(get("https://en.wikipedia.org/api/rest_v1/feed/onthisday/selected/" + dayKey(date))).getJSONArray("selected")
        val all = (0 until arr.length()).map { arr.getJSONObject(it) }.mapNotNull { o ->
            val text = o.optString("text").replace(Regex("\\s*\\((pictured|[^)]* pictured)\\)"), "").replace(Regex("\\s+"), " ").trim()
            val url = o.optJSONArray("pages")?.optJSONObject(0)?.optJSONObject("content_urls")?.optJSONObject("mobile")?.optString("page")
            if (text.isEmpty() || !o.has("year")) null else PastEvent(o.getInt("year"), text, url?.ifBlank { null })
        }
        val list = pickEvents(all)
        val out = JSONArray()
        list.forEach { out.put(JSONObject().put("year", it.year).put("text", it.text).put("url", it.url.orEmpty())) }
        pastFile.writeText(JSONObject().put("day", dayKey(date)).put("events", out).toString())
        list
    }

    // ---------- kept on the phone ----------

    private fun loadMap(f: File): Map<String, String> = runCatching {
        val o = JSONObject(f.readText())
        o.keys().asSequence().associateWith { o.getString(it) }
    }.getOrDefault(emptyMap())

    private fun saveMap(f: File, m: Map<String, String>) {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, v) }
        f.writeText(o.toString())
    }

    /** What the reader has filled in, by puzzle key. */
    fun loadPuzzles(): Map<String, String> = loadMap(puzzlesFile)
    fun savePuzzles(m: Map<String, String>) = saveMap(puzzlesFile, m)

    /** When each story was read, and when each was starred, by story id. For the Sunday edition only. */
    fun loadRead(): Map<String, Long> = loadMap(readFile).mapValues { it.value.toLongOrNull() ?: 0L }
    fun saveRead(m: Map<String, Long>) = saveMap(readFile, m.mapValues { it.value.toString() })
    fun loadStarTimes(): Map<String, Long> = loadMap(starTimesFile).mapValues { it.value.toLongOrNull() ?: 0L }
    fun saveStarTimes(m: Map<String, Long>) = saveMap(starTimesFile, m.mapValues { it.value.toString() })
}

/** Up to five events short enough for the page, spread evenly over the years. */
internal fun pickEvents(all: List<PastEvent>): List<PastEvent> {
    val fit = all.filter { it.text.length <= 170 }.ifEmpty { all }.sortedBy { it.year }
    if (fit.size <= 5) return fit
    return (0 until 5).map { fit[it * (fit.size - 1) / 4] }.distinct()
}
