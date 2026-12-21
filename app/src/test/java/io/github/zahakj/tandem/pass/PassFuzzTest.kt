package io.github.zahakj.tandem.pass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.random.Random

/**
 * Everything Tandem Pass reads off the radio, fed hostile bytes: random ones and mutations of good cards and messages
 * (flipped bits, set bytes, cut, grown, spliced, length bytes bent), some re-signed so the checks after the signature
 * get them too. Nothing may throw, nothing may allocate more than a little, and whatever is taken must be within the
 * card's bounds. Deterministic: one seed, the same inputs every run.
 */
class PassFuzzTest {
    private val now = 1_795_000_000_000L
    private val rnd = Random(0x7A55)
    private val alice = PassIdentity(Random(31).nextBytes(32))
    private val bob = PassIdentity(Random(32).nextBytes(32))
    private val nonce = Random(33).nextBytes(CardCodec.NONCE_BYTES)

    private val cards = listOf(
        PassCard(alice.publicKey, now, AvatarSpec(), "Alice", 3, 12),
        PassCard(alice.publicKey, now, AvatarSpec.random(Random(1)), "ÉmilieŹ", 16, 999_999, "Kirby's Dream Land", "Tetris"),
        PassCard(alice.publicKey, now - 1000, AvatarSpec.random(Random(2)), "パス", 1, 0, null, "ポケモン", listOf(CardExtension(7, ByteArray(40) { it.toByte() }))),
        PassCard(alice.publicKey, now, AvatarSpec.random(Random(3)), "مرحبا", 9, 5, "a".repeat(48), "b".repeat(48)),
    )
    private val bodies = cards.map { CardCodec.body(it) }
    private val wires = cards.map { CardCodec.seal(it, alice, nonce) }

    /** Bytes this thread allocated so far, or null where the JVM can't tell (HotSpot's ThreadMXBean, by reflection). */
    private val allocated: () -> Long? = runCatching {
        val bean = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
        val sun = Class.forName("com.sun.management.ThreadMXBean")
        sun.getMethod("setThreadAllocatedMemoryEnabled", Boolean::class.javaPrimitiveType).invoke(bean, true)
        val get = sun.getMethod("getThreadAllocatedBytes", Long::class.javaPrimitiveType)
        val id = Thread.currentThread().id
        get.invoke(bean, id) as Long
        val f: () -> Long? = { get.invoke(bean, id) as Long }
        f
    }.getOrElse { { null } }

    private companion object {
        /** What reading a card or message may allocate: a few copies of at most 512 bytes. */
        const val PARSE_BUDGET = 16L * 1024
        /** With a signature checked or made too (Tink allocates a fixed amount per signature, whatever the input). */
        const val SIGNATURE_BUDGET = 1536L * 1024
    }

    /** Off while the first inputs warm up class loading and tables. */
    private var measuring = false

    private fun mutate(src: ByteArray): ByteArray {
        var b = src.copyOf()
        repeat(1 + rnd.nextInt(4)) {
            b = when (rnd.nextInt(8)) {
                0 -> b.also { if (it.isNotEmpty()) { val i = rnd.nextInt(it.size); it[i] = (it[i].toInt() xor (1 shl rnd.nextInt(8))).toByte() } }
                1 -> b.also { if (it.isNotEmpty()) it[rnd.nextInt(it.size)] = rnd.nextInt(256).toByte() }
                2 -> b.copyOf(if (b.isEmpty()) 0 else rnd.nextInt(b.size))
                3 -> b + rnd.nextBytes(rnd.nextInt(1, 80))
                4 -> if (b.size < 2) b else { val i = rnd.nextInt(b.size); val n = rnd.nextInt(1, minOf(40, b.size - i) + 1); b.copyOfRange(0, i) + b.copyOfRange(minOf(b.size, i + n), b.size) }
                5 -> { val i = rnd.nextInt(b.size + 1); b.copyOfRange(0, i) + rnd.nextBytes(rnd.nextInt(1, 40)) + b.copyOfRange(i, b.size) }
                // The bytes a length or count lives in, made huge, zero or off by one.
                6 -> b.also { if (it.size > 41) { val i = 41 + rnd.nextInt(minOf(it.size - 41, 120)); it[i] = listOf(0, 1, 0x7f, 0x80, 0xfe, 0xff, it[i] + 1, it[i] - 1)[rnd.nextInt(8)].toByte() } }
                else -> { val o = (bodies + wires)[rnd.nextInt(bodies.size + wires.size)]; val i = rnd.nextInt(minOf(b.size, o.size) + 1); b.copyOfRange(0, i) + o.copyOfRange(i, o.size) }
            }
        }
        return b
    }

