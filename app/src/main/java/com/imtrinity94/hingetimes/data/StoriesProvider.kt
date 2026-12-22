package com.imtrinity94.hingetimes.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri

/**
 * Lets the Uppermost and Pitch home screens show the latest edition's headlines, read on the phone without the internet.
 * Read-only: titles, summaries, links, sources, dates and lead pictures of the front edition. Any other app gets nothing.
 */
class StoriesProvider : ContentProvider() {
    override fun onCreate() = true

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? {
        if (callingPackage !in LAUNCHERS) return null
        val rows = MatrixCursor(arrayOf("id", "title", "dek", "link", "source", "date", "picture"))
        FeedRepository(context ?: return null).loadArticles().take(60).forEach { rows.addRow(arrayOf<Any>(it.id, it.title, it.dek, it.link, it.source, it.dateMillis, it.blocks.filterIsInstance<Block.Image>().firstOrNull()?.url.orEmpty())) }
        return rows
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    private companion object { val LAUNCHERS = setOf("com.imtrinity94.uppermost", "com.imtrinity94.pitch") }
}
