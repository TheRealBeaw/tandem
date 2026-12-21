package io.github.zahakj.tandem.pass

import java.io.ByteArrayOutputStream
import java.util.UUID

/**
 * The side that is found, for every handheld connected to it at once, as pure Kotlin (PassServerTest): what PassRadio's
 * GATT server answers to each read and write, which connections hold a slot, and when one has had its time. PassRadio
 * only turns Android's callbacks into these calls and the replies back into responses.
 *
 * Android's server callback hears about every Bluetooth LE link (a gamepad, earbuds, our own client's connection), so a
 * connection is nothing to us until it reads our [PassProtocol.NONCE]: that read is the admission. Then:
 *
 * - at most [MAX_PEERS] handhelds hold a slot at once, each for at most [DEADLINE_MS], after which [expired] hands it
 *   back to the radio to hang up (only ever a handheld that read our nonce);
 * - an address whose slot ended can't take one again for [COOLDOWN_MS], so two handhelds can't keep both slots by
 *   reconnecting;
 * - each nonce read that opens a session is charged to the planner's unproven budget, and the swap itself only once the
 *   hello's card checked out;
 * - writes go only to [PassProtocol.HELLO] and [PassProtocol.WAVE] of a session, prepared (long) writes are put together
 *   in order up to [PassProtocol.MAX_VALUE] bytes, and nothing is answered while [active] is false (private mode).
 */
class PassServer(
    private val planner: PassPlanner,
    private val nonce: () -> ByteArray,
    private val self: () -> ByteArray,
    private val cardFor: (theirNonce: ByteArray) -> ByteArray,
    private val waveFor: (key: String) -> Boolean,
    private val blocked: (key: String) -> Boolean,
    private val active: () -> Boolean,
    private val met: (PassCard) -> Unit,
    private val waves: (key: String, sentOurs: Boolean, theirWave: Boolean) -> Unit,
    private val note: (String) -> Unit = {},
) {
    companion object {
        const val MAX_PEERS = 2
        /** From the nonce read to hanging up: an exchange takes a second or two. */
        const val DEADLINE_MS = 10_000L
        const val COOLDOWN_MS = 60_000L
        /** Addresses kept cooling down at most (they rotate; the oldest go first). */
        const val MAX_COOLING = 64
    }

    enum class Status { Ok, Fail, BadOffset }

    class Reply(val status: Status, val value: ByteArray? = null)

    private class Peer(val session: ServerSession, val until: Long) {
        var ourWave = false
        /** Prepared writes being put together, by characteristic. */
        val writes = HashMap<UUID, ByteArrayOutputStream>()
    }

    private val peers = HashMap<String, Peer>()
    /** Address → until when it may not take a slot again. */
    private val cooling = LinkedHashMap<String, Long>()

    /** Addresses holding a slot now. */
    val holding: Set<String> get() = peers.keys

    /** When the next slot runs out, or null with none held. */
    fun nextDeadline(): Long? = peers.values.minOfOrNull { it.until }

    /** [address] connected: anything left from an earlier connection of the same address is dropped. Never a refusal. */
    fun connected(address: String, now: Long) { if (address in peers) end(address, now) }

    fun disconnected(address: String, now: Long) { if (address in peers) end(address, now) }

    /** Slots that ran out by [now]: dropped here, for the radio to hang up on. */
    fun expired(now: Long): List<String> {
        val late = peers.filterValues { now >= it.until }.keys.toList()
        for (a in late) { note("answer timed out"); end(a, now) }
        return late
    }

    /** Everything forgotten (passing stopped); the cooldowns stay. */
    fun clear() { peers.clear() }

    private fun end(address: String, now: Long) {
        peers.remove(address)
        cooling.remove(address)
        cooling[address] = now + COOLDOWN_MS
        while (cooling.size > MAX_COOLING) cooling.remove(cooling.keys.first())
    }

    private fun coolingDown(address: String, now: Long): Boolean {
        val until = cooling[address] ?: return false
        if (now < until) return true
        cooling.remove(address)
        return false
    }

    /** A read of [uuid] at [offset]. */
    fun read(address: String, uuid: UUID, offset: Int, now: Long): Reply {
        if (!active()) return Reply(Status.Fail)
        val value = when (uuid) {
            PassProtocol.NONCE -> (peers[address] ?: admit(address, offset, now))?.session?.nonceMessage
            PassProtocol.CARD -> peers[address]?.session?.cardMessage()
            else -> null
        } ?: return Reply(Status.Fail)
        if (offset < 0 || offset > value.size) return Reply(Status.BadOffset)
        return Reply(Status.Ok, value.copyOfRange(offset, value.size))
    }

    /** A nonce read from someone without a session: a slot and a session, or null when there is no room for them. */
    private fun admit(address: String, offset: Int, now: Long): Peer? {
        if (offset != 0 || peers.size >= MAX_PEERS || coolingDown(address, now) || !planner.answering(now)) return null
        lateinit var p: Peer
        val session = ServerSession(
            nonce(), self(), cardFor, { card -> waveFor(card.keyId).also { p.ourWave = it } }, blocked,
            mayAnswer = { planner.canAnswer(it) },
        )
        p = Peer(session, now + DEADLINE_MS)
        peers[address] = p
        return p
    }

    /** A write (or a part of a prepared one) to [uuid]. */
    fun write(address: String, uuid: UUID, prepared: Boolean, offset: Int, value: ByteArray, now: Long): Status {
        val p = peers[address]
        if (!active() || p == null || (uuid != PassProtocol.HELLO && uuid != PassProtocol.WAVE) || offset < 0 ||
            value.size > PassProtocol.MAX_VALUE
        ) return Status.Fail
        if (!prepared) return if (offset == 0 && handle(p, uuid, value, now)) Status.Ok else Status.Fail
        val buf = p.writes.getOrPut(uuid) { ByteArrayOutputStream() }
        if (offset != buf.size() || buf.size() + value.size > PassProtocol.MAX_VALUE) return Status.BadOffset
        buf.write(value)
        return Status.Ok
    }

    /** The prepared writes of [address] carried out ([execute]) or dropped. */
    fun execute(address: String, execute: Boolean, now: Long): Status {
        val p = peers[address] ?: return Status.Fail
        val pending = p.writes.toMap()
        p.writes.clear()
        if (!execute) return Status.Ok
        if (!active()) return Status.Fail
        var ok = true
        for ((uuid, buf) in pending) ok = handle(p, uuid, buf.toByteArray(), now) && ok
        return if (ok) Status.Ok else Status.Fail
    }

    private fun handle(p: Peer, uuid: UUID, value: ByteArray, now: Long): Boolean = when (uuid) {
        PassProtocol.HELLO -> when (val r = p.session.onHello(value, now)) {
            is PassResult.Refused -> { note("hello refused: ${r.problem}"); false }
            is PassResult.Met -> {
                planner.answered(now, r.card.keyId)
                met(r.card)
                true
            }
        }
        PassProtocol.WAVE -> {
            val ok = p.session.onWave(value)
            val peer = p.session.peer
            if (ok && peer != null) waves(peer.keyId, p.ourWave && p.session.cardMessage() != null, p.session.theirWave)
            ok
        }
        else -> false
    }
}
