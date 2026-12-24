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

/**
 * Lets the Uppermost and Pitch home screens show the latest edition's headlines, read on the phone without the internet.
 * Read-only: titles, summaries, links, sources, dates and lead pictures of the front edition, and how the paper is set. Any other app gets nothing.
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
        }
        return rows
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    private companion object { val LAUNCHERS = setOf("com.imtrinity94.uppermost", "com.imtrinity94.pitch") }
}
