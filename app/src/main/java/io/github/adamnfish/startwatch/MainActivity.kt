package io.github.adamnfish.startwatch

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    private val requestNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { store.refreshNotifications() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val state by store.state.collectAsStateWithLifecycle()
            StartwatchTheme {
                MainScreen(state = state, now = store::now, update = ::update)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Brings back any notification that was swiped away.
        store.refreshNotifications()
    }

    private fun update(change: AppState.(Moment) -> AppState) {
        store.update(change)
        // Ask once there is a stopwatch to show, when the reason is clear.
        val granted = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted && store.state.value.stopwatches.any { it.isRunning }) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
