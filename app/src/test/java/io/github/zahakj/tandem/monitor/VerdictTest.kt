package io.github.zahakj.tandem.monitor

import org.junit.Assert.assertEquals
import org.junit.Test

class VerdictTest {
    private val refresh = 16.6667f

    /** 17 fps on a 20 fps cadence (behind), or steady 30 fps (on target). */
    private val behind = FrameMath.stats(FloatArray(100) { if (it % 3 == 0) 66.667f else 50f }, refresh)!!
    private val onTarget = FrameMath.stats(FloatArray(90) { 33.333f }, refresh)!!

    private fun cores(vararg loads: Float) = loads.mapIndexed { i, l -> CoreNow(i, l, 2_000_000, 3_000_000, 3_000_000) }

    private fun judge(v: VerdictIn) = Verdicts.judge(v).kind

    @Test fun nothingToJudge() {
        assertEquals(VerdictKind.NoAccess, judge(VerdictIn(access = false, stats = null)))
        assertEquals(VerdictKind.Waiting, judge(VerdictIn(access = true, stats = null)))
        assertEquals(VerdictKind.Paused, judge(VerdictIn(access = true, stats = null, stale = true)))
        assertEquals(VerdictKind.Paused, judge(VerdictIn(access = true, stats = onTarget, stale = true)))
    }

    @Test fun heatComesFirst() {
        assertEquals(VerdictKind.Thermal, judge(VerdictIn(true, onTarget, thermalStatus = 2, gpuBusy = 99)))
        assertEquals(VerdictKind.Thermal, judge(VerdictIn(true, behind, gpuBusy = 97, gpuThermalLevel = 2, gpuMhz = 492)))
        // A GPU capped for heat but not full is not what holds the game back.
        assertEquals(VerdictKind.Waits, judge(VerdictIn(true, behind, gpuBusy = 40, gpuThermalLevel = 2, cores = cores(0.3f, 0.3f))))
    }

    @Test fun gpuBound() {
        val v = Verdicts.judge(VerdictIn(true, behind, gpuBusy = 98, gpuMhz = 680, gpuMaxMhz = 719, cores = cores(0.95f, 0.2f)))
        assertEquals(VerdictKind.GpuBound, v.kind)
        assertEquals(680, v.mhz)
        // Full while held far below its top: a power mode or a cap.
        assertEquals(VerdictKind.GpuHeldLow, judge(VerdictIn(true, behind, gpuBusy = 98, gpuMhz = 350, gpuMaxMhz = 719)))
    }

    @Test fun cpuBound() {
        val v = Verdicts.judge(VerdictIn(true, behind, gpuBusy = 60, cores = cores(0.2f, 0.3f, 0.1f, 0.25f, 0.2f, 0.1f, 0.3f, 0.97f)))
        assertEquals(VerdictKind.CpuSingle, v.kind)
        assertEquals(7, v.core)
        assertEquals(2f, v.ghz!!, 0.001f)
        assertEquals(VerdictKind.CpuAll, judge(VerdictIn(true, behind, gpuBusy = 60, cores = cores(0.85f, 0.9f, 0.8f, 0.82f))))
    }

    @Test fun memoryBeforeTheChips() {
        assertEquals(VerdictKind.Memory, judge(VerdictIn(true, behind, gpuBusy = 99, pressure = Pressure(30f, 8f))))
        assertEquals(VerdictKind.Memory, judge(VerdictIn(true, behind, memAvailable = 0.04f)))
        // Memory pressure while on target isn't the verdict.
        assertEquals(VerdictKind.Smooth, judge(VerdictIn(true, onTarget, pressure = Pressure(30f, 8f))))
    }

    @Test fun waitsWhenNothingIsFull() {
        assertEquals(VerdictKind.Waits, judge(VerdictIn(true, behind, gpuBusy = 55, cores = cores(0.5f, 0.4f, 0.3f))))
    }

    @Test fun pacing() {
        val uneven = FrameMath.stats(FloatArray(100) { if (it % 5 == 0) 50f else 33.333f }, refresh)!!
        assertEquals(VerdictKind.Uneven, judge(VerdictIn(true, uneven.copy(fps = 30f))))
        assertEquals(VerdictKind.Smooth, judge(VerdictIn(true, onTarget, gpuBusy = 99)))
    }

    @Test fun theGamesOwnCountWins() {
        // The display shows a steady 30 (each frame twice), but the game makes 17 of the 30 it aims at, GPU full.
        assertEquals(VerdictKind.GpuBound, judge(VerdictIn(true, onTarget, gameFps = 17f, gameTarget = 30f, gpuBusy = 97)))
        assertEquals(VerdictKind.Compiling, judge(VerdictIn(true, onTarget, gameFps = 12f, gameTarget = 30f, peanutsBottleneck = "COMPILING")))
        assertEquals(VerdictKind.Thermal, judge(VerdictIn(true, onTarget, gameFps = 29f, gameTarget = 30f, peanutsBottleneck = "THROTTLING")))
        // Its numbers alone, with no frames timed yet.
        assertEquals(VerdictKind.Smooth, judge(VerdictIn(true, null, gameFps = 30f, gameTarget = 30f)))
    }

