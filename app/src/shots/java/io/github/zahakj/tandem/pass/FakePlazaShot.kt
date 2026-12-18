package io.github.zahakj.tandem.pass

import io.github.zahakj.tandem.data.PlazaStore
import org.junit.Test
import java.io.File
import kotlin.random.Random

/** Writes a plaza.json of made-up visitors (fake names and keys) for screenshots, next to [base]'s own card. */
class FakePlazaShot {
    @Test fun write() {
        val dir = File(System.getProperty("tandem.shots") ?: return).apply { mkdirs() }
        val base = File(dir, "plaza-base.json").takeIf { it.exists() }?.readText()?.let { PlazaStore.decode(it) } ?: PlazaData(v = 2, on = true, made = true)
        val r = Random(21)
        val names = listOf("Mika", "Juno", "Rafi", "Lumi", "Tomo", "Zara", "Bo", "Nell", "Kit", "Ode", "Pia", "Sol")
        val games = listOf("Star Courier", "Moss Garden", "Tiny Racers", null, "Cloud Kitchen", "Puzzle Pier", null, "Neon Valley", "Ghost Lanterns", "Paper Wings", null, "Sky Arcade")
        val now = System.currentTimeMillis()
        val visitors = names.mapIndexed { i, n ->
            val key = "f%063x".format(i + 1)
            val times = listOf(2, 1, 3, 5, 1, 2, 1, 4, 1, 2, 7, 1)[i]
            Visitor(
                key = key, name = n, greeting = 1 + r.nextInt(16), avatar = AvatarSpec.random(r), favorite = games[i],
                theirPasses = 4 + i * 7, firstMet = now - (i + 1) * 86_400_000L, lastMet = now - i * 3_600_000L, times = times, fresh = i < 3,
            )
        }
        val d = base.copy(visitors = visitors, passes = base.passes + 30)
        File(dir, "plaza-fake.json").writeText(PlazaStore.encode(d))
    }
}
