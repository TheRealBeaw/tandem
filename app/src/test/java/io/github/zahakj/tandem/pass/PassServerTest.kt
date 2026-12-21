package io.github.zahakj.tandem.pass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID
import kotlin.random.Random

/** The found side for every connection at once (PassServer.kt): admission, slots, deadlines, writes and budgets. */
class PassServerTest {
    private val t0 = 1_795_000_000_000L
    private val rnd = Random(41)
    private val alice = PassIdentity(rnd.nextBytes(32))
    private val bob = PassIdentity(rnd.nextBytes(32))
    private var active = true
    private val metCards = ArrayList<PassCard>()
    private val waved = ArrayList<Triple<String, Boolean, Boolean>>()

    private fun card(id: PassIdentity, name: String) = PassCard(id.publicKey, t0, AvatarSpec(), name, 2, 3)

    private fun server(planner: PassPlanner = PassPlanner()) = PassServer(
        planner,
        nonce = { rnd.nextBytes(CardCodec.NONCE_BYTES) },
        self = { bob.publicKey },
        cardFor = { n -> CardCodec.seal(card(bob, "Bob"), bob, n) },
        waveFor = { true },
        blocked = { false },
        active = { active },
        met = { metCards.add(it) },
        waves = { k, s, t -> waved.add(Triple(k, s, t)) },
    )

    /** What a finder would write after reading [nonceMsg]. */
    private fun helloFor(nonceMsg: ByteArray, id: PassIdentity = alice) =
        ClientSession(rnd.nextBytes(16), id.publicKey, rnd.nextBytes(8), { n -> CardCodec.seal(card(id, "Alice"), id, n) }).hello(nonceMsg)!!

    private fun PassServer.nonce(address: String, now: Long = t0) = read(address, PassProtocol.NONCE, 0, now)

    @Test fun aWholeSwap() {
        val s = server()
        val n = s.nonce("A")
        assertEquals(PassServer.Status.Ok, n.status)
        assertEquals(PassServer.Status.Ok, s.write("A", PassProtocol.HELLO, false, 0, helloFor(n.value!!), t0 + 10))
        assertEquals("Alice", metCards.single().name)
        val reply = s.read("A", PassProtocol.CARD, 0, t0 + 20)
        assertEquals(PassServer.Status.Ok, reply.status)
        // A long read asks again at an offset: the same bytes, from there.
        assertTrue(s.read("A", PassProtocol.CARD, 100, t0 + 21).value!!.contentEquals(reply.value!!.copyOfRange(100, reply.value!!.size)))
        assertEquals(PassServer.Status.BadOffset, s.read("A", PassProtocol.CARD, reply.value!!.size + 1, t0 + 22).status)
        assertEquals(PassServer.Status.Ok, s.write("A", PassProtocol.WAVE, false, 0, byteArrayOf(1), t0 + 30))
        assertTrue(waved.single().third)
    }

    @Test fun aConnectionAloneIsNothing() {
        // A gamepad or earbuds: connected, never a request to us. Never a slot, never a deadline, never hung up.
        val s = server()
        s.connected("pad", t0)
        assertTrue(s.holding.isEmpty())
        assertNull(s.nextDeadline())
        assertTrue(s.expired(t0 + 10 * PassServer.DEADLINE_MS).isEmpty())
        // Nor do reads of anything but the nonce, or writes, admit anyone.
        assertEquals(PassServer.Status.Fail, s.read("pad", PassProtocol.CARD, 0, t0).status)
        assertEquals(PassServer.Status.Fail, s.write("pad", PassProtocol.HELLO, false, 0, ByteArray(10), t0))
        assertEquals(PassServer.Status.Fail, s.execute("pad", true, t0))
        assertTrue(s.holding.isEmpty())
    }

    @Test fun slotsAreFewTimedAndCoolDown() {
        val s = server()
        assertEquals(PassServer.Status.Ok, s.nonce("A").status)
        assertEquals(PassServer.Status.Ok, s.nonce("B").status)
        // Both slots taken: a third waits its turn.
        assertEquals(PassServer.Status.Fail, s.nonce("C").status)
        assertEquals(t0 + PassServer.DEADLINE_MS, s.nextDeadline())
        assertTrue(s.expired(t0 + PassServer.DEADLINE_MS - 1).isEmpty())
        assertEquals(setOf("A", "B"), s.expired(t0 + PassServer.DEADLINE_MS).toSet())
        // Their time is up and they can't take a slot again at once, by reconnecting or otherwise.
        val later = t0 + PassServer.DEADLINE_MS + 1
        s.connected("A", later)
        assertEquals(PassServer.Status.Fail, s.nonce("A", later).status)
        assertEquals(PassServer.Status.Ok, s.nonce("C", later).status)
        assertEquals(PassServer.Status.Ok, s.nonce("A", later + PassServer.COOLDOWN_MS).status)
    }

    @Test fun reconnectingDropsTheOldSession() {
        val s = server()
        val first = s.nonce("A").value!!
        s.connected("A", t0 + 1)
        assertTrue(s.holding.isEmpty())
        // The hello for the old nonce has nowhere to go.
        assertEquals(PassServer.Status.Fail, s.write("A", PassProtocol.HELLO, false, 0, helloFor(first), t0 + 2))
        assertTrue(metCards.isEmpty())
    }

