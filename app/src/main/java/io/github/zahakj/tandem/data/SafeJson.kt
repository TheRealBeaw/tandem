package io.github.zahakj.tandem.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.serializer
import java.io.File
import java.util.IdentityHashMap

/**
 * Reads Tandem's own JSON files so that one bad value never costs the rest. A value Tandem can't read (null, an
 * unknown choice from a newer or older version, the wrong type) falls back to its default and everything else is
 * kept; a cut-off file keeps everything up to the cut. A file that was repaired, or could not be read at all, is
 * copied to "<name>.broken-<time>" first, so nothing is lost when the store writes it again.
 */
object SafeJson {
    enum class Outcome { Missing, Read, Repaired, Broken }

    class Loaded<T>(val value: T?, val outcome: Outcome)

    private val tolerant = IdentityHashMap<Json, Json>()

    /** [json] with unknown keys ignored and bad values (null, an unknown enum) read as their defaults. */
    fun tolerant(json: Json): Json = synchronized(tolerant) {
        tolerant.getOrPut(json) { Json(from = json) { ignoreUnknownKeys = true; coerceInputValues = true } }
    }

    /** Reads [file]; [Loaded.value] is null when it is missing or nothing in it could be read. */
    fun <T> load(file: File, ser: KSerializer<T>, json: Json): Loaded<T> {
        if (!file.isFile) return Loaded(null, Outcome.Missing)
        val text = runCatching { file.readText() }.getOrElse { keepCopy(file); return Loaded<T>(null, Outcome.Broken) }
        val (value, outcome) = decodeWithOutcome(text, ser, json)
        if (outcome == Outcome.Repaired || outcome == Outcome.Broken) {
            runCatching { android.util.Log.w("Tandem", "${file.name}: ${outcome.name.lowercase()}, kept a copy") }
            keepCopy(file)
        }
        return Loaded(value, outcome)
    }

    inline fun <reified T> load(file: File, json: Json): Loaded<T> = load(file, serializer<T>(), json)

    /** [load] for stores that fall back to a default: the default when the file is missing or unreadable. */
    inline fun <reified T> read(file: File, json: Json, default: () -> T): T = load<T>(file, json).value ?: default()

    /** Decodes [text], keeping every value it can. Null when nothing could be read. */
    fun <T> decode(text: String, ser: KSerializer<T>, json: Json): T? = decodeWithOutcome(text, ser, json).first

    inline fun <reified T> decode(text: String, json: Json): T? = decode(text, serializer<T>(), json)

    internal fun <T> decodeWithOutcome(text: String, ser: KSerializer<T>, json: Json): Pair<T?, Outcome> {
        val j = tolerant(json)
        runCatching { return j.decodeFromString(ser, text) to Outcome.Read }
        val root = runCatching { j.parseToJsonElement(text) }.getOrNull()
            ?: closeCutOff(text)?.let { runCatching { j.parseToJsonElement(it) }.getOrNull() }
            ?: return null to Outcome.Broken
        fun ok(e: JsonElement) = runCatching { j.decodeFromJsonElement(ser, e) }.isSuccess
        val fixed = salvage(root, ser.descriptor, ::ok) ?: return null to Outcome.Broken
        val value = runCatching { j.decodeFromJsonElement(ser, fixed) }.getOrNull() ?: return null to Outcome.Broken
        return value to Outcome.Repaired
    }

