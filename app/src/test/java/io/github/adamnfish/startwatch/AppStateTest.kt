package io.github.adamnfish.startwatch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStateTest {
    private val now = Moment(1_000_000, 50_000, 7)

    private fun AppState.names() = stopwatches.map { it.name }

    @Test
    fun `unlabelled stopwatches run side by side and reuse free numbers`() {
        val two = AppState().start("", now).start("  ", now)
        assertEquals(listOf("Stopwatch 2", "Stopwatch 1"), two.names())
        val first = two.stopwatches.last().id
        assertEquals(listOf("Stopwatch 1", "Stopwatch 2"), two.toggle(first, now).clear(first).start("", now).names())
    }

    @Test
    fun `names are unique, ignoring case and space`() {
        val state = AppState().start("Tea", now)
        assertEquals(state, state.start(" tea ", now))
    }

    @Test
    fun `a label can look like a numbered stopwatch`() =
        assertEquals(2, AppState().start("", now).start("Stopwatch 1", now).stopwatches.size)

    @Test
    fun `only paused stopwatches can be cleared`() {
        val state = AppState().start("Tea", now)
        val id = state.stopwatches.single().id
        assertEquals(state, state.clear(id))
        assertTrue(state.toggle(id, now).clear(id).stopwatches.isEmpty())
    }

    @Test
    fun `saved names are independent of running stopwatches`() {
        val state = AppState().start("Tea", now).save("Tea").save("TEA").save(" ")
        assertEquals(listOf("Tea"), state.savedNames)
        val unsaved = state.unsave("tea")
        assertFalse(unsaved.isSaved("Tea"))
        assertEquals(1, unsaved.stopwatches.size)
    }

    @Test
    fun `survives being saved and loaded`() {
        val started = AppState().start("Tea", now).start("", now).save("Laundry")
        val tea = started.findByName("tea")!!.id
        val state = started.lap(tea, now).toggle(tea, now)
        assertEquals(state, appStateFromJson(state.toJson()))
    }

    @Test
    fun `a saved name keeps its spelling when typed differently`() =
        assertEquals(listOf("Tea"), AppState().save("Tea").start(" tea", now).names())

    @Test
    fun `names are kept short, on one line and without half an emoji`() {
        assertEquals("a b", limitName("a\nb"))
        assertEquals("a".repeat(40), limitName("a".repeat(100)))
        assertEquals("a".repeat(39), limitName("a".repeat(39) + "\uD83C\uDF75"))
    }
}
