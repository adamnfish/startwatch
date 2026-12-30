package io.github.adamnfish.startwatch

import android.app.Application
import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.edit
import io.github.adamnfish.startwatch.notifications.StopwatchNotifications
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class StartwatchApp : Application() {
    val store by lazy { Store(this) }
}

val Context.store get() = (applicationContext as StartwatchApp).store

/** The single source of truth. Every change is saved, then reflected in the notifications. */
class Store(private val context: Context) {
    private val prefs = context.getSharedPreferences("state", Context.MODE_PRIVATE)
    private val notifications = StopwatchNotifications(context)
    private val bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    private val mutableState = MutableStateFlow(
        prefs.getString("state", null)?.let(::appStateFromJson) ?: AppState(),
    )
    val state: StateFlow<AppState> = mutableState.asStateFlow()

    fun now() = Moment(System.currentTimeMillis(), SystemClock.elapsedRealtime(), bootCount)

    /** Called on the main thread, by the UI and by broadcast receivers. */
    fun update(change: AppState.(now: Moment) -> AppState) {
        val next = mutableState.value.change(now())
        if (next == mutableState.value) return
        mutableState.value = next
        // Commit synchronously: the process may be stopped as soon as a receiver returns.
        prefs.edit(commit = true) { putString("state", next.toJson()) }
        refreshNotifications()
    }

    fun refreshNotifications() = notifications.show(state.value.stopwatches, now())
}
