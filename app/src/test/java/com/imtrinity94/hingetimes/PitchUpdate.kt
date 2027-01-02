package com.imtrinity94.hingetimes

import android.content.Context
import android.os.Bundle
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.imtrinity94.hingetimes.data.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h900dp-xhdpi")
class PitchUpdate {
    @get:Rule val rule = createEmptyComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<Context>()
    private val server = ServerSocket(0, 50, java.net.InetAddress.getByName("127.0.0.1"))
    private val hits = AtomicInteger()
    @Volatile private var items = listOf("Apples", "Bridges")
    private val root get() = "http://127.0.0.1:${server.localPort}"
    private val pool = Executors.newCachedThreadPool()

    @Before fun serve() {
        pool.execute {
            while (!server.isClosed) { val so = runCatching { server.accept() }.getOrNull() ?: break; pool.execute { runCatching { so.use(::answer) } } }
        }
    }
    private fun answer(so: java.net.Socket) {
        val r = so.getInputStream().bufferedReader(); val path = r.readLine().split(" ")[1]
        while (r.readLine().isNotEmpty()) Unit
        var b = ByteArray(0); var code = "500 Oops"
        if (path == "/good") {
            hits.incrementAndGet(); Thread.sleep(700); code = "200 OK"
            b = ("<rss version=\"2.0\"><channel><title>Good</title><link>https://good.invalid</link>" + items.mapIndexed { i, t ->
                "<item><title>$t today</title><link>https://good.invalid/$t</link><guid>$t</guid><pubDate>Sat, 02 Jan 2027 0${i + 1}:00:00 GMT</pubDate><description>A long enough sentence about $t.</description></item>" }.joinToString("") + "</channel></rss>").toByteArray()
        }
        so.getOutputStream().run { write("HTTP/1.1 $code\r\nContent-Type: text/xml\r\nContent-Length: ${b.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(b); flush() }
    }
    @After fun stop() { server.close(); pool.shutdownNow() }

    private fun provider(caller: String?) = Robolectric.setupContentProvider(StoriesProvider::class.java, "com.imtrinity94.hingetimes.stories").also { Shadows.shadowOf(it).setCallingPackage(caller) }
    private fun Bundle.show() = "fresh ${getInt("fresh")} failed ${getInt("failed")} feeds ${getInt("feeds")} late ${getBoolean("late")}"
    private fun settle() = repeat(12) { Thread.sleep(150); rule.waitForIdle() }
    private fun seed() {
        val good = Feed("$root/good", "Good", "https://good.invalid"); val bad = Feed("$root/bad", "Bad", "https://bad.invalid")
        FeedRepository(app).run {
            saveFeeds(listOf(good, bad))
            saveArticles(listOf(Article("old", bad.feedUrl, "Bad", "An older story", "https://bad.invalid/1", 1000, "", listOf(Block.Para("Still here."))),
                Article("Apples", good.feedUrl, "Good", "Apples today", "https://good.invalid/a", 2000, "", listOf(Block.Para("Apples.")))))
        }
    }

    @Test fun refused() {
        seed()
        assertNull(provider("com.example.other").call("update", null, null))
        assertNull(provider("com.imtrinity94.pitch").call("other", null, null))
        assertEquals(0, hits.get())
    }

    @Test fun closedApp() {
        seed()
        val p = provider("com.imtrinity94.pitch")
        val two = (1..2).map { pool.submit(Callable { p.call("update", null, null)!!.show() }) }.map { it.get() }
        println("LIVE closed $two hits ${hits.get()}")
        assertEquals(List(2) { "fresh 1 failed 1 feeds 2 late false" }, two)
        assertEquals(1, hits.get())
        p.query(android.net.Uri.parse("content://x"), null, null, null, null)!!.use { c ->
            val ids = buildList { while (c.moveToNext()) add(c.getString(0)) }
            println("LIVE rows $ids updated ${c.extras.getLong("updated")}")
            assertEquals(listOf("Bridges", "Apples", "old"), ids)
            assertTrue(System.currentTimeMillis() - c.extras.getLong("updated") < 60_000)
        }
    }

    @Test fun storyOpen() {
        seed()
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        settle()
        lateinit var vm: AppViewModel
        scenario.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
        scenario.onActivity { vm.openArticle("Apples") }
        settle()
        val before = vm.articles.value; val page = vm.page.value
        items = listOf("Apples", "Bridges", "Clocks")
        val p = provider("com.imtrinity94.pitch")
        val got = pool.submit(Callable { p.call("update", null, null)!!.show() }).get()
        settle()
        println("LIVE open $got waiting ${vm.waiting.value?.fresh} page $page ${vm.page.value}")
        assertSame(before, vm.articles.value); assertEquals(page, vm.page.value); assertEquals(1, vm.waiting.value?.fresh)
        assertTrue(FeedRepository(app).loadArticles().any { it.id == "Clocks" })
        rule.onAllNodes(hasText("1 new stor", substring = true)).onFirst().assertExists()
        // A tap on the new headline in Pitch.
        scenario.onActivity { vm.openArticle("Clocks") }
        settle()
        println("LIVE tapped page ${vm.page.value} jump ${vm.jumpTo.value} first ${vm.articles.value.first().id}")
        assertNull(vm.waiting.value); assertNull(vm.jumpTo.value); assertEquals("Clocks", vm.articles.value.first().id)
        // Removing a source must not bring the old edition back.
        scenario.onActivity { vm.unsubscribe(vm.feeds.value.first { f -> f.title == "Bad" }) }
        settle()
        assertEquals(listOf("Clocks", "Bridges", "Apples"), FeedRepository(app).loadArticles().map { it.id })
    }
}
