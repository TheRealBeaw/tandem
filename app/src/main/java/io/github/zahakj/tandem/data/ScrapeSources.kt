package io.github.zahakj.tandem.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Library
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.Normalizer
import java.util.zip.CRC32

// ---------------------------------------------------------------------------------------------------------------
// Network
// ---------------------------------------------------------------------------------------------------------------

class HttpError(val code: Int, val body: String, val retryAfter: String? = null) : IOException("HTTP $code")

/** Plain HTTPS GETs and POSTs. Every caller runs on Dispatchers.IO; nothing here touches the main thread. */
object Net {
    const val AGENT = "Tandem/0.2 (Android game frontend; open source)"

    /** POSTs [body] (JSON unless [contentType] says otherwise) and returns the answer as text. */
    fun post(url: String, body: String, headers: Map<String, String> = emptyMap(), contentType: String = "application/json"): String =
        String(bytes(url, headers + ("Content-Type" to contentType), 8 shl 20, body.toByteArray()))

    fun bytes(url: String, headers: Map<String, String> = emptyMap(), maxBytes: Int = 16 shl 20, post: ByteArray? = null, followRedirects: Boolean = true): ByteArray {
        var out: ByteArrayOutputStream? = null
        // Sized from the answer's length when it gives one: growing a buffer by doubling holds a big picture's bytes up
        // to three times over while it arrives.
        fetch(url, headers, maxBytes, post, followRedirects) { length -> ByteArrayOutputStream(if (length > 0) length.toInt() else 32 * 1024).also { out = it } }
        return out!!.toByteArray()
    }

    /**
     * Downloads [url] straight into [file] (a clip: never the whole of it in memory), at most [maxBytes]. A failed or
     * cancelled download leaves no file.
     */
    fun toFile(url: String, file: File, maxBytes: Int): Long = try {
        fetch(url, emptyMap(), maxBytes, null, true) { file.parentFile?.mkdirs(); java.io.FileOutputStream(file).buffered(64 * 1024) }
    } catch (e: Throwable) {
        file.delete()
        throw e
    }

    /** Fetches [url] into the stream [open] makes (given the answer's length, or -1); returns the bytes written. */
    private fun fetch(
        url: String, headers: Map<String, String>, maxBytes: Int, post: ByteArray?, followRedirects: Boolean,
        open: (Long) -> java.io.OutputStream,
    ): Long {
        // Private mode: nothing leaves the device (Offline.kt).
        io.github.zahakj.tandem.NetGate.check()
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 12_000
            c.readTimeout = 25_000
            c.instanceFollowRedirects = followRedirects
            c.setRequestProperty("User-Agent", AGENT)
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            if (post != null) {
                c.requestMethod = "POST"
                c.doOutput = true
                c.setFixedLengthStreamingMode(post.size)
                c.outputStream.use { it.write(post) }
            }
            val code = c.responseCode
            if (code !in 200..299) {
                val body = runCatching { c.errorStream?.bufferedReader()?.use { it.readText().take(300) } }.getOrNull().orEmpty()
                throw HttpError(code, body, c.getHeaderField("Retry-After"))
            }
            val length = c.contentLengthLong
            if (length > maxBytes) throw IOException("too large")
            var total = 0L
            open(length).use { out ->
                c.inputStream.use { input ->
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        if (Thread.currentThread().isInterrupted) throw IOException("cancelled")
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        total += n
                        if (total > maxBytes) throw IOException("too large")
                    }
                }
            }
            return total
        } finally {
            c.disconnect()
        }
    }

    fun text(url: String, headers: Map<String, String> = emptyMap()): String = String(bytes(url, headers, 8 shl 20))

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}

// ---------------------------------------------------------------------------------------------------------------
// Saving media
// ---------------------------------------------------------------------------------------------------------------

/**
 * Writes pictures and clips to ROMs/downloaded_media/<system>/<kind dir>/<file stem>.<ext>, scaled down first so
 * the library stays light, and remembers every file it wrote so "Clear downloaded media" only ever removes
 * Tandem's own downloads (never art from Cocoon, ES-DE or the user).
 */
object Media {
    private var manifest: File? = null
    private val lock = Any()
    private val decodeLock = Any()

    fun init(ctx: Context) { manifest = File(ctx.filesDir, "downloaded-media.txt") }

    fun dirFor(game: Game, kind: MediaKind): File =
        File(Library.romsDir, "downloaded_media/${game.platform.artIds.firstOrNull() ?: game.platform.id}/${kind.dir}")

    /** True when [game] already has this kind of media, from any frontend. */
    fun has(game: Game, kind: MediaKind): Boolean {
        kind.get(game.meta)?.let { if (File(it).isFile) return true }
        val names = when (kind) {
            MediaKind.Box -> listOf("icon", "covers", "box2dfront", "boxart")
            MediaKind.Hero -> listOf("hero", "fanart")
            MediaKind.Logo -> listOf("logo", "marquees", "wheel")
            MediaKind.Title -> listOf("screenshot_title", "titlescreens")
            MediaKind.Gameplay -> listOf("screenshot_gameplay", "screenshots")
            MediaKind.Video -> listOf("videos")
            MediaKind.Front -> listOf("box2dfront")
            MediaKind.Spine -> listOf("box2dside")
        }
        val stem = game.stem
        for (id in game.platform.artIds) for (d in names) {
            val dir = File(Library.romsDir, "downloaded_media/$id/$d")
            if (dirListing(dir).any { it == stem.lowercase() }) return true
        }
        return false
    }

    /**
     * True when [game]'s [kind] is a download an older Tandem shrank ([MediaKind.shrunkBefore]) and not the user's own
     * pick: a scrape fetches it again, sharper, as Find art does. Once fetched again it isn't, even if it came back
     * the same size (the source has it no bigger: [ScrapeMarks.checked]). Reads only the picture's header.
     */
    fun shrunk(game: Game, kind: MediaKind): Boolean {
        val m = game.meta
        if (kind.field in m.lockedFields || kind.maxPx <= kind.oldMaxPx) return false
        val f = kind.get(m)?.let(::File)?.takeIf { it.isFile } ?: return false
        if (ScrapeMarks.checked(game.key, kind, f)) return false
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { android.graphics.BitmapFactory.decodeFile(f.path, o) }
        return kind.shrunkBefore(o.outWidth, o.outHeight)
    }