    /**
     * The part of [e] that decodes: values that don't are dropped (their defaults take over), objects and lists are
     * repaired inside. [ok] tests the whole document with [e] put in its place.
     */
    private fun salvage(e: JsonElement, d: SerialDescriptor, ok: (JsonElement) -> Boolean): JsonElement? {
        if (ok(e)) return e
        return when {
            e is JsonObject && d.kind == StructureKind.MAP -> {
                val valueDesc = runCatching { d.getElementDescriptor(1) }.getOrNull()
                salvageObject(e, emptyMap(), { valueDesc }, ok)
            }
            e is JsonObject && (d.kind == StructureKind.CLASS || d.kind == StructureKind.OBJECT) -> {
                val required = e.keys.filter { k ->
                    val i = d.getElementIndex(k)
                    i >= 0 && !d.isElementOptional(i)
                }
                val sub = { k: String -> d.getElementIndex(k).takeIf { it >= 0 }?.let { d.getElementDescriptor(it) } }
                // Fields without a default have to be there for anything to decode: they go in first, repaired if need be.
                val seed = LinkedHashMap<String, JsonElement>()
                required.forEach { seed[it] = e.getValue(it) }
                if (!ok(JsonObject(seed))) for (k in required) {
                    val desc = sub(k) ?: return null
                    seed[k] = salvage(seed.getValue(k), desc) { s -> ok(JsonObject(seed + (k to s))) } ?: return null
                }
                if (!ok(JsonObject(seed))) return null
                salvageObject(JsonObject(e.filterKeys { it !in seed }), seed, sub, ok)
            }
            e is JsonArray && d.kind == StructureKind.LIST -> {
                val itemDesc = d.getElementDescriptor(0)
                val kept = ArrayList<JsonElement>()
                fun add(chunk: List<JsonElement>) {
                    if (chunk.isEmpty()) return
                    if (ok(JsonArray(kept + chunk))) { kept += chunk; return }
                    if (chunk.size == 1) {
                        salvage(chunk[0], itemDesc) { s -> ok(JsonArray(kept + s)) }?.let { kept += it }
                        return
                    }
                    add(chunk.subList(0, chunk.size / 2)); add(chunk.subList(chunk.size / 2, chunk.size))
                }
                add(e)
                JsonArray(kept).takeIf(ok)
            }
            else -> null
        }
    }

    /** Adds [rest]'s entries to [seed] in halves, so a big file with one bad entry takes a few tries, not one per entry. */
    private fun salvageObject(
        rest: JsonObject, seed: Map<String, JsonElement>, sub: (String) -> SerialDescriptor?, ok: (JsonElement) -> Boolean,
    ): JsonElement? {
        val kept = LinkedHashMap(seed)
        fun add(chunk: List<Map.Entry<String, JsonElement>>) {
            if (chunk.isEmpty()) return
            if (ok(JsonObject(kept + chunk.associate { it.key to it.value }))) { chunk.forEach { kept[it.key] = it.value }; return }
            if (chunk.size == 1) {
                val (k, v) = chunk[0]
                val desc = sub(k) ?: return
                salvage(v, desc) { s -> ok(JsonObject(kept + (k to s))) }?.let { kept[k] = it }
                return
            }
            add(chunk.subList(0, chunk.size / 2)); add(chunk.subList(chunk.size / 2, chunk.size))
        }
        add(rest.entries.toList())
        return JsonObject(kept).takeIf(ok)
    }

    /**
     * A file cut off mid-write ("{"a":1,"b":{"c":2,"d":"ha"), closed after its last whole value: everything before
     * the cut is kept. Null when there is nothing whole in it.
     */
    internal fun closeCutOff(text: String): String? {
        val stack = ArrayList<Char>()
        var inString = false
        var escaped = false
        var cut = -1
        var closers = ""
        fun mark(at: Int) { cut = at; closers = stack.asReversed().joinToString("") { if (it == '{') "}" else "]" } }
        for ((i, c) in text.withIndex()) {
            if (inString) {
                if (escaped) escaped = false
                else if (c == '\\') escaped = true
                else if (c == '"') inString = false
                continue
            }
            when (c) {
                '"' -> inString = true
                '{', '[' -> { stack += c; mark(i + 1) }
                '}', ']' -> {
                    if (stack.isEmpty()) return null
                    stack.removeAt(stack.size - 1)
                    // The whole value is there (something after it was the trouble): keep just the value.
                    if (stack.isEmpty()) return text.substring(0, i + 1)
                    mark(i + 1)
                }
                ',' -> mark(i)
            }
        }
        if (cut < 0) return null
        return text.substring(0, cut) + closers
    }

    /** Keeps the file as it is under "<name>.broken-<time>" (once per content), before a store writes over it. */
    private fun keepCopy(file: File) {
        runCatching {
            val bytes = file.readBytes()
            val dir = file.parentFile ?: return
            val prefix = file.name + ".broken-"
            val same = dir.listFiles().orEmpty().any { it.name.startsWith(prefix) && it.length() == bytes.size.toLong() && it.readBytes().contentEquals(bytes) }
            if (!same) File(dir, prefix + System.currentTimeMillis()).writeBytes(bytes)
        }
    }
}
