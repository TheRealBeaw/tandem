package io.github.zahakj.tandem.pass

import io.github.zahakj.tandem.data.PlazaStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Duos (Avatar.kt's DuoParts): every saved number still reads, folding onto a Duo choice Me offers. */
class DuoPartsTest {

    @Test fun everyNumberFoldsOntoAnOfferedChoice() {
        for (p in AvatarPart.entries) {
            val offered = DuoParts.options(p)
            assertTrue("${p.name} offers nothing", offered.isNotEmpty())
            for (v in offered) assertTrue("${p.name} offers $v, out of range", v in 0 until p.count)
            val arts = offered.map { DuoParts.art(p, it) }
            assertEquals("${p.name} offers a choice twice", arts.size, arts.toSet().size)
            for (v in 0 until p.count) assertTrue("${p.name} $v reads as nothing offered", DuoParts.art(p, v) in arts)
            // Out of range (a newer Tandem, a hand-edited file) reads as the part's classic choice.
            assertEquals(DuoParts.art(p, p.classic), DuoParts.art(p, p.count + 3))
        }
    }

    @Test fun theOldWardrobeFolds() {
        // Hairstyles Duos don't have become crests.
        for (v in 24 until AvatarPart.Hair.count) assertTrue(DuoParts.art(AvatarPart.Hair, v) < DuoParts.Crest.COUNT)
        // Every hat becomes a finish: soft hats matte, the beret two-tone, a crown metal, a helmet frosted.
        val f = DuoParts.Finish
        assertEquals(f.GLOSS, DuoParts.art(AvatarPart.Headwear, 0))
        assertEquals(f.MATTE, DuoParts.art(AvatarPart.Headwear, 12))
        assertEquals(f.TWO_TONE, DuoParts.art(AvatarPart.Headwear, 14))
        assertEquals(f.METAL, DuoParts.art(AvatarPart.Headwear, 6))
        assertEquals(f.FROSTED, DuoParts.art(AvatarPart.Headwear, 32))
        assertEquals(f.SPECKLE, DuoParts.art(AvatarPart.Headwear, 28))
        for (h in 0 until AvatarPart.Headwear.count) assertTrue(DuoParts.art(AvatarPart.Headwear, h) in DuoParts.options(AvatarPart.Headwear))
        // Every pair of glasses becomes a bezel: the monocle a camera lens.
        assertEquals(DuoParts.Bezel.LENS, DuoParts.art(AvatarPart.Glasses, 14))
        assertEquals(DuoParts.Bezel.VISOR, DuoParts.art(AvatarPart.Glasses, 10))
        // An outfit becomes an emblem and a Bottom shape; the blazer the plain pad on a boxy Bottom.
        assertEquals(DuoParts.Emblem.PAD, DuoParts.emblemOf(5))
        assertEquals(DuoParts.Base.BOXY, DuoParts.baseOf(5))
        for (t in 0 until AvatarPart.Top.count) {
            assertTrue(DuoParts.emblemOf(t) in 0 until DuoParts.Emblem.COUNT)
            assertTrue(DuoParts.baseOf(t) in 0 until DuoParts.Base.COUNT)
        }
        // Every emblem on every Bottom shape has a number Me saves, which reads back as itself.
        for (e in 0 until DuoParts.Emblem.COUNT) for (n in 0 until DuoParts.Base.COUNT) {
            val t = DuoParts.topFor(e, n)
            assertEquals(e, DuoParts.emblemOf(t))
            assertEquals(n, DuoParts.baseOf(t))
        }
    }

    @Test fun anOldPlazaFileLoadsAsItWas() {
        // A plaza.json from before the Duos (version 2): its numbers are kept as they are, and read as a Duo.
        val text = """{"v":2,"on":true,"made":true,"me":{"avatar":{"shape":1,"eyes":0,"hair":9,"headwear":14,"top":5,"topColor":10,"glasses":14,"theme":5},"name":"Ann"},"passes":1}"""
        val d = PlazaStore.decode(text)
        val me = d.me.avatar
        assertEquals(AvatarSpec(shape = 1, eyes = 0, hair = 9, headwear = 14, top = 5, topColor = 10, glasses = 14, theme = 5), me)
        assertEquals("Ann", d.me.name)
        assertEquals(DuoParts.WIDE, DuoParts.art(me, AvatarPart.Shape))
        // The beret is a two-tone finish, the monocle a camera lens on the bezel, the blazer a boxy Bottom.
        assertEquals(DuoParts.Finish.TWO_TONE, DuoParts.art(me, AvatarPart.Headwear))
        assertEquals(DuoParts.Bezel.LENS, DuoParts.art(me, AvatarPart.Glasses))
        assertEquals(DuoParts.Base.BOXY, DuoParts.baseOf(me.top))
        // Mint Top, sky Bottom.
        assertEquals(0xFF8EECC8, AvatarColors.shell[me.skin])
        assertEquals(0xFF8FD3FF, AvatarColors.shell[me.topColor])
        // Saved again, the numbers stay.
        assertEquals(d, PlazaStore.decode(PlazaStore.encode(d)))
    }

    @Test fun aCardFromAnOlderTandemKeepsItsNumbers() {
        val r = Random(9)
        repeat(200) {
            val s = AvatarSpec(
                shape = r.nextInt(AvatarPart.Shape.count), hair = r.nextInt(AvatarPart.Hair.count), headwear = r.nextInt(AvatarPart.Headwear.count),
                top = r.nextInt(AvatarPart.Top.count), glasses = r.nextInt(AvatarPart.Glasses.count), earrings = r.nextInt(AvatarPart.Earrings.count),
            )
            assertEquals(s, AvatarCodec.decode(AvatarCodec.encode(s)))
        }
    }

    @Test fun surprisesUseOnlyOfferedChoices() {
        val rnd = Random(3)
        repeat(500) {
            val s = AvatarSpec.random(rnd)
            for (p in AvatarPart.entries) {
                if (p.isStep) continue
                assertTrue("${p.name} ${s[p]} isn't offered", DuoParts.options(p).any { it == s[p] } || p == AvatarPart.Top)
            }
            assertTrue(DuoParts.topFor(DuoParts.emblemOf(s.top), DuoParts.baseOf(s.top)) == s.top)
        }
    }
}