    // Listing a folder for every game would be slow; cache each folder's file keys for a short while.
    private val listings = HashMap<String, Pair<Long, Set<String>>>()

    private fun dirListing(dir: File): Set<String> = synchronized(listings) {
        val now = System.currentTimeMillis()
        listings[dir.path]?.takeIf { now - it.first < 60_000 }?.second ?: run {
            val keys = dir.list().orEmpty().map { n ->
                val cut = n.indexOf("__")
                (if (cut > 0) n.substring(0, cut) else n.substringBeforeLast('.')).lowercase()
            }.toSet()
            listings[dir.path] = now to keys
            keys
        }
    }

    /**
     * Saves downloaded [data] for [game]. Pictures are decoded, scaled to the kind's size and re-encoded
     * (JPEG, or PNG when they have transparency); videos are saved as they are. Returns the file, or null when
     * the data isn't a usable picture or clip.
     */
    fun save(game: Game, kind: MediaKind, data: ByteArray, source: String? = null): File? =
        saveFile(game, kind, data)?.also { noteSource(it, source) }

    private fun saveFile(game: Game, kind: MediaKind, data: ByteArray): File? {
        val (bytes, ext) = if (kind == MediaKind.Video) {
            (clipExt(data) ?: return null).let { data to it }
        } else {
            // One picture at a time: a big download decodes to tens of megabytes, and several at once is a burst of
            // memory (and garbage collection) the screens feel.
            synchronized(decodeLock) { encodeScaled(data, kind.maxPx, cutFor(game, kind)) } ?: return null
        }
        return place(game, kind, ext) { it.writeBytes(bytes) }
    }

    /**
     * Saves a clip already downloaded to [file] (never held in memory: a clip can be tens of megabytes) for [game],
     * moving it into place. Null, and [file] deleted, when it isn't an MP4 or WebM.
     */
    fun saveClip(game: Game, file: File, source: String? = null): File? {
        val head = ByteArray(16)
        val n = runCatching { file.inputStream().use { it.read(head) } }.getOrDefault(-1)
        val ext = if (n > 0) clipExt(head.copyOf(n)) else null
        if (ext == null) { file.delete(); return null }
        return place(game, MediaKind.Video, ext) { tmp -> if (!file.renameTo(tmp)) { file.copyTo(tmp, overwrite = true); file.delete() } }
            ?.also { noteSource(it, source) }
    }

    private fun clipExt(d: ByteArray): String? = when {
        isMp4(d) -> "mp4"
        isWebm(d) -> "webm"
        else -> null
    }

    /**
     * Writes [game]'s [kind] as <file stem>.[ext] in its folder, through a temporary file. Another game's own pick
     * (art locked by hand, a pinned screen picture) is never replaced or deleted: two copies of a game with the same
     * name ("Zelda.xci" and "Zelda.nup") share a file stem, and the other one's goes beside it ([stemFor]).
     */
    private fun place(game: Game, kind: MediaKind, ext: String, write: (File) -> Unit): File? {
        val dir = dirFor(game, kind).apply { mkdirs() }
        val kept = keptByOthers(game.key)
        val stem = stemFor(dir, game.stem, game.file.extension, kept)
        val target = File(dir, "$stem.$ext")
        val tmp = File(dir, ".$stem.$ext.part")
        try { write(tmp) } catch (e: Exception) { tmp.delete(); throw e }
        // Drop our older copy in another format, so the art index never picks a stale one.
        dir.listFiles { f -> f.nameWithoutExtension == stem && f.name != target.name && f.path !in kept }?.forEach { it.delete() }
        if (!tmp.renameTo(target)) { tmp.delete(); return null }
        record(target)
        synchronized(listings) { listings.remove(dir.path) }
        // Often the same path as the picture it replaces: the screens drop what they kept of that one.
        io.github.zahakj.tandem.ui.Images.forget(target, game.key)
        return target
    }

    /** Pictures other games than [gameKey] keep as their own picks: art locked by hand and pinned screen pictures. */
    internal fun keptByOthers(gameKey: String, meta: Map<String, GameMeta> = Store.meta): Set<String> {
        val out = HashSet<String>()
        for ((key, m) in meta) {
            if (key == gameKey) continue
            for (k in MediaKind.entries) if (k.field in m.lockedFields) k.get(m)?.let(out::add)
            m.topArt?.let(out::add)
            m.bottomArt?.let(out::add)
        }
        return out
    }

    /**
     * The name (less its extension) to save a picture as in [dir] for a game whose file stem is [stem]: that stem,
     * unless a picture by that name is one another game keeps ([kept]); then the stem with the game file's extension
     * after "__" ("Zelda__nup"), which the art index still reads as the same game's.
     */
    internal fun stemFor(dir: File, stem: String, fileExt: String, kept: Set<String>): String {
        if (kept.isEmpty()) return stem
        val taken = dir.listFiles().orEmpty().any { it.nameWithoutExtension == stem && it.path in kept }
        return if (taken) "${stem}__${fileExt.lowercase().ifEmpty { "alt" }}" else stem
    }

    /** Copies a picture the user picked on the device. */
    fun saveLocal(game: Game, kind: MediaKind, data: ByteArray): File? = save(game, kind, data, FROM_DEVICE)