    private fun input(i: Int): ByteArray = when (i % 4) {
        0 -> rnd.nextBytes(rnd.nextInt(0, 700))
        else -> mutate((bodies + wires)[rnd.nextInt(bodies.size + wires.size)])
    }

    /** A card that was taken must be one the Plaza can show safely. */
    private fun bounded(c: PassCard) {
        assertEquals(Ed25519.PUBLIC_BYTES, c.publicKey.size)
        assertTrue(c.name.codePointCount(0, c.name.length) <= CardCodec.MAX_NAME_CHARS)
        for (t in listOfNotNull(c.favorite, c.recent)) assertTrue(t.codePointCount(0, t.length) <= CardCodec.MAX_TITLE_CHARS)
        assertTrue(c.greeting in 1..Greetings.COUNT)
        assertTrue(c.passes in 0..CardCodec.MAX_PASSES)
        assertTrue(c.extensions.sumOf { it.data.size } <= CardCodec.MAX_BODY)
        for (p in AvatarPart.entries) assertTrue(c.avatar[p] in 0 until p.count)
        for (s in listOfNotNull(c.name, c.favorite, c.recent)) assertClean(s)
    }

    private fun assertClean(s: String) {
        var i = 0
        var marks = 0
        while (i < s.length) {
            val cp = s.codePointAt(i)
            i += Character.charCount(cp)
            val t = Character.getType(cp)
            if (cp == 0x200C || cp == 0x200D) {
                // A joiner only between two characters that show, never beside a space or another joiner.
                assertTrue("joiner at an end of $s", i - 1 > 0 && i < s.length)
                val before = s.codePointBefore(i - 1)
                val after = s.codePointAt(i)
                for (n in listOf(before, after)) assertFalse("joiner beside a space or joiner in $s", n == 0x20 || n == 0x200C || n == 0x200D)
                marks = 0
                continue
            }
            if (t == Character.FORMAT.toInt() || t == Character.CONTROL.toInt() ||
                t == Character.SURROGATE.toInt() || t == Character.PRIVATE_USE.toInt() || t == Character.UNASSIGNED.toInt()) fail("format or control U+%04X in %s".format(cp, s))
            val mark = t == Character.NON_SPACING_MARK.toInt() || t == Character.ENCLOSING_MARK.toInt() || t == Character.COMBINING_SPACING_MARK.toInt()
            marks = if (mark) marks + 1 else 0
            assertTrue("too many marks in a row", marks <= CardCodec.MAX_MARKS)
        }
        assertEquals(s.trim(), s)
    }

    /** The most each decoder allocated on one input, printed with the results. */
    private val most = sortedMapOf<String, Long>()

    /** Runs [block] on hostile [data]: it must not throw, nor allocate more than [budget] bytes. */
    private inline fun <T> hostile(what: String, data: ByteArray, budget: Long = PARSE_BUDGET, block: () -> T): T? {
        val before = allocated()
        val r = try { block() } catch (t: Throwable) {
            fail("$what threw ${t.javaClass.simpleName} on ${data.size} bytes: ${data.joinToString("") { "%02x".format(it) }}")
            null
        }
        val after = allocated()
        if (measuring && before != null && after != null) {
            val used = after - before
            if (used > (most[what] ?: 0L)) most[what] = used
            assertTrue("$what allocated $used bytes on ${data.size}", used <= budget)
        }
        return r
    }

