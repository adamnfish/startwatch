package io.github.adamnfish.startwatch

import org.junit.Assert.assertEquals
import org.junit.Test

class StopwatchTest {
    private val start = Moment(wallMs = 1_000_000, monotonicMs = 50_000, bootCount = 7)
    private val running = Stopwatch("id", "Tea", isLabelled = true, runningSince = start)

    private fun later(ms: Long) = start.copy(wallMs = start.wallMs + ms, monotonicMs = start.monotonicMs + ms)

    @Test
    fun `elapsed time is derived from the start`() = assertEquals(5_000, running.elapsedMs(later(5_000)))

    @Test
    fun `changing the wall clock does not affect a running stopwatch`() =
        assertEquals(5_000, running.elapsedMs(later(5_000).copy(wallMs = 0)))

    @Test
    fun `keeps time across a restart`() =
        assertEquals(60_000, running.elapsedMs(Moment(wallMs = 1_060_000, monotonicMs = 3_000, bootCount = 8)))

    @Test
    fun `is never negative if the clock went back during a restart`() =
        assertEquals(0, running.elapsedMs(Moment(wallMs = 0, monotonicMs = 3_000, bootCount = 8)))

    @Test
    fun `time stops while paused and continues on resume`() {
        val paused = running.pause(later(5_000))
        assertEquals(5_000, paused.elapsedMs(later(90_000)))
        assertEquals(6_000, paused.resume(later(90_000)).elapsedMs(later(91_000)))
    }

    @Test
    fun `laps record the elapsed time, only while running`() {
        val lapped = running.lap(later(2_000)).lap(later(5_000))
        assertEquals(listOf(2_000L, 5_000L), lapped.laps)
        assertEquals(lapped.laps, lapped.pause(later(6_000)).lap(later(7_000)).laps)
    }

    @Test
    fun `formats elapsed time`() {
        assertEquals("0:05", formatElapsed(5_999))
        assertEquals("2:12", formatElapsed(132_000))
        assertEquals("59:59", formatElapsed(3_599_999))
        assertEquals("1h 0m", formatElapsed(3_600_000))
        assertEquals("10h 2m", formatElapsed(36_179_000))
        assertEquals("1d 2h 1m", formatElapsed(93_661_000))
    }

    @Test
    fun `knows when the displayed time next changes`() {
        assertEquals(1, untilNextChange(3_599_999))
        assertEquals(1_000, untilNextChange(5_000))
        assertEquals(59_500, untilNextChange(3_600_500))
    }
}