    @Test fun frameGenerationNeverMakesAGameLookOnPace() {
        // The display shows a steady 60, but 35 of them are made up: 25 real frames of the 30 they aim at (60 / 2).
        val shown60 = FrameMath.stats(FloatArray(120) { refresh }, refresh)!!
        val v = Verdicts.judge(VerdictIn(true, shown60, generatedFps = 35f, gpuBusy = 50, cores = cores(0.4f, 0.4f)))
        assertEquals(VerdictKind.Waits, v.kind)
        assertEquals(25f, v.fps!!, 0.01f)
        // Without frame generation the same 60 is smooth.
        assertEquals(VerdictKind.Smooth, judge(VerdictIn(true, shown60, gpuBusy = 50)))
        // The game's own (real) count and target: 20 of 30 with the GPU full is GPU-bound, whatever the 60 shown says.
        assertEquals(VerdictKind.GpuBound, judge(VerdictIn(true, shown60, gameFps = 20f, gameTarget = 30f, generatedFps = 40f, gpuBusy = 97)))
        // 30 real of 30 with 30 made up: on pace.
        assertEquals(VerdictKind.Smooth, judge(VerdictIn(true, shown60, gameFps = 30f, generatedFps = 30f)))
    }

    @Test fun frameGenerationJudgesTheRealRhythm() {
        // Made-up frames between real ones make the display's beat uneven: only Peanuts+' own rhythm counts then.
        val mixed = FrameMath.stats(FloatArray(120) { if (it % 3 == 0) 33.333f else refresh }, refresh)!!
        assertEquals(VerdictKind.Uneven, judge(VerdictIn(true, mixed, gameFps = 30f, gameTarget = 30f)))
        assertEquals(VerdictKind.Smooth, judge(VerdictIn(true, mixed, gameTarget = 30f, generatedFps = 15f, gameOffCadence = 0.02f)))
        assertEquals(VerdictKind.Uneven, judge(VerdictIn(true, mixed, gameTarget = 30f, generatedFps = 15f, gameOffCadence = 0.3f)))
    }

    @Test fun behindTheHeldTargetNotTheCadence() {
        // 25 fps on a 60 Hz panel: frames of two and three refreshes, so the cadence alone says "of 30" (and 25 is behind
        // that too, barely). Held at 60 (TargetTracker), it is well behind, and the GPU is why.
        val s = FrameMath.stats(FloatArray(100) { if (it % 2 == 0) 33.333f else 50f }, refresh)!!
        assertEquals(30f, s.target, 0.1f)
        val v = Verdicts.judge(VerdictIn(true, s, gameTarget = 60f, gpuBusy = 99, gpuMhz = 700, gpuMaxMhz = 719))
        assertEquals(VerdictKind.GpuBound, v.kind)
        // On pace at a real 30 fps cap: smooth.
        assertEquals(VerdictKind.Smooth, judge(VerdictIn(true, onTarget, gameTarget = 30f, gpuBusy = 99)))
    }

    @Test fun theShownVerdictHoldsUntilANewOneHasHeld() {
        val h = VerdictHold(holdMs = 2_500, settleMs = 4_000)
        val smooth = Verdict(VerdictKind.Smooth, fps = 60f)
        val gpu = Verdict(VerdictKind.GpuBound, fps = 50f)
        assertEquals(VerdictKind.Smooth, h.next(0, smooth, 60f).kind)
        // A second of GPU bound is a flap, not a verdict.
        assertEquals(VerdictKind.Smooth, h.next(1_000, gpu, 60f).kind)
        assertEquals(VerdictKind.Smooth, h.next(2_000, smooth, 60f).kind)
        // Held for the hold: it shows.
        assertEquals(VerdictKind.Smooth, h.next(3_000, gpu, 60f).kind)
        assertEquals(VerdictKind.GpuBound, h.next(5_500, gpu, 60f).kind)
        // The same kind updates its figures at once.
        assertEquals(45f, h.next(6_000, gpu.copy(fps = 45f), 60f).fps)
    }

    @Test fun aNewCapOfTheGamesSettlesBeforeAnyVerdict() {
        val h = VerdictHold(holdMs = 2_500, settleMs = 4_000)
        h.next(0, Verdict(VerdictKind.Smooth), 30f)
        // The cutscene ends: 60 again, the rate still climbing reads behind for a few seconds.
        val waits = Verdict(VerdictKind.Waits)
        for (t in 1_000L..4_500L step 500) assertEquals(VerdictKind.Smooth, h.next(t, waits, 60f).kind)
        // Still behind well after: then it is so.
        assertEquals(VerdictKind.Smooth, h.next(5_000, waits, 60f).kind)
        assertEquals(VerdictKind.Waits, h.next(7_600, waits, 60f).kind)
    }

    @Test fun theFirstVerdictShowsAtOnce() {
        val h = VerdictHold()
        assertEquals(VerdictKind.Waiting, h.next(0, Verdict(VerdictKind.Waiting), null).kind)
        assertEquals(VerdictKind.Uneven, h.next(500, Verdict(VerdictKind.Uneven), 60f).kind)
    }
}
