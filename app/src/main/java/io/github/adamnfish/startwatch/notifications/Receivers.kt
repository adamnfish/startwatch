package io.github.adamnfish.startwatch.notifications

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.adamnfish.startwatch.MainActivity
import io.github.adamnfish.startwatch.store

/** Handles the pause and resume buttons in the notification. */
class ToggleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.schemeSpecificPart ?: return
        context.store.update { now -> toggle(id, now) }
    }
}

/** Puts the notification back after a restart or update, and corrects it if the clock changes. */
class SystemEventReceiver : BroadcastReceiver() {
    // The receiver isn't exported and does the same for every event, so the action doesn't matter.
    @SuppressLint("UnsafeProtectedBroadcastReceiver")
    override fun onReceive(context: Context, intent: Intent) = context.store.refreshNotifications()
}

fun toggleIntent(context: Context, stopwatchId: String): PendingIntent =
    PendingIntent.getBroadcast(
        context,
        0,
        // The data URI makes each stopwatch's intent distinct.
        Intent(null, Uri.fromParts("stopwatch", stopwatchId, null), context, ToggleReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

fun openAppIntent(context: Context): PendingIntent =
    PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
