package io.github.zahakj.tandem.data

import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import kotlinx.serialization.json.*
import java.net.URI
import java.util.concurrent.TimeUnit

/** Only API requests carry the personal key. Media downloads use the regular scraper. */
internal class IidbClient(private val key: String) {
    private fun request(path: String, body: JsonObject? = null): JsonObject {
        if (System.currentTimeMillis() < retryAt) throw SourceDown(Tx.s(R.string.scrape_iidb_limited))
        val bytes = try {
            Net.bytes(
                "https://iidb-api.iisu.network/api/v1/$path",
                headers = mapOf("X-API-Key" to key, "Content-Type" to "application/json"),
                maxBytes = 1 shl 20, post = body?.toString()?.toByteArray(), followRedirects = false,
            )
        } catch (e: HttpError) {
            when (e.code) {
                401, 403 -> throw SourceDown(Tx.s(R.string.scrape_iidb_denied))
                429 -> {
                    val seconds = e.retryAfter?.toLongOrNull()?.coerceIn(1, Int.MAX_VALUE.toLong()) ?: 60
                    retryAt = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(seconds)
                    throw SourceDown(Tx.s(R.string.scrape_iidb_limited))
                }
                else -> throw e
            }
        }
        return Json.parseToJsonElement(bytes.toString(Charsets.UTF_8)).jsonObject
    }

    fun verify() { requireNotNull(request("me/access")["user_id"]?.jsonPrimitive?.contentOrNull) }

    fun artwork(title: String, console: String, region: Region, kinds: Collection<MediaKind>): Map<MediaKind, List<String>> {
        val slots = supported.filterKeys { it in kinds }
        return parseArtwork(resolve(title, console, region, slots.values), slots)
    }

    fun resolve(title: String, console: String, region: Region, slots: Collection<String>): JsonObject {
        if (slots.isEmpty()) return JsonObject(emptyMap())
        val body = buildJsonObject {
            put("title", title)
            if (console.isNotBlank()) put("preferred_console", console.take(64))
            put("preferred_region", region.tag)
            put("artwork", "recommended")
            putJsonArray("slots") { slots.forEach { add(it) } }
            put("candidates_per_slot", 2)
        }
        return request("resolve", body)
    }

    companion object {
        const val SOUNDBITE_SLOT = "soundbite"

        /** The region names iiDB is known to accept; its list is not published, so nothing beyond the original four is assumed. */
        private val ACCEPTED_REGIONS = setOf(Region.US, Region.EU, Region.JP, Region.World)

        /** The first region of [region]'s chain that iiDB accepts: the region itself when it does, else the nearest one it does. */
        fun requestRegion(region: Region): Region = RegionChain.of(region).steps.firstOrNull { it in ACCEPTED_REGIONS } ?: region
        @Volatile private var retryAt = 0L
        val supported = mapOf(
            MediaKind.Box to "boxart", MediaKind.Hero to "background",
            MediaKind.Logo to "logo", MediaKind.Gameplay to "screenshot",
        )

        internal fun parseArtwork(result: JsonObject, slots: Map<MediaKind, String>): Map<MediaKind, List<String>> {
            if (artworkObject(result) == null) return emptyMap()
            return slots.mapValues { (_, slot) -> assetUrls(result, slot) }
        }

        private fun artworkObject(result: JsonObject): JsonObject? {
            val match = result["match"] as? JsonObject
            if ((match?.get("status") as? JsonPrimitive)?.contentOrNull != "matched") return null
            return result["artwork"] as? JsonObject
        }

        /** Only an explicit absence for a matched game is worth remembering between scrapes. */
        fun soundbiteMissing(result: JsonObject): Boolean {
            val candidates = artworkObject(result)?.get(SOUNDBITE_SLOT) as? JsonArray ?: return false
            val reason = (result["missing_artwork"] as? JsonObject)?.get(SOUNDBITE_SLOT) as? JsonPrimitive
            return candidates.isEmpty() && reason?.contentOrNull == "missing"
        }

        fun assetUrls(result: JsonObject, slot: String): List<String> =
            (artworkObject(result)?.get(slot) as? JsonArray).orEmpty().mapNotNull { asset ->
                val url = ((asset as? JsonObject)?.get("url") as? JsonPrimitive)?.contentOrNull
                val uri = url?.let { runCatching { URI(it) }.getOrNull() }
                url?.takeIf { uri?.scheme == "https" && uri.host != null && uri.userInfo == null }
            }
    }
}
