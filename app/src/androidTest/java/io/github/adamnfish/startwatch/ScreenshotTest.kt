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
import org.junit.Assert.assertTrue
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
        resetDisplay()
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
        resetDisplay()
        show(AppState())
    }

    private fun resetDisplay() {
        device.executeShellCommand("cmd uimode night no")
        device.executeShellCommand("settings put system font_scale 1.0")
        device.setOrientationNatural()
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
    fun appEdgeCases() {
        show(crowded)
        openApp()
        screenshot("app-4-crowded")
        device.setOrientationLandscape()
        screenshot("app-5-landscape")
        device.setOrientationNatural()
        largeText()
        openApp()
        screenshot("app-6-large-text")
    }

    @Test
    fun startingBringsTheNewStopwatchIntoView() {
        show(crowded)
        openApp()
        repeat(3) { device.swipe(500, 1800, 500, 900, 20) }
        device.findObject(By.text("Start")).click()
        assertNotNull(device.wait(Until.findObject(By.text("Stopwatch 7")), TIMEOUT))
        screenshot("app-7-started-while-scrolled")
    }

    @Test
    fun notifications() {
        show(sample)
        screenshot("notifications-1-status-bar")
        openShade("Pause Tea")
        screenshot("notifications-2-shade")
        // Switching theme makes the system redraw the notification.
        device.executeShellCommand("cmd uimode night yes")
        screenshot("notifications-3-shade-dark")
        assertNotNull("The paused time should not move", device.findObject(By.text("08:20")))
        device.executeShellCommand("cmd uimode night no")
        Thread.sleep(SETTLE)
        device.findObject(By.desc("Collapse")).click()
        screenshot("notifications-4-shade-collapsed")
    }

    @Test
    fun notificationEdgeCases() {
        show(crowded)
        openShade("Pause Stopwatch 6")
        screenshot("notifications-5-crowded")
        device.executeShellCommand("cmd statusbar collapse")
        largeText()
        show(AppState())
        show(crowded)
        openShade("Pause Stopwatch 6")
        screenshot("notifications-6-large-text")
    }

    @Test
    fun pausesAndResumesFromTheNotification() {
        show(AppState().start("Tea", context.store.now()))
        openShade("Pause Tea")
        press("Pause Tea")
        assertFalse(context.store.state.value.stopwatches.single().isRunning)
        screenshot("notifications-7-paused")
        press("Resume Tea")
        assertTrue(context.store.state.value.stopwatches.single().isRunning)
    }

    /** Opens the notification shade, once the system has drawn the expected button in it. */
    private fun openShade(button: String) {
        device.openNotification()
        assertNotNull("No $button button", device.wait(Until.findObject(By.desc(button)), TIMEOUT))
    }

    private fun press(description: String) {
        Thread.sleep(SETTLE)
        val button = device.wait(Until.findObject(By.desc(description)), TIMEOUT)
        assertNotNull(button)
        button.click()
        Thread.sleep(SETTLE)
    }

    private fun largeText() {
        device.executeShellCommand("settings put system font_scale 2.0")
        Thread.sleep(SETTLE)
    }

    @Test
    fun lockScreen() {
        show(sample)
        device.sleep()
        Thread.sleep(SETTLE)
        device.wakeUp()
        screenshot("notifications-8-lock-screen")
    }

    private fun ago(seconds: Int) = context.store.now().let {
        it.copy(wallMs = it.wallMs - seconds * 1000L, monotonicMs = it.monotonicMs - seconds * 1000L)
    }

    /** Long names, long times, many laps and more stopwatches than fit in a notification. */
    private val crowded: AppState
        get() {
            val longName = "Bread, second loaf (the seeded one)"
            val state = (1..6).fold(AppState(savedNames = listOf("Tea", longName))) { s, i -> s.start("", ago(i * 500)) }
                .start("Reading", ago(400_000))
                .start(longName, ago(40_000))
            val bread = state.findByName(longName)!!.id
            return (1..12).fold(state) { s, i -> s.lap(bread, ago(40_000 - i * 3_100)) }
        }

    private val sample: AppState
        get() {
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
