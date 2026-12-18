package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.kxml2.io.KXmlParser

/** Android icon packs' appfilter.xml (AppFilter): parsing, and finding an app's drawable by its launcher activity. */
class AppFilterTest {
    private fun parse(xml: String): AppFilter = AppFilter.parse(KXmlParser().apply { setInput(xml.reader()) })

    private val sample = """
        <?xml version="1.0" encoding="utf-8"?>
        <resources>
            <!-- Fitting apps the pack doesn't draw -->
            <iconback img1="iconback_a" img2="iconback_b" img3="iconback_c" />
            <iconmask img1="iconmask" />
            <iconupon img1="iconupon" />
            <scale factor="0.75" />
            <item component="ComponentInfo{com.android.chrome/com.google.android.apps.chrome.Main}" drawable="chrome" />
            <item component="ComponentInfo{com.android.chrome/org.chromium.chrome.browser.ChromeTabbedActivity}" drawable="chrome_alt" />
            <item component=" ComponentInfo{org.example.notes/.ui.MainActivity} " drawable=" notes " />
            <item component="ComponentInfo{com.dup/com.dup.Main}" drawable="first" />
            <item component="ComponentInfo{com.dup/com.dup.Main}" drawable="second" />
            <item component=":BROWSER" drawable="browser" />
            <item component="ComponentInfo{broken}" drawable="broken" />
            <item component="ComponentInfo{com.nodrawable/com.nodrawable.Main}" drawable="" />
            <calendar component="ComponentInfo{com.cal/com.cal.Main}" prefix="calendar_" />
        </resources>
    """.trimIndent()

    @Test fun readsComponentsAndFitting() {
        val f = parse(sample)
        assertEquals(listOf("iconback_a", "iconback_b", "iconback_c"), f.backs)
        assertEquals("iconmask", f.mask)
        assertEquals("iconupon", f.upon)
        assertEquals(0.75f, f.scale, 0.0001f)
        assertTrue(f.canFit)
        assertEquals(
            setOf(
                "com.android.chrome/com.google.android.apps.chrome.Main",
                "com.android.chrome/org.chromium.chrome.browser.ChromeTabbedActivity",
                "org.example.notes/org.example.notes.ui.MainActivity",
                "com.dup/com.dup.Main",
            ),
            f.components.keys,
        )
    }

    @Test fun matchesTheLauncherActivityFirst() {
        val f = parse(sample)
        assertEquals("chrome_alt", f.drawableFor("com.android.chrome", "org.chromium.chrome.browser.ChromeTabbedActivity"))
        assertEquals("chrome", f.drawableFor("com.android.chrome", "com.google.android.apps.chrome.Main"))
    }

    @Test fun fallsBackToThePackage() {
        val f = parse(sample)
        // An activity the pack doesn't list (the app renamed it), or none known: the package's first entry.
        assertEquals("chrome", f.drawableFor("com.android.chrome", "com.android.chrome.NewMain"))
        assertEquals("chrome", f.drawableFor("com.android.chrome", null))
        assertNull(f.drawableFor("com.unknown", "com.unknown.Main"))
        assertNull(f.drawableFor("com.cal", "com.cal.Main"))
    }

    @Test fun relativeActivitiesAndTrimming() {
        val f = parse(sample)
        assertEquals("notes", f.drawableFor("org.example.notes", "org.example.notes.ui.MainActivity"))
    }

    @Test fun firstEntryWins() {
        assertEquals("first", parse(sample).drawableFor("com.dup", "com.dup.Main"))
    }

    @Test fun components() {
        assertEquals("a.b/a.b.C", AppFilter.component("ComponentInfo{a.b/a.b.C}"))
        assertEquals("a.b/a.b.C", AppFilter.component("ComponentInfo{a.b/.C}"))
        assertNull(AppFilter.component(":LAUNCHER_ACTION_APP_DRAWER"))
        assertNull(AppFilter.component("ComponentInfo{a.b/}"))
        assertNull(AppFilter.component("ComponentInfo{/a.b.C}"))
        assertNull(AppFilter.component("a.b/a.b.C"))
    }

    @Test fun sameBackForTheSameApp() {
        val f = parse(sample)
        assertEquals(f.backFor("com.foo"), f.backFor("com.foo"))
        assertTrue(f.backFor("com.foo") in f.backs)
        assertTrue(listOf("a", "bb", "ccc", "com.x", "org.y.z").all { f.backFor(it) in f.backs })
    }

    @Test fun plainPackHasNoFitting() {
        val f = parse("<resources><item component=\"ComponentInfo{a/a.B}\" drawable=\"a\"/><scale factor=\"nope\"/></resources>")
        assertFalse(f.canFit)
        assertNull(f.backFor("a"))
        assertEquals(1f, f.scale, 0f)
        assertEquals("a", f.drawableFor("a", "a.B"))
    }
}