    @Test fun privateModeAnswersNothingPreparedWritesIncluded() {
        val s = server()
        val hello = helloFor(s.nonce("A").value!!)
        // Prepared in two parts while passing, then private mode comes on before they are carried out.
        assertEquals(PassServer.Status.Ok, s.write("A", PassProtocol.HELLO, true, 0, hello.copyOfRange(0, 100), t0))
        assertEquals(PassServer.Status.Ok, s.write("A", PassProtocol.HELLO, true, 100, hello.copyOfRange(100, hello.size), t0))
        active = false
        assertEquals(PassServer.Status.Fail, s.execute("A", true, t0 + 1))
        assertTrue(metCards.isEmpty())
        assertEquals(PassServer.Status.Fail, s.nonce("B").status)
        assertEquals(PassServer.Status.Fail, s.read("A", PassProtocol.CARD, 0, t0).status)
    }

    @Test fun preparedWritesGoInOrderAndNeverPastOneValue() {
        val s = server()
        val hello = helloFor(s.nonce("A").value!!)
        assertEquals(PassServer.Status.Ok, s.write("A", PassProtocol.HELLO, true, 0, hello.copyOfRange(0, 50), t0))
        // A gap, a repeat or a negative offset is refused.
        assertEquals(PassServer.Status.BadOffset, s.write("A", PassProtocol.HELLO, true, 60, ByteArray(5), t0))
        assertEquals(PassServer.Status.BadOffset, s.write("A", PassProtocol.HELLO, true, 0, ByteArray(5), t0))
        assertEquals(PassServer.Status.Fail, s.write("A", PassProtocol.HELLO, true, -1, ByteArray(5), t0))
        assertEquals(PassServer.Status.Ok, s.write("A", PassProtocol.HELLO, true, 50, hello.copyOfRange(50, hello.size), t0))
        // Growing past 512 bytes is refused, and a single value past it too.
        assertEquals(PassServer.Status.BadOffset, s.write("A", PassProtocol.HELLO, true, hello.size, ByteArray(PassProtocol.MAX_VALUE), t0))
        assertEquals(PassServer.Status.Fail, s.write("A", PassProtocol.WAVE, false, 0, ByteArray(PassProtocol.MAX_VALUE + 1), t0))
        assertEquals(PassServer.Status.Ok, s.execute("A", true, t0 + 1))
        assertEquals(1, metCards.size)
        // Only HELLO and WAVE take writes.
        assertEquals(PassServer.Status.Fail, s.write("A", PassProtocol.NONCE, false, 0, ByteArray(1), t0))
        assertEquals(PassServer.Status.Fail, s.write("A", UUID.randomUUID(), false, 0, ByteArray(1), t0))
        // A write at an offset outside a prepared write is refused.
        assertEquals(PassServer.Status.Fail, s.write("A", PassProtocol.WAVE, false, 1, byteArrayOf(1), t0))
    }

    @Test fun executeFalseDropsWhatWasPrepared() {
        val s = server()
        val hello = helloFor(s.nonce("A").value!!)
        s.write("A", PassProtocol.HELLO, true, 0, hello, t0)
        assertEquals(PassServer.Status.Ok, s.execute("A", false, t0))
        assertEquals(PassServer.Status.Ok, s.execute("A", true, t0))
        assertTrue(metCards.isEmpty())
    }

    @Test fun nonceReadsAreChargedApartFromSwaps() {
        val planner = PassPlanner(maxPerHour = 1, maxUnproven = 2)
        val s = server(planner)
        // Two nonce reads that never say hello use up the unproven answers...
        assertNotNull(s.nonce("X1").value)
        assertNotNull(s.nonce("X2").value)
        s.expired(t0 + PassServer.DEADLINE_MS)
        assertNull(s.nonce("Y", t0 + PassServer.DEADLINE_MS).value)
        // ...but not the swap: an hour on, a real one goes through, and is charged as a swap, not as unproven.
        val t1 = t0 + PassPlanner.HOUR_MS
        val n = s.nonce("Z", t1).value!!
        assertEquals(PassServer.Status.Ok, s.write("Z", PassProtocol.HELLO, false, 0, helloFor(n), t1))
        assertFalse(planner.canAnswer(t1 + 1))
        assertTrue(planner.answering(t1 + 1))
        // A second swap this hour is refused before its signature is checked.
        val n2 = s.nonce("W", t1 + 2).value!!
        assertEquals(PassServer.Status.Fail, s.write("W", PassProtocol.HELLO, false, 0, helloFor(n2, bob), t1 + 3))
        assertEquals(1, metCards.size)
    }

    @Test fun hostileSequencesNeverThrow() {
        val s = server(PassPlanner(maxPerHour = 1000, maxUnproven = 1000))
        val uuids = listOf(PassProtocol.NONCE, PassProtocol.HELLO, PassProtocol.CARD, PassProtocol.WAVE, UUID.randomUUID())
        var now = t0
        repeat(50_000) {
            now += rnd.nextLong(0, 3_000)
            val a = "D" + rnd.nextInt(6)
            val u = uuids[rnd.nextInt(uuids.size)]
            when (rnd.nextInt(7)) {
                0 -> s.connected(a, now)
                1 -> s.disconnected(a, now)
                2 -> s.read(a, u, rnd.nextInt(-2, 600), now)
                3 -> s.write(a, u, rnd.nextBoolean(), rnd.nextInt(-2, 600), rnd.nextBytes(rnd.nextInt(0, 700)), now)
                4 -> s.execute(a, rnd.nextBoolean(), now)
                5 -> s.expired(now)
                else -> s.read(a, PassProtocol.NONCE, 0, now).value?.let { s.write(a, PassProtocol.HELLO, false, 0, helloFor(it), now) }
            }
            assertTrue(s.holding.size <= PassServer.MAX_PEERS)
            s.nextDeadline()?.let { d -> assertTrue(d <= now + PassServer.DEADLINE_MS) }
        }
    }
}
