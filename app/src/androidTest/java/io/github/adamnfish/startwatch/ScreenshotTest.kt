package io.github.adamnfish.startwatch

import android.content.Intent
import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Drives the real app and system UI, saving a screenshot of each state for design review. */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val outputDir =
        File(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: context.filesDir.path)

    @Before
    fun setUp() {
        device.executeShellCommand("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS")
        device.executeShellCommand("cmd uimode night no")
        // Emulators have no lock screen by default.
        device.executeShellCommand("locksettings set-disabled false")
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        device.pressHome()
        show(AppState())
    }

    @After
    fun tearDown() {
        device.executeShellCommand("cmd statusbar collapse")
        device.executeShellCommand("cmd uimode night no")
        show(AppState())
    }

    @Test
    fun startsWithOneTap() {
        openApp()
        screenshot("app-1-empty")
        device.findObject(By.text("Start")).click()
        assertNotNull(device.wait(Until.findObject(By.text("Stopwatch 1")), TIMEOUT))
        assertEquals(1, context.store.state.value.stopwatches.size)
    }

    @Test
    fun appInUse() {
        show(sample)
        openApp()
        screenshot("app-2-in-use")
        device.executeShellCommand("cmd uimode night yes")
        Thread.sleep(SETTLE)
        screenshot("app-3-in-use-dark")
    }

    @Test
    fun notifications() {
        show(sample)
        screenshot("notifications-1-status-bar")
        device.openNotification()
        screenshot("notifications-2-shade")
        device.findObject(By.desc("Expand"))?.click()
        screenshot("notifications-3-shade-expanded")
    }

    @Test
    fun oneNotification() {
        show(sample.copy(stopwatches = sample.stopwatches.take(1)))
        screenshot("notifications-4-single-status-bar")
        device.openNotification()
        screenshot("notifications-5-single-shade")
    }

    @Test
    fun pausesFromTheNotification() {
        show(AppState().start("Tea", context.store.now()))
        device.openNotification()
        Thread.sleep(SETTLE)
        device.findObjects(By.desc("Expand")).reversed().forEach { it.click() }
        val pause = device.wait(Until.findObject(By.text("Pause")), TIMEOUT)
        assertNotNull(pause)
        pause.click()
        Thread.sleep(SETTLE)
        assertFalse(context.store.state.value.stopwatches.single().isRunning)
        screenshot("notifications-7-paused")
    }

    @Test
    fun lockScreen() {
        show(sample)
        device.sleep()
        Thread.sleep(SETTLE)
        device.wakeUp()
        screenshot("notifications-6-lock-screen")
    }

    private val sample: AppState
        get() {
            val now = context.store.now()
            fun ago(seconds: Int) =
                now.copy(wallMs = now.wallMs - seconds * 1000L, monotonicMs = now.monotonicMs - seconds * 1000L)
            val state = AppState(savedNames = listOf("Tea", "Laundry", "Reading"))
                .start("Bread", ago(19_000))
                .start("Laundry", ago(3_700))
                .start("", ago(600))
                .start("Tea", ago(125))
            val laundry = state.findByName("Laundry")!!.id
            val unlabelled = state.stopwatches.first { !it.isLabelled }.id
            return state.lap(laundry, ago(1_800)).lap(laundry, ago(200)).toggle(unlabelled, ago(100))
        }

    private fun show(state: AppState) = instrumentation.runOnMainSync { context.store.update { state } }

    private fun openApp() {
        context.startActivity(
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        assertNotNull(device.wait(Until.findObject(By.text("Start")), TIMEOUT))
    }

    private fun screenshot(name: String) {
        Thread.sleep(SETTLE)
        val file = File(outputDir.apply { mkdirs() }, "$name.png")
        file.outputStream().use {
            instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private companion object {
        const val TIMEOUT = 10_000L
        const val SETTLE = 2_500L
    }
}
