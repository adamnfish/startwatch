package io.github.adamnfish.startwatch.notifications

import android.app.Notification
import android.content.Context
import android.widget.RemoteViews
import io.github.adamnfish.startwatch.Moment
import io.github.adamnfish.startwatch.R
import io.github.adamnfish.startwatch.Stopwatch

/**
 * A single notification with a line for each stopwatch: one when collapsed, more when expanded.
 * Tapping a line's button pauses or resumes that stopwatch.
 */
object CombinedNotification : NotificationDesign {
    // The system limits the height of a notification, so only so many lines fit.
    private const val MAX_ROWS = 5

    override fun render(context: Context, stopwatches: List<Stopwatch>, now: Moment): Map<String, Notification> {
        // Running stopwatches first, as they are the ones to keep an eye on.
        val ordered = stopwatches.sortedByDescending { it.isRunning }
        val first = ordered.firstOrNull() ?: return emptyMap()
        val hidden = ordered.size - MAX_ROWS

        val collapsed = RemoteViews(context.packageName, R.layout.notification_list)
        collapsed.addView(R.id.rows, row(context, first, now))

        val expanded = RemoteViews(context.packageName, R.layout.notification_list)
        ordered.take(MAX_ROWS).forEach { expanded.addView(R.id.rows, row(context, it, now)) }

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stopwatch)
            .setCategory(Notification.CATEGORY_STOPWATCH)
            .setContentIntent(openAppIntent(context))
            .setOnlyAlertOnce(true)
            .setOngoing(first.isRunning)
            .setShowWhen(false)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
        when {
            hidden > 0 -> notification.setSubText("$hidden more in the app")
            ordered.size > 1 -> notification.setSubText("${ordered.size} stopwatches")
        }
        return mapOf("combined" to notification.build())
    }

    private fun row(context: Context, stopwatch: Stopwatch, now: Moment) =
        RemoteViews(context.packageName, R.layout.notification_row).apply {
            setTextViewText(R.id.name, stopwatch.name)
            setChronometer(R.id.time, now.monotonicMs - stopwatch.elapsedMs(now), null, stopwatch.isRunning)
            setImageViewResource(R.id.toggle, if (stopwatch.isRunning) R.drawable.ic_pause else R.drawable.ic_play)
            setContentDescription(R.id.toggle, "${if (stopwatch.isRunning) "Pause" else "Resume"} ${stopwatch.name}")
            setOnClickPendingIntent(R.id.toggle, actionIntent(context, StopwatchAction.TOGGLE, stopwatch.id))
        }
}
