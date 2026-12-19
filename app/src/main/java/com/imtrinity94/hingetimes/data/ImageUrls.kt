package com.imtrinity94.hingetimes.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.nodes.Element

/**
 * Picks the right address for a picture in an article.
 *
 * Many news sites (Android Police, XDA and others on image CDNs, WordPress's Photon) put a *cropped*
 * version in the page: a fixed-shape slice of the picture made for their own layout, e.g. a landscape strip
 * out of a tall phone screenshot. The paper shows pictures whole, so it asks for the uncropped picture
 * instead, and prefers the largest version a srcset offers.
 */
object ImageUrls {
    private val cropFits = setOf("crop", "fill", "cover", "facearea")
    private val cropParams = listOf("fit", "crop", "resize", "h", "height", "dpr", "rect", "ar", "fp-x", "fp-y", "fp-z", "fp-debug")

    /** True when the address asks the server for a cropped slice of the picture. */
    fun isCropped(url: String): Boolean {
        val u = url.toHttpUrlOrNull() ?: return false
        return u.queryParameter("fit")?.lowercase() in cropFits ||
            u.queryParameter("crop") != null || u.queryParameter("resize") != null || u.queryParameter("rect") != null
    }

    /** The same picture without the cropping instructions (a width limit, if any, is kept). */
    fun uncrop(url: String): String {
        if (!isCropped(url)) return url
        val u = url.toHttpUrlOrNull() ?: return url
        val b = u.newBuilder()
        cropParams.forEach { b.removeAllQueryParameters(it) }
        return b.build().toString()
    }

    /** The largest candidate in the srcset of the <img> or of its <picture>'s <source> elements, if any. */
    fun largestFromSrcset(img: Element): String? {
        val sets = buildList {
            add(img.attr("data-srcset")); add(img.attr("srcset"))
            img.parent()?.takeIf { it.tagName() == "picture" }?.select("source")?.forEach {
                add(it.attr("data-srcset")); add(it.attr("srcset"))
            }
        }.filter { it.isNotBlank() }
        var best: Pair<String, Float>? = null
        for (set in sets) {
            // Candidates are "address 800w" or "address 2x", separated by a comma and a space.
            for (cand in set.split(Regex(""",\s+"""))) {
                val parts = cand.trim().split(Regex("""\s+"""))
                val raw = parts.firstOrNull()?.trim()?.trimEnd(',') ?: continue
                val abs = if (raw.startsWith("//")) "https:$raw"
                else runCatching { java.net.URI(img.baseUri()).resolve(raw).toString() }.getOrDefault(raw)
                if (!abs.startsWith("http")) continue
                val d = parts.getOrNull(1).orEmpty()
                val score = when {
                    d.endsWith("w") -> d.dropLast(1).toFloatOrNull() ?: 1f
                    d.endsWith("x") -> (d.dropLast(1).toFloatOrNull() ?: 1f) * 1000f
                    else -> 1f
                }
                if (best == null || score > best.second) best = abs to score
            }
        }
        return best?.first
    }
}
