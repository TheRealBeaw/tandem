package io.github.zahakj.tandem.pass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rotation, duty cycle, the hourly cap and who connects (PassPlanner.kt). */
class PassPlannerTest {
    private val t0 = 1_795_000_000_000L
    private val low = byteArrayOf(0, 0, 0, 0, 0, 0, 0, 1)
    private val high = byteArrayOf(0x7f, 0, 0, 0, 0, 0, 0, 0)
    private val top = byteArrayOf(0xff.toByte(), 0, 0, 0, 0, 0, 0, 0)

    @Test fun rotationStaysInItsWindow() {
        for (r in listOf(0.0, 0.25, 0.5, 1.0, -3.0, 7.0)) {
            val next = PassPlanner.nextRotation(t0, r) - t0
            assertTrue(next in (PassPlanner.ROTATE_MS - PassPlanner.ROTATE_JITTER_MS)..(PassPlanner.ROTATE_MS + PassPlanner.ROTATE_JITTER_MS))
        }
        assertTrue(PassPlanner.nextRotation(t0, 0.0) < PassPlanner.nextRotation(t0, 1.0))
        // About fifteen minutes, as promised in the guide.
        assertEquals(15L * 60 * 1000, PassPlanner.nextRotation(t0, 0.5) - t0)
    }

    @Test fun smallerTokenConnectsAndBytesAreUnsigned() {
        assertTrue(PassPlanner.initiates(low, high))
        assertFalse(PassPlanner.initiates(high, low))
        // 0xff is the largest byte, not -1.
        assertTrue(PassPlanner.initiates(high, top))
        assertFalse(PassPlanner.initiates(top, high))
    }

    @Test fun theOtherSideWaitsThenConnects() {
        val p = PassPlanner()
        assertFalse(p.shouldConnect("a", high, low, t0))
        assertFalse(p.shouldConnect("a", high, low, t0 + PassPlanner.FALLBACK_MS - 1))
        assertTrue(p.shouldConnect("a", high, low, t0 + PassPlanner.FALLBACK_MS))
        // Without a token (no scan response heard) it connects at once.
        assertTrue(PassPlanner().shouldConnect("addr", high, null, t0))
    }

    @Test fun aTokenMetIsNotConnectedAgain() {
        val p = PassPlanner()
        assertTrue(p.shouldConnect("b", low, high, t0))
        p.started("b", t0)
        p.finished("b", t0 + 2000)
        assertFalse(p.shouldConnect("b", low, high, t0 + 60_000))
        // Forgotten once it hasn't been heard for longer than a token lives.
        assertTrue(p.shouldConnect("b", low, high, t0 + 60_000 + PassPlanner.TOKEN_MEMORY_MS + 1))
    }

    @Test fun failuresAreRetriedAFewTimes() {
        val p = PassPlanner()
        var t = t0
        repeat(PassPlanner.MAX_TRIES) {
            assertTrue(p.shouldConnect("c", low, high, t))
            p.started("c", t)
            assertFalse(p.shouldConnect("c", low, high, t + 1000))
            t += PassPlanner.RETRY_MS
        }
        assertFalse(p.shouldConnect("c", low, high, t))
    }

    @Test fun swapsAreCappedEachWayAndOnlyOnceTheyCheckOut() {
        val p = PassPlanner(maxPerHour = 2, maxUnproven = 3)
        // Two swaps we started, both checked out: the outgoing cap is reached, answering others still has room.
        p.started("x", t0); p.finished("x", t0 + 1, "k1")
        p.started("y", t0 + 2); p.finished("y", t0 + 3, "k2")
        assertFalse(p.shouldConnect("z", low, high, t0 + 4))
        assertTrue(p.canAnswer(t0 + 4))
        assertTrue(p.answering(t0 + 5)); p.answered(t0 + 6, "k3")
        assertTrue(p.answering(t0 + 7)); p.answered(t0 + 8, "k4")
        assertFalse(p.canAnswer(t0 + 9))
        assertEquals(4, p.recent(t0 + 10))
        // An hour later there is room again.
        assertTrue(p.shouldConnect("z", low, high, t0 + PassPlanner.HOUR_MS + 3))
        assertTrue(p.canAnswer(t0 + PassPlanner.HOUR_MS + 9))
    }

    @Test fun unprovenAttemptsCantUseUpRealSwaps() {
        val p = PassPlanner(maxPerHour = 2, maxUnproven = 3)
        // A stranger reads our nonce three times and leaves: no more unproven answers, but the swap budget is whole.
        repeat(3) { assertTrue(p.answering(t0 + it)) }
        assertFalse(p.answering(t0 + 5))
        assertTrue(p.canAnswer(t0 + 5))
        // Made-up tokens we connect to and that never bring a card: three, then no more connecting out this hour...
        for (i in 0 until 3) { assertTrue(p.shouldConnect("fake$i", low, high, t0 + i)); p.started("fake$i", t0 + i) }
        assertFalse(p.shouldConnect("real", low, high, t0 + 10))
        // ...while a swap that checks out is given back its unproven charge.
        val q = PassPlanner(maxPerHour = 2, maxUnproven = 1)
        q.started("a", t0); q.finished("a", t0 + 1, "ka")
        assertTrue(q.shouldConnect("b", low, high, t0 + 2))
        assertTrue(q.answering(t0 + 3)); q.answered(t0 + 4, "kb")
        assertTrue(q.answering(t0 + 5))
    }

    @Test fun aKeySwappedLatelyIsKnownUnderItsNextToken() {
        val p = PassPlanner()
        p.started("t1", t0); p.finished("t1", t0 + 1, "key")
        assertTrue(p.metLately("key", t0 + 60_000))
        assertFalse(p.metLately("other", t0 + 60_000))
        assertFalse(p.metLately("key", t0 + 2 + PassPlanner.TOKEN_MEMORY_MS))
        // A token finished without a card (blocked, or met lately) is done but charges no swap.
        p.started("t2", t0 + 10); p.finished("t2", t0 + 11)
        assertFalse(p.shouldConnect("t2", low, high, t0 + 12))
        assertEquals(1, p.recent(t0 + 12))
    }

    @Test fun madeUpTokensCantPushOutTokensMet() {
        val p = PassPlanner(maxPerHour = 100, maxUnproven = 100)
        p.started("met", t0); p.finished("met", t0, "k")
        // A flood of new tokens, far past what is kept: the token met is still remembered as done.
        for (i in 0 until PassPlanner.MAX_SEEN * 3) p.shouldConnect("junk$i", high, low, t0 + 1 + i)
        assertFalse(p.shouldConnect("met", low, high, t0 + 10_000))
    }

    @Test fun dutyCyclesAreLight() {
        for (d in PassPlanner.Duty.entries) assertTrue(d.onMs * 3 <= d.onMs + d.offMs)
        assertTrue(PassPlanner.Duty.Background.onMs.toDouble() / (PassPlanner.Duty.Background.onMs + PassPlanner.Duty.Background.offMs) < 0.1)
    }
}
