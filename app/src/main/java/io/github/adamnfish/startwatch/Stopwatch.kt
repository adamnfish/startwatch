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

/** From here on, seconds are more detail than anyone needs. */
private const val HIDE_SECONDS_FROM = 3_600_000L

/** Formats as `2:12`, then `1h 2m` from an hour and `4d 15h 6m` from a day. */
fun formatElapsed(ms: Long): String {
    val seconds = ms / 1000
    val minutes = seconds / 60
    if (ms < HIDE_SECONDS_FROM) return "$minutes:${(seconds % 60).toString().padStart(2, '0')}"
    val days = minutes / 1440
    val time = "${minutes / 60 % 24}h ${minutes % 60}m"
    return if (days > 0) "${days}d $time" else time
}

/** How long until [formatElapsed] gives something different. */
fun untilNextChange(ms: Long): Long = (if (ms < HIDE_SECONDS_FROM) 1_000L else 60_000L).let { it - ms % it }
