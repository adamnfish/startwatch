package io.github.adamnfish.startwatch.notifications

import android.app.Notification
import android.content.Context
import android.graphics.drawable.Icon
import io.github.adamnfish.startwatch.Moment
import io.github.adamnfish.startwatch.R
import io.github.adamnfish.startwatch.Stopwatch
import io.github.adamnfish.startwatch.formatElapsed

/** One notification per stopwatch, each with its own controls, collected into a group. */
object SeparateNotifications : NotificationDesign {
    private const val GROUP = "stopwatches"

    override fun render(context: Context, stopwatches: List<Stopwatch>, now: Moment): Map<String, Notification> {
        val each = stopwatches.associate { it.id to notification(context, it, now) }
        return if (each.size > 1) each + (GROUP to summary(context, stopwatches)) else each
    }

    private fun notification(context: Context, stopwatch: Stopwatch, now: Moment): Notification {
        val elapsed = stopwatch.elapsedMs(now)
        fun action(title: String, action: StopwatchAction) = Notification.Action.Builder(
            Icon.createWithResource(context, R.drawable.ic_stopwatch),
            title,
            actionIntent(context, action, stopwatch.id),
        ).build()

        val builder = base(context).setContentTitle(stopwatch.name)
        if (stopwatch.isRunning) {
            builder
                .setOngoing(true)
                // Without this, a grouped notification shows its age as well as the chronometer.
                .setShowWhen(false)
                .setUsesChronometer(true)
                .setWhen(now.wallMs - elapsed)
                .addAction(action("Pause", StopwatchAction.TOGGLE))
                .addAction(action("Lap", StopwatchAction.LAP))
            stopwatch.laps.lastOrNull()?.let {
                builder.setContentText("Lap ${stopwatch.laps.size}: ${formatElapsed(it)}")
            }
        } else {
            builder
                .setShowWhen(false)
                .setContentText("Paused at ${formatElapsed(elapsed)}")
                .addAction(action("Resume", StopwatchAction.TOGGLE))
                .addAction(action("Clear", StopwatchAction.CLEAR))
        }
        return builder.build()
    }

    private fun summary(context: Context, stopwatches: List<Stopwatch>) = base(context)
        .setGroupSummary(true)
        .setOngoing(stopwatches.any { it.isRunning })
        .setShowWhen(false)
        .setContentTitle("${stopwatches.size} stopwatches")
        .build()

    private fun base(context: Context) = Notification.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stopwatch)
        .setCategory(Notification.CATEGORY_STOPWATCH)
        .setContentIntent(openAppIntent(context))
        .setOnlyAlertOnce(true)
        .setGroup(GROUP)
}
