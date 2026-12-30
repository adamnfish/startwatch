package io.github.adamnfish.startwatch.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import io.github.adamnfish.startwatch.Moment
import io.github.adamnfish.startwatch.Stopwatch

const val CHANNEL_ID = "stopwatches"

/** Keeps the notification shade in step with the stopwatches. */
class StopwatchNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Stopwatches", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
            },
        )
    }

    fun show(stopwatches: List<Stopwatch>, now: Moment) {
        val wanted = currentDesign.render(context, stopwatches, now)
        manager.activeNotifications
            .filter { it.id == NOTIFICATION_ID && it.tag !in wanted }
            .forEach { manager.cancel(it.tag, it.id) }
        wanted.forEach { (tag, notification) -> manager.notify(tag, NOTIFICATION_ID, notification) }
    }

    private companion object {
        const val NOTIFICATION_ID = 1
    }
}
