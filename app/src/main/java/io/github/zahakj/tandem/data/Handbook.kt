package io.github.zahakj.tandem.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.Executors

/*
 * The Handbook's pages, from the APK's assets (packed at build time from docs/guide by app/build.gradle.kts's
 * packHandbook): the index (docs/guide/README.md's sections and pages), each page parsed once (HandbookDoc.kt), search
 * across all of them, and the place each page was left at. A page translated into Tandem's language
 * (docs/i18n/<language>/guide/<page>.md) is read instead of the English one; any other page stays in English. A
 * translated page shows the pictures taken in its language (site/assets/screenshots/<language>/…) where there are
 * some, and the English ones elsewhere.
 */
object Handbook {
    private const val ROOT = "handbook"
    private lateinit var app: Context

    private val parsed = HashMap<String, HbPage>()
    private var slugsCache: Set<String>? = null
    private val langsCache = HashMap<String, Set<String>>()
    private var searchCache: Pair<String, HbSearch>? = null
    private val indexCache = HashMap<String, List<HandbookMd.Section>>()

    fun init(ctx: Context) { if (!::app.isInitialized) app = ctx.applicationContext; Places.init(app) }

    /** Every page there is (in English, which every page has). */
    fun slugs(): Set<String> = slugsCache ?: synchronized(this) {
        (runCatching { app.assets.list("$ROOT/en") }.getOrNull().orEmpty()).filter { it.endsWith(".md") && it != "README.md" }
            .map { it.removeSuffix(".md") }.toSet().also { slugsCache = it }
    }

    /** The pages written in [lang] ("ar", "zh-CN"…). */
    private fun pagesIn(lang: String): Set<String> = synchronized(langsCache) {
        langsCache.getOrPut(lang) { runCatching { app.assets.list("$ROOT/$lang") }.getOrNull().orEmpty().map { it.removeSuffix(".md") }.toSet() }
    }

    /** The folder of the handbook for Tandem's [locale]: "ar", "zh-CN", or "en" for English and languages without one. */
    fun langFor(locale: java.util.Locale): String = when {
        locale.language == "zh" -> "zh-CN"
        locale.language == "pt" -> "pt-BR"
        else -> locale.language
    }

    private val assetsThere = HashMap<String, Boolean>()

    /** Whether the APK has [path] (a picture taken in a page's language, say). */
    private fun hasAsset(path: String): Boolean = synchronized(assetsThere) {
        assetsThere.getOrPut(path) { runCatching { app.assets.open(path).close() }.isSuccess }
    }

    private fun read(path: String): String? = runCatching { app.assets.open(path).use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()

    /** [slug] in [lang] if it is translated, else in English. Blocking: parsed on first use, then kept. */
    fun page(slug: String, lang: String): HbPage? {
        val use = if (lang != "en" && slug in pagesIn(lang)) lang else "en"
        val key = "$use/$slug"
        synchronized(parsed) { parsed[key]?.let { return it } }
        val src = read("$ROOT/$use/$slug.md") ?: return null
        val dir = if (use == "en") "docs/guide" else "docs/i18n/$use/guide"
        val page = HandbookMd.parse(src, slug, use, dir, slugs()) { HandbookMd.localPicture(it, use, ::hasAsset) }
        synchronized(parsed) { parsed[key] = page }
        return page
    }

    /** The sections and pages, from the README in [lang] when there is one. Blocking. */
    fun index(lang: String): List<HandbookMd.Section> = synchronized(indexCache) { indexCache[lang] } ?: readIndex(lang).also { synchronized(indexCache) { indexCache[lang] = it } }

    private fun readIndex(lang: String): List<HandbookMd.Section> {
        val slugs = slugs()
        val local = if (lang != "en" && "README" in pagesIn(lang)) read("$ROOT/$lang/README.md") else null
        val en = HandbookMd.index(read("$ROOT/en/README.md").orEmpty(), slugs)
        val mine = local?.let { HandbookMd.index(it, slugs, "docs/i18n/$lang/guide") }
        // The English README decides what is where; a translated one only names things.
        val listed = en.flatMap { s -> s.entries.map { it.slug } }.toSet()
        val rest = slugs.filter { it !in listed }.sorted().mapNotNull { s -> page(s, "en")?.let { HandbookMd.Entry(s, it.title, HandbookMd.plain(it.lede)) } }
        val sections = en.mapIndexed { i, s ->
            val t = mine?.getOrNull(i)
            HandbookMd.Section(t?.title ?: s.title, s.entries.map { e -> t?.entries?.firstOrNull { it.slug == e.slug } ?: e })
        }
        return if (rest.isEmpty()) sections else sections + HandbookMd.Section("", rest)
    }

    /** Every page, read for search. Blocking the first time (about 25 pages). */
    fun search(lang: String): HbSearch {
        searchCache?.let { (l, s) -> if (l == lang) return s }
        val s = HbSearch(slugs().sorted().mapNotNull { page(it, lang) })
        searchCache = lang to s
        return s
    }

    /** Where every page goes in the reading order: the index's order. */
    fun order(lang: String): List<String> = index(lang).flatMap { s -> s.entries.map { it.slug } }

    /** The section a page is in (its English title, which picks its colour and icon). */
    fun sectionOf(slug: String): String? = index("en").firstOrNull { s -> s.entries.any { it.slug == slug } }?.title

    // --- Pictures -----------------------------------------------------------------------------------------------------

    private val pictures = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** The picture at [asset], decoded to at most [maxWidth] px wide. Blocking. */
    fun picture(asset: String, maxWidth: Int): Bitmap? {
        val key = "$asset@$maxWidth"
        pictures.get(key)?.let { return it }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { app.assets.open(asset).use { BitmapFactory.decodeStream(it, null, bounds) } }
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidth) sample *= 2
        val bmp = runCatching { app.assets.open(asset).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } }.getOrNull()
        return bmp?.also { pictures.put(key, it) }
    }

    /** A picture's width over its height, from its header alone; null when it can't be read. */
    fun aspect(asset: String): Float? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { app.assets.open(asset).use { BitmapFactory.decodeStream(it, null, bounds) } }
        return if (bounds.outWidth > 0 && bounds.outHeight > 0) bounds.outWidth / bounds.outHeight.toFloat() else null
    }

    // --- Where you left off -------------------------------------------------------------------------------------------

    @Serializable
    data class Place(val item: Int = 0, val offset: Int = 0)

    @Serializable
    private data class Saved(val last: String? = null, val places: Map<String, Place> = emptyMap())

    /** The page last read and the place in each page, kept in handbook.json. */
    object Places {
        private val json = Json { ignoreUnknownKeys = true }
        private val writer = Executors.newSingleThreadExecutor()
        private var file: File? = null
        private var saved by mutableStateOf(Saved())

        fun init(ctx: Context) {
            if (file != null) return
            val f = File(ctx.filesDir, "handbook.json")
            file = f
            saved = SafeJson.read<Saved>(f, json) { Saved() }
        }

        /** The page read last, if any. */
        val last: String? get() = saved.last

        fun of(slug: String): Place? = saved.places[slug]

        fun set(slug: String, place: Place) {
            if (saved.last == slug && saved.places[slug] == place) return
            saved = saved.copy(last = slug, places = saved.places + (slug to place))
            val snapshot = saved
            val f = file ?: return
            writer.execute {
                val tmp = File(f.path + ".tmp")
                runCatching { tmp.writeText(json.encodeToString(Saved.serializer(), snapshot)); tmp.renameTo(f) }
            }
        }
    }
}
