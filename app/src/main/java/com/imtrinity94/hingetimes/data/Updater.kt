package com.imtrinity94.hingetimes.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * One finished update. [articles] is the whole new edition, already saved, or empty when nothing could be fetched
 * (the saved edition then stays as it was). [fresh] counts the stories the saved edition didn't have before.
 */
class Edition(val articles: List<Article>, val startedAt: Long, val fetchedAt: Long, val fresh: Int, val failed: List<Feed>, val feeds: Int)

/**
 * Fetches and saves new editions, for the app itself and for the home screens that ask through [StoriesProvider].
 * It belongs to the process, not to a screen, so it also works while the app isn't open, and two askers at the
 * same time get the same update.
 */
object Updater {
    private class Run(val feeds: List<Feed>, val job: Deferred<Edition>)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var running: Run? = null

    private val _editions = MutableSharedFlow<Edition>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    /** Every new edition, whoever asked for it. */
    val editions = _editions.asSharedFlow()

    /** Starts an update, or joins the one under way. After a change to the sources, a new one follows the old one. */
    @Synchronized
    fun start(context: Context, feeds: List<Feed>): Deferred<Edition> {
        val before = running?.takeIf { it.job.isActive }
        if (before != null && before.feeds == feeds) return before.job
        val app = context.applicationContext
        val job = scope.async {
            before?.job?.join()
            update(app, feeds)
        }
        running = Run(feeds, job)
        return job
    }

    private suspend fun update(app: Context, feeds: List<Feed>): Edition {
        val startedAt = System.currentTimeMillis()
        val repo = FeedRepository(app)
        // Read first: it also brings back the picture sizes already known, so they aren't looked up again.
        val had = repo.loadArticles().map { it.id }.toSet()
        val (fetched, failed) = repo.refresh(feeds)
        val now = System.currentTimeMillis()
        if (fetched.isEmpty()) return Edition(emptyList(), startedAt, now, 0, failed, feeds.size)
        // The sources are read again, because they may have changed meanwhile.
        val list = repo.editArticles { saved -> newEdition(fetched, saved, failed, repo.loadFeeds()) }
        app.getSharedPreferences("hinge_times", Context.MODE_PRIVATE).edit().putLong("updatedAt", now).apply()
        return Edition(list, startedAt, now, list.count { it.id !in had }, failed, feeds.size).also { _editions.tryEmit(it) }
    }
}

/** A source that couldn't be reached keeps the stories it had; one removed meanwhile stays out. */
internal fun newEdition(fetched: List<Article>, saved: List<Article>, failed: List<Feed>, sources: List<Feed>): List<Article> {
    val missed = failed.map { it.feedUrl }.toSet()
    val names = sources.associate { it.feedUrl to it.title }
    return (fetched + saved.filter { it.feedUrl in missed })
        .mapNotNull { a -> names[a.feedUrl]?.let { if (it == a.source) a else a.copy(source = it) } }
        .sortedByDescending { it.dateMillis }
}