    @Test fun decodersNeverThrowOnHostileBytes() {
        val started = System.nanoTime()
        var taken = 0
        var opened = 0
        repeat(100_000) { i ->
            measuring = i >= 500
            val data = input(i)
            hostile("parse", data) { CardCodec.parse(data) }?.let { bounded(it); taken++ }
            when (val c = hostile("open", data, SIGNATURE_BUDGET) { CardCodec.open(data, nonce, now) }) {
                is CardCheck.Good -> {
                    // Every byte of a wire is signed: only an untouched card can open.
                    assertTrue(wires.any { it.contentEquals(data) })
                    bounded(c.card); opened++
                }
                else -> {}
            }
            hostile("avatar", data) { AvatarCodec.decode(data) }?.let { s -> for (p in AvatarPart.entries) assertTrue(s[p] in 0 until p.count) }
            hostile("nonce", data) { PassProtocol.readNonce(data); PassProtocol.readKey(data) }
            hostile("beacon", data) { Beacon.token(data) }
            hostile("verify", data, SIGNATURE_BUDGET) { Ed25519.verify(data.copyOf(32), data, data.copyOf(64)) }
            val asName = String(data, Charsets.UTF_8)
            val asTitle = String(data, Charsets.UTF_16BE)
            hostile("name", data) { CardCodec.cleanName(asName) }?.let(::assertClean)
            hostile("title", data) { CardCodec.cleanTitle(asTitle) }?.let(::assertClean)
        }
        // The mutations reach past the parser: some bodies still read (the signature is what turns them away).
        assertTrue("only $taken bodies parsed", taken > 1_000)
        // Untouched cards come through (the mutations sometimes change nothing): the decoder isn't refusing everything.
        assertTrue("no card opened", opened > 0)
        val seconds = (System.nanoTime() - started) / 1e9
        println("PassFuzzTest: 100000 inputs in %.1f s, $taken bodies parsed, $opened untouched cards opened, most allocated: $most".format(seconds))
        // Hostile bytes cost no more than good ones: the whole run stays well within a couple of minutes.
        assertTrue("took $seconds s", seconds < 120)
    }

    @Test fun reSignedHostileCardsAreBoundedOrRefused() {
        // A stranger signs whatever they like with their own key: everything after the signature must still hold.
        var good = 0
        repeat(20_000) {
            val body = mutate(bodies[rnd.nextInt(bodies.size)])
            // Keep the version and the key, so the signature is checked and good.
            if (body.size < 33) return@repeat
            System.arraycopy(bodies[0], 0, body, 0, 33)
            val wire = body + alice.sign(CardCodec.message(body, nonce))
            when (val c = hostile("open signed", wire, SIGNATURE_BUDGET) { CardCodec.open(wire, nonce, now) }) {
                is CardCheck.Good -> { bounded(c.card); good++ }
                else -> {}
            }
        }
        assertTrue("only $good signed mutations taken", good > 500)
    }

    @Test fun sessionsNeverThrowAndTakeOneHelloAndOneWave() {
        repeat(20_000) { i ->
            measuring = i >= 500
            val s = ServerSession(rnd.nextBytes(16), bob.publicKey, { n -> CardCodec.seal(PassCard(bob.publicKey, now, AvatarSpec(), "Bob", 1, 1), bob, n) }, { true }, { false })
            val c = ClientSession(rnd.nextBytes(16), alice.publicKey, rnd.nextBytes(8), { n -> CardCodec.seal(cards[0], alice, n) })
            val good = c.hello(s.nonceMessage)!!
            val hello = if (i % 3 == 0) good else if (i % 3 == 1) mutate(good) else rnd.nextBytes(rnd.nextInt(0, 600))
            val r = hostile("onHello", hello, SIGNATURE_BUDGET) { s.onHello(hello, now) }
            // Every byte of a hello that matters is signed or checked: only the good one, or one differing in the finder's
            // nonce or beacon token (which the server only echoes or ignores), can ever be taken.
            if (r is PassResult.Met) assertTrue("a mutated hello was taken", hello.size == good.size && hello.copyOfRange(PassProtocol.HELLO_HEAD, hello.size).contentEquals(good.copyOfRange(PassProtocol.HELLO_HEAD, good.size)) && hello[0] == good[0])
            // A second hello is never read, good or not.
            assertTrue(s.onHello(good, now) is PassResult.Refused)
            val reply = s.cardMessage()
            val card = if (reply != null && i % 2 == 0) reply else mutate(reply ?: wires[0])
            hostile("onCard", card, SIGNATURE_BUDGET) { c.onCard(card, now) }
            val wave = rnd.nextBytes(rnd.nextInt(0, 3))
            hostile("onWave", wave) { s.onWave(wave) }
            assertFalse(s.onWave(byteArrayOf(1)) && wave.size == 1 && s.peer != null)
            // Nonce reads from nowhere.
            val junk = if (i % 2 == 0) mutate(s.nonceMessage) else rnd.nextBytes(rnd.nextInt(0, 80))
            hostile("hello", junk, SIGNATURE_BUDGET) { ClientSession(rnd.nextBytes(16), alice.publicKey, rnd.nextBytes(8), { n -> CardCodec.seal(cards[0], alice, n) }).hello(junk) }
        }
    }

