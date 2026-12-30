package io.github.adamnfish.startwatch.notifications

import android.app.Notification
import android.content.Context
import io.github.adamnfish.startwatch.Moment
import io.github.adamnfish.startwatch.Stopwatch

/**
 * Decides how stopwatches appear as notifications.
 *
 * Designs must let the system draw the moving time (for example with a chronometer), so that the
 * app does not need to be running.
 */
fun interface NotificationDesign {
    /** The notifications to show, keyed by a tag that is stable between updates. */
    fun render(context: Context, stopwatches: List<Stopwatch>, now: Moment): Map<String, Notification>
}

/** The design in use. */
val currentDesign = NotificationDesign { _, _, _ -> emptyMap() }
