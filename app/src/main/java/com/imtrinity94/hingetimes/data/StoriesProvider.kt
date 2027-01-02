package com.imtrinity94.hingetimes.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.res.Configuration
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import com.imtrinity94.hingetimes.ui.theme.PaperTheme
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Lets the Uppermost and Pitch home screens show the latest edition's headlines, and ask for a new edition.
 * They can read titles, summaries, links, sources, dates and lead pictures of the front edition, and how the paper is set, and change none of it.
 * Any other app gets nothing.
 */
class StoriesProvider : ContentProvider() {
    override fun onCreate() = true

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? {
        if (callingPackage !in LAUNCHERS) return null
        val c = context ?: return null
        val prefs = c.getSharedPreferences("hinge_times", Context.MODE_PRIVATE)
        val repo = FeedRepository(c)
        val tone = prefs.getString("tone", null) ?: PictureTone.SOFT.name
        // A source can have its own picture setting.
        val tones = repo.loadFeeds().associate { it.feedUrl to it.tone?.name }
        val rows = MatrixCursor(arrayOf("id", "title", "dek", "link", "source", "date", "picture", "tone"))
        repo.loadArticles().take(60).forEach { rows.addRow(arrayOf<Any>(it.id, it.title, it.dek, it.link, it.source, it.dateMillis, it.blocks.filterIsInstance<Block.Image>().firstOrNull()?.url.orEmpty(), tones[it.feedUrl] ?: tone)) }
        // How the paper is set, so the headlines can look the same outside.
        rows.extras = Bundle().apply {
            // The home screens know Paper, Sepia and Night, so Auto is sent as the one in use now.
            val dark = c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            val theme = PaperTheme.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: PaperTheme.AUTO
            putString("theme", theme.resolve(dark).name)
            putString("font", prefs.getString("font", null) ?: "TIMES")
            putFloat("textScale", prefs.getFloat("textScale", 1f))
            putLong("updated", prefs.getLong("updatedAt", 0L))
        }
        return rows
    }

    /**
     * "update" fetches new stories, as the Update button does, and answers once they are saved: "fresh" (new stories),
     * "failed" (sources not reached) and "feeds" (sources in all). After 45 seconds it answers with "late" set and every
     * source counted as failed; the update itself carries on.
     */
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        if (method != "update" || callingPackage !in LAUNCHERS) return null
        val c = context ?: return null
        val feeds = FeedRepository(c).loadFeeds()
        if (feeds.isEmpty()) return answer(0, 0, 0)
        val edition = runCatching { runBlocking { withTimeoutOrNull(45_000) { Updater.start(c, feeds).await() } } }
            .getOrElse { return answer(0, feeds.size, feeds.size) }
            ?: return answer(0, feeds.size, feeds.size).apply { putBoolean("late", true) }
        return answer(edition.fresh, edition.failed.size, edition.feeds)
    }

    private fun answer(fresh: Int, failed: Int, feeds: Int) = Bundle().apply {
        putInt("fresh", fresh)
        putInt("failed", failed)
        putInt("feeds", feeds)
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    private companion object { val LAUNCHERS = setOf("com.imtrinity94.uppermost", "com.imtrinity94.pitch") }
}
