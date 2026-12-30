package io.github.adamnfish.startwatch

private const val MAX_NAME_LENGTH = 40

/** Keeps a name short, and on one line, as it is typed or pasted. */
fun limitName(text: String): String =
    text.replace('\n', ' ').take(MAX_NAME_LENGTH).run { if (lastOrNull()?.isHighSurrogate() == true) dropLast(1) else this }

/** Everything the app remembers. Names are unique, ignoring case and surrounding space. */
data class AppState(
    val stopwatches: List<Stopwatch> = emptyList(),
    val savedNames: List<String> = emptyList(),
) {
    fun find(id: String) = stopwatches.find { it.id == id }

    fun findByName(name: String) = find(labelledId(name))

    fun isSaved(name: String) = savedNames.any { sameName(it, name) }

    /**
     * Starts a new stopwatch at the top of the list. A blank label gives a numbered one, and a
     * label that is already in use changes nothing. A saved name keeps its saved spelling.
     */
    fun start(label: String, now: Moment): AppState {
        val name = savedNames.find { sameName(it, label) } ?: label.trim()
        val new = when {
            name.isEmpty() -> {
                val n = generateSequence(1) { it + 1 }.first { find(unlabelledId(it)) == null }
                Stopwatch(unlabelledId(n), "Stopwatch $n", isLabelled = false, runningSince = now)
            }
            findByName(name) != null -> return this
            else -> Stopwatch(labelledId(name), name, isLabelled = true, runningSince = now)
        }
        return copy(stopwatches = listOf(new) + stopwatches)
    }

    fun toggle(id: String, now: Moment) = edit(id) { if (it.isRunning) it.pause(now) else it.resume(now) }

    fun lap(id: String, now: Moment) = edit(id) { it.lap(now) }

    /** Only a paused stopwatch can be cleared, so a stray tap can't lose a running one. */
    fun clear(id: String) = copy(stopwatches = stopwatches.filterNot { it.id == id && !it.isRunning })

    fun save(name: String) =
        if (name.isBlank() || isSaved(name)) this else copy(savedNames = savedNames + name.trim())

    fun unsave(name: String) = copy(savedNames = savedNames.filterNot { sameName(it, name) })

    private fun edit(id: String, f: (Stopwatch) -> Stopwatch) =
        copy(stopwatches = stopwatches.map { if (it.id == id) f(it) else it })

    companion object {
        // Prefixes keep a label such as "Stopwatch 1" distinct from a numbered stopwatch.
        private fun labelledId(name: String) = "label:${name.trim().lowercase()}"
        private fun unlabelledId(n: Int) = "unlabelled:$n"
        private fun sameName(a: String, b: String) = labelledId(a) == labelledId(b)
    }
}