    @Test fun namesCantHideOrStack() {
        // Direction overrides, zero widths, a tower of combining marks, invisible fillers and a lone surrogate.
        assertEquals("evil", CardCodec.cleanName("‮evil​⁦"))
        assertEquals("á̂̃b", CardCodec.cleanName("á̂̃̄̅̆b"))
        assertEquals("x", CardCodec.cleanName("́̂x"))
        assertEquals("", CardCodec.cleanName("ㅤᅟ⠀ﾠ"))
        assertEquals("ab", CardCodec.cleanName("a\uD800b"))
        // A space that would be the last character is left off (names used to end in one).
        assertEquals("abcdefghijk", CardCodec.cleanName("abcdefghijk lmn"))
        // Scripts and emoji that need their marks keep them.
        assertEquals("नमस्ते", CardCodec.cleanName("नमस्ते"))
        assertEquals("1️⃣", CardCodec.cleanName("1️⃣"))
        // Joiners between letters stay (Persian, Indic conjuncts, emoji families); anywhere else they go.
        assertEquals("می‌خواهم", CardCodec.cleanName("می‌خواهم"))
        assertEquals("क्‍ष", CardCodec.cleanName("क्‍ष"))
        assertEquals("👨‍👩", CardCodec.cleanName("👨‍👩"))
        assertEquals("ab", CardCodec.cleanName("‍ab‍"))
        assertEquals("a b", CardCodec.cleanName("a ‍ b"))
        assertEquals("a‍b", CardCodec.cleanName("a‍‌‍b"))
    }

    @Test fun cardsFromTheFarPastOrFutureAreRefused() {
        // A time that makes now - time overflow to Long.MIN_VALUE, whose abs is negative: it used to pass.
        val t = now - Long.MIN_VALUE
        val wire = CardCodec.seal(PassCard(alice.publicKey, t, AvatarSpec(), "Old", 1, 1), alice, nonce)
        assertEquals(CardProblem.Clock, (CardCodec.open(wire, nonce, now) as CardCheck.Bad).problem)
        val neg = CardCodec.seal(PassCard(alice.publicKey, -1, AvatarSpec(), "Neg", 1, 1), alice, nonce)
        assertEquals(CardProblem.Clock, (CardCodec.open(neg, nonce, now) as CardCheck.Bad).problem)
    }

    @Test fun hugeCountsAndUnknownGreetingsAreTamed() {
        val body = CardCodec.body(PassCard(alice.publicKey, now, AvatarSpec(), "Max", 3, Int.MAX_VALUE))
        val c = CardCodec.parse(body)!!
        assertEquals(CardCodec.MAX_PASSES, c.passes)
        // Greeting byte 200 (a newer Tandem's, or made up) reads as the default.
        val at = 1 + 32 + 8 + 1 + AvatarCodec.SIZE + 1 + 3
        val bent = body.copyOf().also { it[at] = 200.toByte() }
        assertEquals(Greetings.DEFAULT, CardCodec.parse(bent)!!.greeting)
        assertNull(CardCodec.parse(ByteArray(0)))
    }
}