    /**
     * Saves a picture the user picked on the device for the art picker, beside the game's other art but in Tandem's
     * own folder (ROMs/tandem/art/games/<system>/<file name>__<time>.<ext>), at up to 3840 px a side, and never as
     * a download, so Clear downloaded media keeps it. Null when [data] isn't a picture.
     */
    fun saveYours(game: Game, data: ByteArray): File? {
        val (bytes, ext) = synchronized(decodeLock) { encodeScaled(data, 3840) } ?: return null
        val dir = ScreenArt.userDir(game).apply { mkdirs() }
        val target = File(dir, "${game.stem}__${System.currentTimeMillis()}.$ext")
        val tmp = File(dir, ".${target.name}.part")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(target)) { tmp.delete(); return null }
        noteSource(target, FROM_DEVICE)
        return target
    }

    /**
     * Saves a picture fetched for a system (SystemArtFetch) as [dir]/[stem].<ext>, scaled to at most [maxPx] on a side
     * (PNG when something in it is see-through, else JPEG) and listed with the other downloads, so Clear downloaded
     * media removes it too. Null when [data] isn't a picture.
     */
    fun saveSystemArt(dir: File, stem: String, data: ByteArray, maxPx: Int): File? {
        val (bytes, ext) = synchronized(decodeLock) { encodeScaled(data, maxPx) } ?: return null
        dir.mkdirs()
        val target = File(dir, "$stem.$ext")
        val tmp = File(dir, ".$stem.$ext.part")
        tmp.writeBytes(bytes)
        dir.listFiles { f -> f.nameWithoutExtension == stem && f.name != target.name && !f.name.startsWith(".") }?.forEach { it.delete() }
        if (!tmp.renameTo(target)) { tmp.delete(); return null }
        record(target)
        return target
    }

    private fun isMp4(d: ByteArray) = d.size > 12 && String(d, 4, 4, Charsets.US_ASCII) == "ftyp"

    /** Matroska / WebM files start with the EBML magic number (Steam trailers from LaunchBox are WebM). */
    private fun isWebm(d: ByteArray) = d.size > 4 && d[0] == 0x1A.toByte() && d[1] == 0x45.toByte() && d[2] == 0xDF.toByte() && d[3] == 0xA3.toByte()

    /**
     * What to keep of a physical-box picture: a box front or spine scan as it is, the front or the spine cut out of
     * a full wraparound scan (back, spine and front in one picture), and nothing when it is neither (a cover offered
     * as a spine). [Cut] gets the decoded picture's size and gives the columns to keep, all of them, or null to drop
     * it. Null for every other kind.
     */
    private fun cutFor(game: Game, kind: MediaKind): Cut? {
        if (!kind.packaging) return null
        val region = ScrapeConfig.settings.regionPref
        val spec = Packaging.of(game.systemIds, region)
        return Cut { w, h ->
            val wrap = spec?.let { Packaging.spineIn(w, h, it) }
            when {
                kind == MediaKind.Spine && Packaging.isSpineShaped(w, h) -> 0 until w
                kind == MediaKind.Spine -> wrap
                // A front: cut from a wraparound, else the scan as it is (unless it is a lone spine).
                wrap != null && spec != null -> Packaging.frontIn(w, h, spec, rightToLeft = region == Region.JP)
                Packaging.isSpineShaped(w, h) -> null
                else -> 0 until w
            }
        }
    }

    private fun interface Cut { fun columns(width: Int, height: Int): IntRange? }

    /**
     * Most pixels a picture is decoded at before it is scaled down (48 MB as ARGB). A 3840 x 2160 picture fits as it
     * is; anything bigger is decoded at half (or a quarter…) its size, so one huge download can never take the app's
     * memory with it.
     */
    internal const val MAX_DECODE_PIXELS = 12L shl 20

    /**
     * The power-of-two inSampleSize for a picture whose kept part is [w] x [h] px, kept at up to [maxPx] a side;
     * [wholeW] is the whole picture's width (it is decoded whole, also when only some of its columns are kept).
     */
    internal fun sampleFor(w: Int, h: Int, maxPx: Int, wholeW: Int = w): Int {
        var sample = 1
        while (maxOf(w, h) / (sample * 2) >= maxPx) sample *= 2
        while ((wholeW.toLong() / sample) * (h.toLong() / sample) > MAX_DECODE_PIXELS) sample *= 2
        return sample
    }

    private fun encodeScaled(data: ByteArray, maxPx: Int, cut: Cut? = null): Pair<ByteArray, String>? = try {
        encodeScaledOrThrow(data, maxPx, cut)
    } catch (e: OutOfMemoryError) {
        // A picture too big for the memory left is skipped like a broken one: never the end of the app.
        android.util.Log.w("Tandem", "Picture too big to decode (${data.size} bytes)")
        null
    } catch (e: RuntimeException) {
        // So is one the decoder chokes on.
        android.util.Log.w("Tandem", "Picture would not decode", e)
        null
    }

    private fun encodeScaledOrThrow(data: ByteArray, maxPx: Int, cut: Cut?): Pair<ByteArray, String>? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        // A wraparound is cut before it is scaled, so the spine keeps the detail the kind's size allows.
        val keep = cut?.let { it.columns(bounds.outWidth, bounds.outHeight) ?: return null }
        val keptW = keep?.let { it.last - it.first + 1 } ?: bounds.outWidth
        val sample = sampleFor(keptW, bounds.outHeight, maxPx, bounds.outWidth)
        val whole = BitmapFactory.decodeByteArray(data, 0, data.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val decoded = if (keep == null || keptW == bounds.outWidth) whole else {
            val x = (keep.first / sample).coerceIn(0, whole.width - 1)
            val w = (keptW / sample).coerceIn(1, whole.width - x)
            Bitmap.createBitmap(whole, x, 0, w, whole.height).also { if (it !== whole) whole.recycle() }
        }
        val longest = maxOf(decoded.width, decoded.height)
        val bmp = if (longest > maxPx) {
            val f = maxPx.toFloat() / longest
            Bitmap.createScaledBitmap(decoded, (decoded.width * f).toInt().coerceAtLeast(1), (decoded.height * f).toInt().coerceAtLeast(1), true)
                .also { if (it !== decoded) decoded.recycle() }
        } else decoded
        val alpha = bmp.hasAlpha() && hasTransparentPixels(bmp)
        val out = ByteArrayOutputStream()
        bmp.compress(if (alpha) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 88, out)
        bmp.recycle()
        return out.toByteArray() to (if (alpha) "png" else "jpg")
    }

    /** Many PNGs carry an alpha channel they never use; only keep PNG when something is actually see-through. */
    private fun hasTransparentPixels(b: Bitmap): Boolean {
        val stepX = maxOf(1, b.width / 24)
        val stepY = maxOf(1, b.height / 24)
        var y = 0
        while (y < b.height) {
            var x = 0
            while (x < b.width) {
                if ((b.getPixel(x, y) ushr 24) < 250) return true
                x += stepX
            }
            y += stepY
        }
        return (b.getPixel(0, 0) ushr 24) < 250 || (b.getPixel(b.width - 1, b.height - 1) ushr 24) < 250
    }

    private fun record(f: File) = synchronized(lock) { manifest?.appendText(f.path + "\n") }

    /** Where each saved picture came from (a source's name, or [FROM_DEVICE]), for the art picker. */
    private val sources = HashMap<String, String>()
    private var sourcesRead = false
    private fun sourcesFile() = manifest?.let { File(it.parentFile, "media-sources.tsv") }

    /** A picture the user picked on the device, in [sourceOf]. */
    const val FROM_DEVICE = "device"

    /** Remembers that the picture saved at [f] came from [source]. */
    fun noteSource(f: File, source: String?) {
        if (source.isNullOrBlank()) return
        val clean = source.replace('\t', ' ').replace('\n', ' ')
        synchronized(lock) {
            if (sources[f.path] == clean) return
            sources[f.path] = clean
            runCatching { sourcesFile()?.appendText(f.path + "\t" + clean + "\n") }
        }
    }

    /** Where the picture at [path] came from, when Tandem saved it and knows: a source's name, or [FROM_DEVICE]. */
    fun sourceOf(path: String): String? = synchronized(lock) {
        if (!sourcesRead) {
            sourcesRead = true
            runCatching {
                sourcesFile()?.takeIf { it.isFile }?.forEachLine { line ->
                    val tab = line.indexOf('\t')
                    if (tab > 0) sources[line.substring(0, tab)] = line.substring(tab + 1)
                }
            }
        }
        sources[path]
    }

    /** Files Tandem downloaded that still exist. */
    fun downloaded(): List<File> = synchronized(lock) {
        manifest?.takeIf { it.isFile }?.readLines().orEmpty().distinct().map(::File).filter { it.isFile }
    }

    /** Deletes Tandem's downloads, except files in [keep]. Returns (files deleted, bytes freed). */
    fun clear(keep: Set<String>): Pair<Int, Long> = synchronized(lock) {
        var n = 0
        var bytes = 0L
        val kept = mutableListOf<String>()
        for (f in downloaded()) {
            if (f.path in keep) { kept += f.path; continue }
            val size = f.length()
            if (f.delete()) { n++; bytes += size }
        }
        manifest?.writeText(kept.joinToString("") { "$it\n" })
        synchronized(listings) { listings.clear() }
        n to bytes
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Matching and hashing
// ---------------------------------------------------------------------------------------------------------------

object Match {
    /** "The Legend of Zelda: A Link to the Past (USA)" and "Legend of Zelda, The - A Link to the Past" -> same key. */
    fun key(s: String): String = tokens(s).joinToString(" ")

    fun tokens(s: String): List<String> {
        val plain = Normalizer.normalize(Library.cleanTitle(s), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
        return plain.lowercase().replace("&", " and ").replace(Regex("[^a-z0-9]+"), " ").trim()
            .split(' ').filter { it.isNotEmpty() && it != "the" }
    }

    /** Dice similarity of the two titles' words, 0..1. */
    fun similarity(a: String, b: String): Float {
        val ta = tokens(a).toSet()
        val tb = tokens(b).toSet()
        if (ta.isEmpty() || tb.isEmpty()) return 0f
        return 2f * ta.intersect(tb).size / (ta.size + tb.size)
    }

    /** Region tags in a No-Intro name, e.g. "(USA, Europe)" -> [USA, Europe]. */
    fun tags(name: String): List<String> =
        Regex("""\(([^)]*)\)""").findAll(name).flatMap { it.groupValues[1].split(',').map(String::trim) }.toList()

    private val languageTag = Regex("""[A-Za-z]{2}(-[A-Za-z]{2})?""")

    /** The language codes a release name lists: "(En,Fr,Pt-BR)" gives En, Fr and Pt-BR. A region's own code ("US", "JP-US") is not one. */
    fun languages(name: String): List<String> =
        tags(name).filter { languageTag.matches(it) && Region.entries.none { r -> r.named(it.substringBefore('-')) } }

    private val junk = setOf("beta", "proto", "demo", "sample", "kiosk", "pirate", "unl", "program", "debug")

    /**
     * Release names, best first for a player whose region is [pref], whose languages are [languages] and whose ROM is
     * [romName]: a beta or prototype last, then the name whose region is closest to [pref] in its chain, then the one
     * in the best language, then one from the ROM's own region, then the one with fewer tags.
     */
    fun ranking(pref: Region, romName: String, languages: List<String> = emptyList()): Ranking<String> {
        val chain = RegionChain.of(pref)
        val rom = tags(romName).map { it.lowercase() }
        return Ranking(
            { name -> if (tags(name).any { tag -> junk.any { tag.lowercase().startsWith(it) } }) 1 else 0 },
            { name -> chain.rankOfTags(tags(name)) },
            { name -> ScrapeLanguages.rankOf(languages(name), languages) },
            { name -> if (tags(name).any { it.lowercase() in rom }) 0 else 1 },
            { name -> tags(name).size },
        )
    }
}

object Hashes {
    /** Games bigger than this aren't hashed: reading gigabytes would take ages and drain the battery. */
    const val MAX_BYTES = 64L shl 20

    data class Result(val crc: String, val md5: String)

    fun of(file: File): Result? {
        if (!file.isFile || file.length() > MAX_BYTES) return null
        return runCatching {
            val crc = CRC32()
            val md5 = MessageDigest.getInstance("MD5")
            file.inputStream().use { input ->
                val buf = ByteArray(256 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    crc.update(buf, 0, n)
                    md5.update(buf, 0, n)
                }
            }
            Result("%08X".format(crc.value), md5.digest().joinToString("") { "%02x".format(it) })
        }.getOrNull()
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Systems (the table is in ScrapePlatforms.kt)
// ---------------------------------------------------------------------------------------------------------------

/** The names a game's system goes by: its id, its art folder names and its ROM folder names. */
val Game.systemIds: List<String> get() =
    (if (io.github.zahakj.tandem.NupFiles.isSwitch2(this)) listOf("switch2") else emptyList()) + listOf(platform.id) + platform.artIds + platform.folders

/**
 * The LaunchBox query for [g] by [titles]: on its own platform (Nintendo Switch 2 for a Switch 2 game), with its
 * system's as the fallback when nothing matches there; only platforms [has] says the index holds.
 */
fun lbQuery(g: Game, titles: List<String>, has: (String) -> Boolean = { true }): LbQuery? {
    val all = ScrapeSystems.launchBoxAll(g.systemIds).filter(has)
    return all.firstOrNull()?.let { LbQuery(g.key, it, titles, all.getOrNull(1)) }
}

fun ScrapeSystems.libretro(g: Game): String? = libretro(g.systemIds)
fun ScrapeSystems.screenScraper(g: Game): Int? = screenScraper(g.systemIds)
fun ScrapeSystems.launchBox(g: Game): String? = launchBox(g.systemIds)
fun ScrapeSystems.igdb(g: Game): Int? = igdb(g.systemIds)

/**
 * [g]'s product code: from its shortcut ("[ps4_title_id] CUSA04943"; only tiny files are read, never a ROM) or a file
 * name that is the code itself. Null for games without one.
 */
fun ScrapeSystems.serial(g: Game): String? {
    val f = g.file
    val line = if (f.isFile && f.length() in 1..1024) io.github.zahakj.tandem.GameFiles.firstLine(f) else null
    return serial(line) ?: serial(g.stem)
}

// ---------------------------------------------------------------------------------------------------------------
// Sources
// ---------------------------------------------------------------------------------------------------------------

/**
 * A picture or clip some source offers for a game. [rank] is how close its region is to the one asked for
 * ([RegionChain.rankOf]), null when the source has no regions; [languageRank] is how well its language fits
 * ([ScrapeLanguages.rankOf]).
 */
data class Candidate(
    val kind: MediaKind, val source: String, val url: String, val thumb: String, val note: String = "",
    val rank: Int? = null, val languageRank: Int = 0,
) {
    companion object {
        /** [all] best region first, then best language, whatever their source; equals keep the sources' order. */
        fun ordered(all: List<Candidate>, chain: RegionChain): List<Candidate> =
            Ranking<Candidate>({ it.rank ?: chain.neutral }, { it.languageRank }).order(all)
    }
}

/** libretro-thumbnails: free, no account. Pictures only (box, title screen, gameplay). */
class Libretro(private val cacheDir: File, private val languages: List<String> = emptyList()) {
    // Named_Boxarts are scans of the real boxes' fronts, so they also serve as the Shelf's physical box fronts.
    private val folder = mapOf(
        MediaKind.Box to "Named_Boxarts", MediaKind.Front to "Named_Boxarts", MediaKind.Title to "Named_Titles", MediaKind.Gameplay to "Named_Snaps",
    )
    /** One picture name, with its match key and words worked out once. */
    private class Entry(val name: String) {
        val tokens = Match.tokens(name).toSet()
        val key = Match.key(name)
    }

    private class Index(val host: LibretroHost, entries: List<Entry>) {
        val names: Set<String> = entries.mapTo(HashSet()) { it.name }
        val byKey: Map<String, List<Entry>> = entries.groupBy { it.key }
        val byWord: Map<String, List<Entry>> = HashMap<String, MutableList<Entry>>().also { m ->
            for (e in entries) for (t in e.tokens) m.getOrPut(t) { mutableListOf() } += e
        }
    }

    private val indexes = HashMap<String, Index?>()

    fun supports(kind: MediaKind) = kind in folder

    /** libretro's file-name rule: these characters become underscores. */
    private fun sanitize(name: String) = name.replace(Regex("""[&*/:`<>?\\|"]"""), "_")

    /** From the host that listed the system: its pictures are fetched from where its names were read. */
    private fun url(system: String, kind: MediaKind, name: String): String {
        val host = synchronized(indexes) { indexes["$system/${folder[kind]}"]?.host } ?: LibretroHost.Server
        return host.url(system, folder.getValue(kind), name)
    }

    private fun cacheFile(system: String, folderName: String) = File(cacheDir, "libretro/${"$system/$folderName".replace('/', '_')}.txt")

    private fun save(system: String, folderName: String, listing: LibretroListing) {
        // Through a temporary file: a scrape and Find art can both be reading it.
        runCatching {
            val cache = cacheFile(system, folderName)
            cache.parentFile?.mkdirs()
            val tmp = File(cache.path + ".${Thread.currentThread().id}.tmp")
            tmp.writeText(listing.serialize())
            if (!tmp.renameTo(cache)) tmp.delete()
        }
    }

    private fun cached(system: String, folderName: String): LibretroListing? {
        val cache = cacheFile(system, folderName)
        if (!cache.isFile || System.currentTimeMillis() - cache.lastModified() >= 7 * 86_400_000L) return null
        return LibretroListing.parse(cache.readLines()).takeIf { it.names.isNotEmpty() }
    }

    private fun listedByServer(system: String, folderName: String): LibretroListing? = runCatching {
        val html = Net.text("https://thumbnails.libretro.com/${Net.enc(system)}/$folderName/")
        Regex("""href="([^"?/]+)\.png"""").findAll(html)
            .map { URLDecoder.decode(it.groupValues[1].replace("+", "%2B"), "UTF-8") }.toList()
            .takeIf { it.isNotEmpty() }?.let { LibretroListing(LibretroHost.Server, it) }
    }.getOrNull()

    /**
     * One answer lists every folder of the system's repository, so each folder's list is saved from it. GitHub gives an
     * address 60 such answers an hour without an account: once it refuses, it is left alone for an hour.
     */
    private fun listedByGitHub(system: String, folderName: String): LibretroListing? = if (System.currentTimeMillis() < LibretroHost.gitHubRetryAt) null else runCatching {
        val json = String(Net.bytes(LibretroHost.treeUrl(system), mapOf("Accept" to "application/vnd.github+json"), maxBytes = 32 shl 20))
        var asked: LibretroListing? = null
        for (name in folder.values.distinct()) {
            val listing = LibretroListing(LibretroHost.GitHub, LibretroListing.fromGitHubTree(json, name)).takeIf { it.names.isNotEmpty() } ?: continue
            save(system, name, listing)
            if (name == folderName) asked = listing
        }
        asked
    }.onFailure {
        if (LibretroHost.refused(it)) LibretroHost.gitHubRetryAt = System.currentTimeMillis() + 3_600_000L
    }.getOrNull()

    /**
     * Every picture of this kind for a system: from the disk cache (a week), else the server's file listing, else
     * GitHub's when the server lists nothing for it.
     */
    private fun index(system: String, kind: MediaKind): Index? = synchronized(indexes) {
        // Held for the whole fetch, so workers starting together download each listing only once.
        val folderName = folder.getValue(kind)
        val key = "$system/$folderName"
        if (key in indexes) return indexes[key]
        val listing = cached(system, folderName)
            ?: listedByServer(system, folderName)?.also { save(system, folderName, it) }
            ?: listedByGitHub(system, folderName)
        val index = listing?.let { l -> Index(l.host, l.names.map(::Entry)) }
        indexes[key] = index
        index
    }

    /** Best-matching picture names for [game], best first: exact file name, same title, then close titles. */
    fun matches(game: Game, kind: MediaKind, pref: Region, limit: Int = 1): List<String> {
        val system = ScrapeSystems.libretro(game) ?: return emptyList()
        val stem = sanitize(game.stem)
        // Without the listing, guess the exact file name for a scrape, but offer nothing unverified in the chooser.
        val index = index(system, kind) ?: return if (limit == 1) listOf(stem) else emptyList()
        if (limit == 1 && stem in index.names) return listOf(stem)
        val titles = listOf(game.title, game.fileTitle).distinct()
        val exact = titles.flatMap { index.byKey[Match.key(it)].orEmpty() }.distinct()
        val pool = exact.ifEmpty {
            val scored = HashMap<Entry, Float>()
            for (t in titles) {
                val words = Match.tokens(t).toSet()
                if (words.isEmpty()) continue
                for (e in words.flatMap { index.byWord[it].orEmpty() }.distinct()) {
                    val s = 2f * e.tokens.intersect(words).size / (e.tokens.size + words.size)
                    if (s >= 0.8f && s > (scored[e] ?: 0f)) scored[e] = s
                }
            }
            scored.entries.sortedByDescending { it.value }.take(12).map { it.key }
        }
        val ranked = Match.ranking(pref, game.file.name, languages).order(pool.map { it.name })
        return (if (stem in index.names) listOf(stem) + ranked.filter { it != stem } else ranked).take(limit)
    }

    /** True when the server lists a picture called [name] (the setup screen's Test button). */
    fun listed(system: String, kind: MediaKind, name: String): Boolean = index(system, kind)?.names?.contains(name) == true

    /**
     * The address of the best listed picture for [game], never a guess (the Discord status's cover, see Covers.kt).
     * Null when nothing matches; throws when the server's listing can't be read, so a failed lookup isn't a miss.
     */
    fun listedUrl(game: Game, kind: MediaKind, pref: Region): String? {
        val system = ScrapeSystems.libretro(game) ?: return null
        if (index(system, kind) == null) throw IOException("libretro listing unavailable")
        return matches(game, kind, pref).firstOrNull()?.let { url(system, kind, it) }
    }

    fun find(game: Game, kind: MediaKind, pref: Region): String? {
        val system = ScrapeSystems.libretro(game) ?: return null
        return matches(game, kind, pref).firstOrNull()?.let { url(system, kind, it) }
    }

    /** [find], with how close the picture's region tags are to [pref]. */
    fun findRanked(game: Game, kind: MediaKind, pref: Region): RankedUrl? {
        val system = ScrapeSystems.libretro(game) ?: return null
        val name = matches(game, kind, pref).firstOrNull() ?: return null
        return Match.tags(name).let {
            RankedUrl(url(system, kind, name), RegionChain.of(pref).rankOfTags(it), it.joinToString(","), ScrapeLanguages.rankOf(Match.languages(name), languages))
        }
    }

    fun candidates(game: Game, kind: MediaKind, pref: Region): List<Candidate> {
        val system = ScrapeSystems.libretro(game) ?: return emptyList()
        return matches(game, kind, pref, limit = 4).map { n ->
            val u = url(system, kind, n)
            val tags = Match.tags(n)
            Candidate(kind, "libretro", u, u, tags.joinToString(", "), RegionChain.of(pref).rankOfTags(tags), ScrapeLanguages.rankOf(Match.languages(n), languages))
        }
    }
}

/** What ScreenScraper knows about a game. */
data class SsGame(
    val name: String?,
    val description: String?,
    val genres: List<String>,
    val developer: String?,
    val publisher: String?,
    val year: Int?,
    val players: String?,
    val rating: Float?,
    /** (type, region, url, format, size) */
    val media: List<SsMedia>,
)

data class SsMedia(val type: String, val region: String, val url: String, val format: String, val size: Long)

/** Thrown when ScreenScraper can't be used for the rest of this run (quota, bad login, closed API). */
class SourceDown(message: String) : Exception(message)

/** ScreenScraper API v2, with the user's own account and developer credentials. */
class ScreenScraper(private val s: ScrapeSettings) {
    private val base = "https://api.screenscraper.fr/api2"

    private fun auth(): String = buildString {
        append("devid=").append(Net.enc(s.ssDevId)).append("&devpassword=").append(Net.enc(s.ssDevPassword))
        append("&softname=Tandem&output=json")
        if (s.ssUser.isNotBlank()) append("&ssid=").append(Net.enc(s.ssUser)).append("&sspassword=").append(Net.enc(s.ssPassword))
    }

    /** Checks the sign-in and returns how many requests at once the account may make. */
    fun signIn(): Int {
        if (s.ssUser.isBlank()) return 1
        val o = call("$base/ssuserInfos.php?${auth()}")
        val user = o.optJSONObject("response")?.optJSONObject("ssuser") ?: throw SourceDown(Tx.s(R.string.scrape_down_ss_login))
        return user.optString("maxthreads").toIntOrNull()?.coerceIn(1, 4) ?: 1
    }

    /** Looks a game up by hash and file name, then by title. Null when ScreenScraper doesn't know it. */
    fun lookup(game: Game, hash: Hashes.Result?, langs: List<String>, region: Region, title: String = game.title): SsGame? {
        val system = ScrapeSystems.screenScraper(game) ?: return null
        // A shortcut holding a title id (a PS4 game's "[ps4_title_id] CUSA04943") is matched by that id too.
        val serial = ScrapeSystems.serial(game)
        val q = buildString {
            append("$base/jeuInfos.php?").append(auth()).append("&romtype=rom")
            append("&systemeid=$system")
            append("&romnom=").append(Net.enc(game.file.name))
            append("&romtaille=").append(game.file.length())
            if (hash != null) append("&crc=${hash.crc}&md5=${hash.md5}")
            if (serial != null) append("&serialnum=").append(Net.enc(serial))
        }
        val jeu = try {
            call(q).optJSONObject("response")?.optJSONObject("jeu")
        } catch (e: HttpError) {
            if (e.code == 404) null else throw e
        }
        // A name match can come back on another system (a new Star Fox found the 1993 SNES game): not this game.
        val found = jeu?.takeIf { onSystem(it, system) } ?: search(title, system) ?: return null
        return parse(found, langs, region)
    }

    /** A title search on one system (used by the setup screen's Test button). */
    fun findByTitle(title: String, system: Int, langs: List<String>, region: Region): SsGame? =
        search(title, system)?.let { parse(it, langs, region) }

    private fun search(title: String, system: Int): JSONObject? {
        val q = "$base/jeuRecherche.php?${auth()}&recherche=${Net.enc(title)}" + "&systemeid=$system"
        val list = try {
            call(q).optJSONObject("response")?.optJSONArray("jeux")
        } catch (e: HttpError) {
            if (e.code == 404) null else throw e
        } ?: return null
        for (i in 0 until list.length()) {
            val j = list.optJSONObject(i)?.takeIf { onSystem(it, system) } ?: continue
            val names = j.optJSONArray("noms").objects().mapNotNull { it.optString("text").takeIf(String::isNotBlank) }
            if (names.any { Match.similarity(it, title) >= 0.75f }) return j
        }
        return null
    }

    /** False when [jeu] is on a system Tandem knows other than [system]; one it doesn't know may be a newer sibling. */
    private fun onSystem(jeu: JSONObject, system: Int): Boolean {
        val id = jeu.optJSONObject("systeme")?.optString("id")?.toIntOrNull() ?: return true
        return id == system || id !in ScrapeSystems.screenScraperIds
    }

    /** Every system ScreenScraper knows, with its media (systemesListe), as JSON text for SystemArt.ssSystems. */
    fun systemsJson(): String = call("$base/systemesListe.php?${auth()}", maxBytes = 40 shl 20).toString()

    private fun call(url: String, maxBytes: Int = 8 shl 20): JSONObject {
        var wait = 1500L
        repeat(4) { attempt ->
            try {
                return JSONObject(String(Net.bytes(url, maxBytes = maxBytes)))
            } catch (e: HttpError) {
                when (e.code) {
                    429 -> if (attempt < 3) { Thread.sleep(wait); wait *= 2 } else throw e
                    430 -> throw SourceDown(Tx.s(R.string.scrape_down_ss_quota))
                    431 -> throw SourceDown(Tx.s(R.string.scrape_down_ss_unknown))
                    401, 423 -> throw SourceDown(Tx.s(R.string.scrape_down_ss_closed))
                    403 -> throw SourceDown(Tx.s(R.string.scrape_down_ss_dev))
                    426 -> throw SourceDown(Tx.s(R.string.scrape_down_ss_version))
                    else -> throw e
                }
            } catch (e: org.json.JSONException) {
                throw IOException("ScreenScraper sent something unexpected")
            }
        }
        throw IOException("ScreenScraper is busy")
    }

    private fun parse(j: JSONObject, langs: List<String>, region: Region): SsGame {
        val regions = regionOrder(RegionChain.of(region))
        val byRegion = Ranking<JSONObject>(Ranking.positionIn(regions) { it.optString("region") })
        fun textByRegion(arr: JSONArray?): String? = byRegion.best(arr.objects())?.optString("text")
        fun byLang(arr: JSONArray?): String? {
            return ScrapeLanguages.pick(arr.objects(), langs, { it.optString("langue") }, { it.optString("text") })
        }
        val genres = j.optJSONArray("genres").objects().let { all ->
            all.filter { it.optString("principale") == "1" }.ifEmpty { all }
        }.mapNotNull { byLang(it.optJSONArray("noms")) }.distinct().take(3)
        val media = j.optJSONArray("medias").objects().mapNotNull { m ->
            val url = m.optString("url").takeIf { it.startsWith("http") } ?: return@mapNotNull null
            SsMedia(m.optString("type"), m.optString("region"), url, m.optString("format"), m.optString("size").toLongOrNull() ?: 0L)
        }
        return SsGame(
            name = textByRegion(j.optJSONArray("noms"))?.trim()?.takeIf(String::isNotEmpty),
            description = byLang(j.optJSONArray("synopsis")),
            genres = genres,
            developer = j.optJSONObject("developpeur")?.optString("text")?.trim()?.takeIf(String::isNotEmpty),
            publisher = j.optJSONObject("editeur")?.optString("text")?.trim()?.takeIf(String::isNotEmpty),
            year = textByRegion(j.optJSONArray("dates"))?.take(4)?.toIntOrNull(),
            players = j.optJSONObject("joueurs")?.optString("text")?.trim()?.takeIf { it.isNotEmpty() && it != "0" },
            rating = j.optJSONObject("note")?.optString("text")?.toFloatOrNull()?.let { (it / 20f).coerceIn(0f, 1f) },
            media = media,
        )
    }

    companion object {
        /** ScreenScraper media types for each kind, best first. */
        fun types(kind: MediaKind) = when (kind) {
            MediaKind.Box -> listOf("box-2D")
            MediaKind.Hero -> listOf("fanart")
            MediaKind.Logo -> listOf("wheel-hd", "wheel")
            MediaKind.Title -> listOf("sstitle")
            MediaKind.Gameplay -> listOf("ss")
            MediaKind.Video -> listOf("video-normalized", "video")
            // The physical box: its front scan, its spine scan, or the full wraparound ("box-texture") to cut them from.
            MediaKind.Front -> listOf("box-2D", "box-texture")
            MediaKind.Spine -> listOf("box-2D-side", "box-texture")
        }

        /**
         * The region codes to take a text or picture from, best first: the chain's, with ScreenScraper's own "ss" (its
         * screenshots) at the neutral place when the chain has one, else just before Japan, or last when Japan is the
         * region asked for.
         */
        fun regionOrder(chain: RegionChain): List<String> {
            val at = chain.neutralIndex ?: chain.codes.indexOf(Region.JP.code).takeIf { it > 0 } ?: chain.codes.size
            return chain.codes.take(at) + "ss" + chain.codes.drop(at)
        }

        /** How close ScreenScraper's region [code] is to the chain's first; its own "ss" says nothing about a region. */
        fun rankOf(code: String, chain: RegionChain): Int = if (code == "ss") chain.neutral else chain.rankOfCode(code)

        fun pick(g: SsGame, kind: MediaKind, region: Region): SsMedia? {
            val chain = RegionChain.of(region)
            // A picture with no region sits with ScreenScraper's own "ss" when the chain gives them a place, else last.
            val order = if (chain.neutralIndex != null) regionOrder(chain).flatMap { if (it == "ss") listOf(it, "") else listOf(it) } else regionOrder(chain) + ""
            val byRegion = Ranking<SsMedia>(Ranking.positionIn(order) { it.region })
            return types(kind).firstNotNullOfOrNull { t -> byRegion.best(g.media.filter { it.type == t }) }
        }

        /** The pictures to offer, best first: by type, then by how close their region is to [region]'s chain, as [pick] ranks them. */
        fun candidates(g: SsGame, kind: MediaKind, region: Region): List<Candidate> {
            val types = when (kind) {
                MediaKind.Hero -> listOf("fanart", "sstitle", "ss")
                else -> types(kind)
            }
            val chain = RegionChain.of(region)
            val ordered = Ranking<SsMedia>({ types.indexOf(it.type) }, { rankOf(it.region, chain) }).order(g.media.filter { it.type in types })
            return ordered.distinctBy { it.url }.take(12).map {
                Candidate(kind, "ScreenScraper", it.url, it.url + "&maxwidth=320", listOf(it.type, it.region.uppercase()).filter(String::isNotBlank).joinToString(" · "), rankOf(it.region, chain))
            }
        }
    }
}

/** SteamGridDB with the user's API key: box grids, heroes and logos. */
class SteamGridDb(key: String) {
    private val base = "https://www.steamgriddb.com/api/v2"
    private val headers = mapOf("Authorization" to "Bearer $key")

    private fun get(path: String): JSONArray? = try {
        JSONObject(Net.text(base + path, headers)).optJSONArray("data")
    } catch (e: HttpError) {
        when (e.code) {
            401, 403 -> throw SourceDown(Tx.s(R.string.scrape_down_sgdb_key))
            404 -> null
            429 -> { Thread.sleep(2000); null }
            else -> throw e
        }
    }

    /** SteamGridDB's id for [game], when its name search finds a close match. */
    fun gameId(game: Game): Int? = find(game.title)?.first

    /** SteamGridDB's (id, name) for the closest title, when its name search finds a close match. */
    fun find(title: String): Pair<Int, String>? {
        val hits = get("/search/autocomplete/${Net.enc(Library.cleanTitle(title))}").objects()
        return hits.maxByOrNull { Match.similarity(it.optString("name"), title) }
            ?.takeIf { Match.similarity(it.optString("name"), title) >= 0.6f }?.let { it.optInt("id") to it.optString("name") }
    }

    /**
     * Box grids (square first, then the tall ones; the tall ones first for a system whose box is a tall case,
     * [portrait]), heroes and logos for [id], in the order of [langs] and then the sharpest first ([ranked]).
     */
    fun candidates(id: Int, kind: MediaKind, langs: List<String>, portrait: Boolean = false): List<Candidate> {
        val square = "/grids/game/$id?dimensions=1024x1024,512x512&types=static&nsfw=false&humor=false"
        val tall = "/grids/game/$id?dimensions=660x930,600x900,342x482&types=static&nsfw=false&humor=false"
        val paths = when (kind) {
            MediaKind.Box -> if (portrait) listOf(tall, square) else listOf(square, tall)
            MediaKind.Hero -> listOf("/heroes/game/$id?types=static&nsfw=false&humor=false")
            MediaKind.Logo -> listOf("/logos/game/$id?types=static&nsfw=false&humor=false")
            else -> return emptyList()
        }
        return paths.flatMap { p ->
            ranked(kind, get(p).objects().mapNotNull { o ->
                val url = o.optString("url").takeIf { it.startsWith("http") } ?: return@mapNotNull null
                Image(url, o.optString("thumb").ifBlank { url }, o.optInt("width"), o.optInt("height"), o.optString("language"))
            }, langs)
        }.take(16).map {
            Candidate(
                kind, "SteamGridDB", it.url, it.thumb, listOf("${it.width}×${it.height}", it.language).filter(String::isNotBlank).joinToString(" · "),
                languageRank = ScrapeLanguages.rankOf(listOfNotNull(it.language.takeIf(String::isNotBlank)), langs),
            )
        }
    }

    /** One picture SteamGridDB lists, with the size it gives and the language of the text in it ("" for none). */
    data class Image(val url: String, val thumb: String, val width: Int, val height: Int, val language: String = "")

    companion object {
        fun supports(kind: MediaKind) = kind == MediaKind.Box || kind == MediaKind.Hero || kind == MediaKind.Logo

        /**
         * [images] (in SteamGridDB's own order, its votes) by the place of their language in [langs], then with the
         * bigger ones first: a 3840 x 1240 hero before a 1920 x 620 one, a 1024 grid before a 512. Sizes at or past what
         * Tandem keeps of [kind] ([MediaKind.maxPx]) count as the same, so among pictures that are all big enough the
         * votes still decide. A picture in a language outside [langs] comes last but is still offered: one in another
         * language beats none.
         */
        fun ranked(kind: MediaKind, images: List<Image>, langs: List<String> = emptyList()): List<Image> = Ranking<Image>(
            { ScrapeLanguages.rankOf(listOfNotNull(it.language.takeIf(String::isNotBlank)), langs) },
            { -minOf(maxOf(it.width, it.height), kind.maxPx) },
        ).order(images)
    }
}

internal fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
