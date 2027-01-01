package io.github.adamnfish.startwatch.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.widget.RemoteViews
import io.github.adamnfish.startwatch.Moment
import io.github.adamnfish.startwatch.R
import io.github.adamnfish.startwatch.Stopwatch
import io.github.adamnfish.startwatch.formatElapsed

/**
 * Keeps one notification in step with the stopwatches. It has a line for each: one when collapsed,
 * more when expanded. The system draws the moving times, so the app doesn't need to be running.
 */
class StopwatchNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        manager.createNotificationChannel(
            // Low importance would be silent too, but can be left out of the lock screen and status bar.
            NotificationChannel(CHANNEL_ID, "Stopwatches", NotificationManager.IMPORTANCE_DEFAULT).apply {
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            },
        )
    }

    fun show(stopwatches: List<Stopwatch>, now: Moment) {
        if (stopwatches.isEmpty()) {
            manager.cancel(NOTIFICATION_ID)
        } else {
            manager.notify(NOTIFICATION_ID, render(stopwatches, now))
        }
    }

    private fun render(stopwatches: List<Stopwatch>, now: Moment): Notification {
        // Running stopwatches first, as they are the ones to keep an eye on.
        val ordered = stopwatches.sortedByDescending { it.isRunning }
        val lines = maxLines()
        val hidden = ordered.size - lines
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stopwatch)
            .setCategory(Notification.CATEGORY_STOPWATCH)
            .setContentIntent(openAppIntent(context))
            .setOnlyAlertOnce(true)
            .setOngoing(ordered.first().isRunning)
            .setShowWhen(false)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(list(ordered.take(1), now, others = ordered.size - 1))
            .setCustomBigContentView(list(ordered.take(lines), now))
        when {
            hidden > 0 -> notification.setSubText("$hidden more in the app")
            ordered.size > 1 -> notification.setSubText("${ordered.size} stopwatches")
        }
        return notification.build()
    }

    /** The system limits the height of a notification, so fewer lines fit when text is large. */
    private fun maxLines(): Int {
        val metrics = context.resources.displayMetrics
        val textHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TEXT_SP * LINE_SPACING, metrics)
        val lineHeight = maxOf(context.resources.getDimension(R.dimen.notification_line), textHeight)
        return (MAX_HEIGHT_DP * metrics.density / lineHeight).toInt()
    }

    /** The header is hidden when collapsed, so that line says how many [others] there are. */
    private fun list(stopwatches: List<Stopwatch>, now: Moment, others: Int = 0) =
        RemoteViews(context.packageName, R.layout.notification_list).apply {
            stopwatches.forEach { addView(R.id.rows, row(it, now, others)) }
        }

    private fun row(stopwatch: Stopwatch, now: Moment, others: Int) =
        RemoteViews(context.packageName, R.layout.notification_row).apply {
            val elapsed = stopwatch.elapsedMs(now)
            setTextViewText(R.id.name, if (others > 0) "${stopwatch.name} (+$others more)" else stopwatch.name)
            if (stopwatch.isRunning) {
                // Shows "2m 12s", "12m" or "1h 2m", rather than "02:12". The setting has no public method,
                // but the system applies it for us. Earlier versions of Android would reject it.
                if (Build.VERSION.SDK_INT >= 37) setBoolean(R.id.time, "setUseAdaptiveFormat", true)
                setChronometer(R.id.time, now.monotonicMs - elapsed, null, true)
            } else {
                // A stopped chronometer would show a later time whenever the system redraws it.
                setTextViewText(R.id.time, formatElapsed(elapsed))
                setColor(R.id.name, "setTextColor", R.color.notification_text_paused)
                setColor(R.id.time, "setTextColor", R.color.notification_text_paused)
            }
            setImageViewResource(R.id.toggle, if (stopwatch.isRunning) R.drawable.ic_pause else R.drawable.ic_play)
            setContentDescription(R.id.toggle, "${if (stopwatch.isRunning) "Pause" else "Resume"} ${stopwatch.name}")
            setOnClickPendingIntent(R.id.toggle, toggleIntent(context, stopwatch.id))
        }

    private companion object {
        const val CHANNEL_ID = "stopwatches"
        const val NOTIFICATION_ID = 1

        /** What the system leaves for our lines, below its own header. */
        const val MAX_HEIGHT_DP = 250
        const val TEXT_SP = 16f
        const val LINE_SPACING = 1.35f
    }
}
