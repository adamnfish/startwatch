package io.github.adamnfish.startwatch.notifications

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.adamnfish.startwatch.MainActivity
import io.github.adamnfish.startwatch.store

enum class StopwatchAction { TOGGLE, LAP, CLEAR }

/** Handles the buttons on a notification. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.schemeSpecificPart ?: return
        val action = StopwatchAction.entries.find { it.name == intent.action } ?: return
        context.store.update { now ->
            when (action) {
                StopwatchAction.TOGGLE -> toggle(id, now)
                StopwatchAction.LAP -> lap(id, now)
                StopwatchAction.CLEAR -> clear(id)
            }
        }
    }
}

/** Puts notifications back after a restart or update, and corrects them if the clock changes. */
class SystemEventReceiver : BroadcastReceiver() {
    // The receiver isn't exported and does the same for every event, so the action doesn't matter.
    @SuppressLint("UnsafeProtectedBroadcastReceiver")
    override fun onReceive(context: Context, intent: Intent) = context.store.refreshNotifications()
}

fun actionIntent(context: Context, action: StopwatchAction, stopwatchId: String): PendingIntent =
    PendingIntent.getBroadcast(
        context,
        0,
        // The data URI makes each stopwatch's intent distinct.
        Intent(action.name, Uri.fromParts("stopwatch", stopwatchId, null), context, ActionReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

fun openAppIntent(context: Context): PendingIntent =
    PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
