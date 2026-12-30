package com.hegocre.nextcloudpasswords

import android.content.Intent
import android.graphics.Rect
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assume.assumeTrue
import org.junit.Before
import java.io.File

/**
 * Uses the app like a person would, with taps on the screen. Skipped unless [argument] is passed as
 * true, because these tests change what is in the app.
 */
abstract class WholeAppTest(private val argument: String) {
    protected val instrumentation = InstrumentationRegistry.getInstrumentation()
    protected val context = instrumentation.targetContext
    protected val device = UiDevice.getInstance(instrumentation)
    /** Another build of the app can be tested as well, for example the signed release. */
    protected val app = InstrumentationRegistry.getArguments().getString("app") ?: context.packageName

    @Before
    fun setUp() {
        assumeTrue(InstrumentationRegistry.getArguments().getString(argument) == "true")
        Configurator.getInstance().waitForIdleTimeout = 300
        device.executeShellCommand("settings put secure autofill_service $app/com.hegocre.nextcloudpasswords.services.autofill.NCPAutofillService")
    }

    protected fun find(selector: BySelector, timeout: Long = 90_000): UiObject2 {
        val end = System.currentTimeMillis() + timeout
        do {
            device.wait(Until.findObject(selector), minOf(timeout, 10_000))?.let { return it }
            forgetOldScreens()
        } while (System.currentTimeMillis() < end)
        shot("failure")
        // Also tells what was on the screen when pictures are blocked, as in the release
        device.dumpWindowHierarchy(File(context.getExternalFilesDir(null), "failure.xml"))
        throw AssertionError("Not shown: $selector")
    }
    protected fun text(text: String) = find(By.text(text))
    protected fun tap(selector: BySelector) {
        try {
            find(selector).click()
        } catch (_: StaleObjectException) {
            // The screen changed since it was found, for example at the end of a sync
            find(selector).click()
        }
    }
    protected fun tapText(text: String) = tap(By.text(text))
    protected fun tapDesc(desc: String) = tap(By.desc(desc))

    /** A tap while a page is still scrolling only stops it, and one beside a dialog that moves closes it. */
    private fun awaitStandingStill(text: String) {
        var last: Rect? = null
        var timesSeen = 0
        repeat(60) {
            val bounds = try { text(text).visibleBounds } catch (_: StaleObjectException) { null }
            timesSeen = if (bounds != null && bounds == last) timesSeen + 1 else 0
            if (timesSeen == 3) return
            last = bounds
            Thread.sleep(400)
        }
        throw AssertionError("Still moving: $text")
    }
    protected fun tapTextWhenStill(text: String) {
        awaitStandingStill(text)
        tapText(text)
    }
    protected fun hold(text: String) {
        awaitStandingStill(text)
        try {
            text(text).longClick()
        } catch (_: StaleObjectException) {
            text(text).longClick()
        }
    }

    /** Android can keep an outdated copy of the screen for the tests. Setting this empties its memory. */
    private fun forgetOldScreens() = instrumentation.uiAutomation.run { serviceInfo = serviceInfo }

    /** For a text that is shown more than once, like the title of a dialog and its button. */
    protected fun tapLowestText(text: String) {
        fun tap() = device.findObjects(By.text(text)).maxBy { it.visibleBounds.top }.click()
        text(text)
        try {
            tap()
        } catch (_: StaleObjectException) {
            forgetOldScreens()
            tap()
        }
    }
    protected fun gone(text: String) {
        repeat(6) {
            if (device.wait(Until.gone(By.text(text)), 10_000)) return
            forgetOldScreens()
        }
        throw AssertionError("Still shown: $text")
    }
    protected fun shot(name: String) {
        Thread.sleep(700)
        device.takeScreenshot(File(context.getExternalFilesDir(null), "$name.png"))
    }
    protected fun fields(count: Int): List<UiObject2> {
        val end = System.currentTimeMillis() + 90_000
        while (System.currentTimeMillis() < end) {
            val found = device.findObjects(By.clazz("android.widget.EditText"))
            if (found.size >= count) return found
            Thread.sleep(300)
        }
        shot("failure"); throw AssertionError("No $count fields")
    }

    /** Fills the first fields. Each is looked up again, because the page can change after every one. */
    protected fun fill(vararg values: String) = values.forEachIndexed { index, value ->
        try {
            fields(values.size)[index].text = value
        } catch (_: StaleObjectException) {
            fields(values.size)[index].text = value
        }
    }

    /** In short pieces, because Android drops keys that a slow emulator gets to after 10 seconds. */
    protected fun type(text: String) = text.chunked(4).forEach {
        device.executeShellCommand("input text ${it.replace(" ", "%s")}")
    }

    protected fun openApp() {
        context.startActivity(context.packageManager.getLaunchIntentForPackage(app)!!
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    protected fun openForm(kind: String) {
        context.startActivity(Intent().setClassName("test.form", "test.form.Form").putExtra("kind", kind)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK))
        text("Form $kind")
    }
}
