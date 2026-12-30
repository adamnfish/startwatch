package io.github.adamnfish.startwatch

/**
 * One moment, read from both of the device's clocks.
 *
 * The monotonic clock is exact, but restarts from zero with the device. The wall clock survives a
 * restart, but can be changed. [bootCount] tells us which one can be trusted.
 */
data class Moment(val wallMs: Long, val monotonicMs: Long, val bootCount: Int)

/**
 * A stopwatch is only the facts needed to work out its time. Nothing ticks in the background:
 * [elapsedMs] is derived whenever something wants to show it.
 */
data class Stopwatch(
    val id: String,
    val name: String,
    val isLabelled: Boolean,
    val accumulatedMs: Long = 0,
    val runningSince: Moment? = null,
    /** Elapsed time at each lap, oldest first. */
    val laps: List<Long> = emptyList(),
) {
    val isRunning get() = runningSince != null

    fun elapsedMs(now: Moment): Long = accumulatedMs + when {
        runningSince == null -> 0
        runningSince.bootCount == now.bootCount -> now.monotonicMs - runningSince.monotonicMs
        else -> (now.wallMs - runningSince.wallMs).coerceAtLeast(0)
    }

    fun resume(now: Moment) = if (isRunning) this else copy(runningSince = now)

    fun pause(now: Moment) = copy(accumulatedMs = elapsedMs(now), runningSince = null)

    fun lap(now: Moment) = if (isRunning) copy(laps = laps + elapsedMs(now)) else this
}

/** Formats as `MM:SS`, or `H:MM:SS` from an hour, matching the system's own chronometer. */
fun formatElapsed(ms: Long): String {
    val seconds = ms / 1000
    val (h, m, s) = Triple(seconds / 3600, seconds / 60 % 60, seconds % 60)
    fun Long.padded() = toString().padStart(2, '0')
    return if (h > 0) "$h:${m.padded()}:${s.padded()}" else "${m.padded()}:${s.padded()}"
}
