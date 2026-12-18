package io.github.zahakj.tandem.pass

import io.github.zahakj.tandem.data.PlazaStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The maker's second edition (Avatar.kt): noses, the steps, the new colours, randomising and migrating old characters. */
class AvatarSpecTest {

    @Test fun stepsReadTheirMiddleWhenOutOfRange() {
        for (p in listOf(AvatarPart.Height, AvatarPart.Build, AvatarPart.EyeSize, AvatarPart.EyeGap)) {
            assertTrue(p.name, p.isStep)
            assertEquals(p.name, 2, p.classic)
            assertEquals(p.name, 2, AvatarSpec()[p])
        }
        assertEquals(2, AvatarSpec(height = 9).clean().height)
        assertEquals(2, AvatarSpec(eyeGap = -3).clean().eyeGap)
        // Styles still read as their first choice.
        assertEquals(0, AvatarSpec(nose = 40).clean().nose)
        assertTrue(AvatarPart.entries.filter { !it.isStep }.all { it.classic == 0 })
    }

    @Test fun newPartsGoOnTheCard() {
        val s = AvatarSpec(nose = 6, height = 4, build = 0, eyeSize = 1, eyeGap = 3, skin = 17, hairColor = 15, topColor = 16)
        val b = AvatarCodec.encode(s)
        assertEquals(1 + AvatarPart.entries.size, b.size)
        assertEquals(s, AvatarCodec.decode(b))
        // A card from a Tandem before the second edition: its character keeps the classic nose, height and eyes.
        val old = b.copyOf(1 + AvatarPart.Beard.ordinal + 1)
        val got = AvatarCodec.decode(old)!!
        assertEquals(0, got.nose)
        assertEquals(2, got.height)
        assertEquals(2, got.build)
        assertEquals(2, got.eyeSize)
        assertEquals(2, got.eyeGap)
        assertEquals(17, got.skin)
        // A newer Tandem's step this one doesn't have reads as the middle.
        val odd = b.copyOf().also { it[1 + AvatarPart.Height.ordinal] = 77 }
        assertEquals(2, AvatarCodec.decode(odd)!!.height)
    }

    @Test fun oldPlazaFilesMigrate() {
        // A plaza.json written before the second edition: no "v", no nose or steps.
        val text = """{"on":true,"made":true,"me":{"avatar":{"shape":3,"skin":7,"eyes":4,"hair":12,"hairColor":9,"headwear":6,"top":20,"glasses":2,"theme":8,"beard":1},"name":"Ann","greeting":5},
            |"passes":4,"visitors":[{"key":"ab","name":"Ben","greeting":3,"avatar":{"shape":1,"skin":11,"hair":40,"theme":2},"firstMet":1,"lastMet":2}]}""".trimMargin()
        val d = PlazaStore.decode(text)
        assertEquals(PassBook.VERSION, d.v)
        val me = d.me.avatar
        assertEquals(AvatarSpec(shape = 3, skin = 7, eyes = 4, hair = 12, hairColor = 9, headwear = 6, top = 20, glasses = 2, theme = 8, beard = 1), me)
        assertEquals(0, me.nose)
        assertEquals(listOf(2, 2, 2, 2), listOf(me.height, me.build, me.eyeSize, me.eyeGap))
        assertEquals("Ann", d.me.name)
        assertEquals(4, d.passes)
        // Everyone met comes along too, a choice this Tandem doesn't have tidied.
        val ben = d.visitors.single().avatar
        assertEquals(11, ben.skin)
        assertEquals(0, ben.hair)
        // Saved again it says its version, and reads back the same.
        val again = PlazaStore.decode(PlazaStore.encode(d))
        assertEquals(d, again)
        assertTrue(PlazaStore.encode(d).contains("\"v\":${PassBook.VERSION}"))
    }

    @Test fun migrationKeepsTodaysCharactersAsTheyAre() {
        val s = AvatarSpec(nose = 5, height = 0, build = 4, eyeSize = 3, eyeGap = 1)
        assertEquals(s, AvatarSpec.migrate(s, PassBook.VERSION))
        // From version 1 the steps go back to classic, since that file can't have held them.
        assertEquals(AvatarSpec(), AvatarSpec.migrate(s, 1))
        val d = PlazaData(v = PassBook.VERSION, me = MeCard(avatar = s))
        assertEquals(d, PassBook.migrate(d))
        // A file from a newer Tandem keeps its version.
        assertEquals(9, PassBook.migrate(PlazaData(v = 9)).v)
    }

    @Test fun randomLooksLeanToTheMiddleSteps() {
        val rnd = Random(11)
        val crowd = List(3000) { AvatarSpec.random(rnd) }
        for (p in listOf(AvatarPart.Height, AvatarPart.Build, AvatarPart.EyeSize, AvatarPart.EyeGap)) {
            val counts = IntArray(p.count)
            for (s in crowd) counts[s[p]]++
            assertTrue("${p.name} ${counts.toList()}", counts.all { it > 0 })
            assertTrue("${p.name} ${counts.toList()}", counts[2] > counts[0] && counts[2] > counts[4])
            assertTrue("${p.name} ${counts.toList()}", counts[0] + counts[4] < crowd.size / 4)
        }
        assertEquals(AvatarPart.Nose.count, crowd.map { it.nose }.toSet().size)
        // Every random look is already tidy, and the same seed gives the same crowd.
        assertTrue(crowd.all { it == it.clean() })
        val again = Random(11).let { r -> List(20) { AvatarSpec.random(r) } }
        assertEquals(crowd.take(20), again)
    }

    @Test fun colourOrdersShowEveryColourOnce() {
        for (p in listOf(AvatarPart.Skin, AvatarPart.HairColor, AvatarPart.TopColor)) {
            val order = AvatarColors.order(p)!!
            assertEquals(p.name, (0 until p.count).toList(), order.sorted())
        }
        assertEquals(null, AvatarColors.order(AvatarPart.Hair))
        // Every saved colour number has a shell, a glow and a crest colour.
        assertEquals(AvatarPart.Skin.count, AvatarColors.shell.size)
        assertEquals(AvatarPart.EyeColor.count, AvatarColors.glow.size)
        assertEquals(AvatarPart.HairColor.count, AvatarColors.crest.size)
    }
}
