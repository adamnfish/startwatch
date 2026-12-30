package io.github.adamnfish.startwatch.notifications

import android.app.Notification
import android.app.Notification.Metric
import android.app.Notification.Metric.TimeDifference
import android.app.Notification.Metric.TimeDifference.FORMAT_CHRONOMETER
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import io.github.adamnfish.startwatch.Moment
import io.github.adamnfish.startwatch.R
import io.github.adamnfish.startwatch.Stopwatch
import io.github.adamnfish.startwatch.formatElapsed
import java.time.Duration

/**
 * A single notification using the system's metric style, promoted to a Live Update so that the
 * first stopwatch also appears as a chip in the status bar.
 *
 * The style holds three metrics, and needs Android 17. Older versions show the first stopwatch.
 */
object MetricNotification : NotificationDesign {
    private const val MAX_METRICS = 3

    override fun render(context: Context, stopwatches: List<Stopwatch>, now: Moment): Map<String, Notification> {
        // Running stopwatches first, as they are the ones to keep an eye on.
        val ordered = stopwatches.sortedByDescending { it.isRunning }
        val first = ordered.firstOrNull() ?: return emptyMap()
        val toggle = Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.ic_stopwatch),
            "${if (first.isRunning) "Pause" else "Resume"} ${first.name}",
            actionIntent(context, StopwatchAction.TOGGLE, first.id),
        ).build()

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stopwatch)
            .setCategory(Notification.CATEGORY_STOPWATCH)
            .setContentTitle(title(ordered))
            .setContentIntent(openAppIntent(context))
            .setOnlyAlertOnce(true)
            .setOngoing(first.isRunning)
            .addAction(toggle)
        if (first.isRunning) {
            builder.addExtras(Bundle().apply { putBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, true) })
        }
        if (Build.VERSION.SDK_INT >= 37) {
            builder.setShowWhen(false).setStyle(metrics(ordered.take(MAX_METRICS), now))
        } else if (first.isRunning) {
            builder.setShowWhen(true).setUsesChronometer(true).setWhen(now.wallMs - first.elapsedMs(now))
        } else {
            builder.setShowWhen(false).setContentText("Paused at ${formatElapsed(first.elapsedMs(now))}")
        }
        return mapOf("metrics" to builder.build())
    }

    /** The metric style already labels each time with its name. */
    private fun title(stopwatches: List<Stopwatch>) = when {
        Build.VERSION.SDK_INT < 37 -> stopwatches.first().name
        stopwatches.size == 1 -> "Stopwatch"
        else -> "${stopwatches.size} stopwatches"
    }

    @RequiresApi(37)
    private fun metrics(stopwatches: List<Stopwatch>, now: Moment) = Notification.MetricStyle().apply {
        stopwatches.forEach {
            val elapsed = it.elapsedMs(now)
            val time = if (it.isRunning) {
                TimeDifference.forStopwatch(now.monotonicMs - elapsed, FORMAT_CHRONOMETER)
            } else {
                TimeDifference.forPausedStopwatch(Duration.ofMillis(elapsed), FORMAT_CHRONOMETER)
            }
            addMetric(Metric(time, it.name))
        }
        setCriticalMetric(0)
    }
}
