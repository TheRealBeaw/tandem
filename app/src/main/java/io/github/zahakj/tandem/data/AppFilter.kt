package io.github.zahakj.tandem.data

import org.xmlpull.v1.XmlPullParser
import kotlin.math.abs

/**
 * An Android launcher icon pack's appfilter.xml (the ADW / Nova format): which drawable stands in for which app,
 * plus the optional iconback / iconmask / iconupon / scale for apps the pack doesn't draw.
 *
 * ```
 * <resources>
 *   <iconback img1="iconback" />
 *   <iconmask img1="iconmask" />
 *   <iconupon img1="iconupon" />
 *   <scale factor="0.8" />
 *   <item component="ComponentInfo{com.foo/com.foo.MainActivity}" drawable="foo" />
 * </resources>
 * ```
 */
class AppFilter(
    /** "pkg/activity" to drawable name. */
    val components: Map<String, String>,
    val backs: List<String> = emptyList(),
    val mask: String? = null,
    val upon: String? = null,
    val scale: Float = 1f,
) {
    /** The first drawable listed for each package, for when the exact activity isn't listed. */
    private val byPackage: Map<String, String> = buildMap {
        for ((key, drawable) in components) putIfAbsent(key.substringBefore('/'), drawable)
    }

    /** The drawable for [pkg]'s launcher [activity]; any of the package's entries when that one isn't listed. */
    fun drawableFor(pkg: String, activity: String?): String? =
        activity?.let { components["$pkg/$it"] } ?: byPackage[pkg]

    /** Whether the pack can fit apps it doesn't draw (it has a back, mask or overlay). */
    val canFit: Boolean get() = backs.isNotEmpty() || mask != null || upon != null

    /** The iconback for [pkg]: the same one every time for the same app. */
    fun backFor(pkg: String): String? = backs.takeIf { it.isNotEmpty() }?.let { it[abs(pkg.hashCode() % it.size)] }

    companion object {
        /**
         * "pkg/activity" from `ComponentInfo{pkg/activity}`; a relative activity (".Main") gets the package in front.
         * Null for anything else (some packs list launcher actions like ":BROWSER").
         */
        fun component(raw: String): String? {
            val s = raw.trim()
            val inner = if (s.startsWith("ComponentInfo{") && s.endsWith("}")) s.substring(14, s.length - 1) else return null
            val pkg = inner.substringBefore('/', "").trim()
            var act = inner.substringAfter('/', "").trim()
            if (pkg.isEmpty() || act.isEmpty()) return null
            if (act.startsWith(".")) act = pkg + act
            return "$pkg/$act"
        }

        /** Reads an appfilter from [p] (a compiled res/xml file or a text one from assets). */
        fun parse(p: XmlPullParser): AppFilter {
            val components = LinkedHashMap<String, String>()
            val backs = mutableListOf<String>()
            var mask: String? = null
            var upon: String? = null
            var scale = 1f
            fun imgs(): List<String> = (0 until p.attributeCount)
                .filter { p.getAttributeName(it).startsWith("img") }
                .mapNotNull { p.getAttributeValue(it)?.trim()?.takeIf(String::isNotEmpty) }
            var event = p.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) when (p.name) {
                    "item" -> {
                        val key = p.getAttributeValue(null, "component")?.let(::component)
                        val drawable = p.getAttributeValue(null, "drawable")?.trim()?.takeIf(String::isNotEmpty)
                        if (key != null && drawable != null) components.putIfAbsent(key, drawable)
                    }
                    "iconback" -> backs += imgs()
                    "iconmask" -> mask = imgs().firstOrNull() ?: mask
                    "iconupon" -> upon = imgs().firstOrNull() ?: upon
                    "scale" -> scale = p.getAttributeValue(null, "factor")?.trim()?.toFloatOrNull()?.takeIf { it > 0f && it <= 2f } ?: scale
                }
                event = p.next()
            }
            return AppFilter(components, backs, mask, upon, scale)
        }
    }
}
