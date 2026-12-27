package com.hegocre.nextcloudpasswords

import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runners.MethodSorters
import java.io.File
import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** Needs the stand-in server and the form app in tools/e2e, see the README there. */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class EndToEndTest {
    /** "12345678901234567890" in Base32, like the server has it. */
    private val secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)
    /** Another build of the app can be tested as well, for example the signed release. */
    private val app = InstrumentationRegistry.getArguments().getString("app") ?: context.packageName

    @Before
    fun setUp() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("e2e") == "true")
        Configurator.getInstance().waitForIdleTimeout = 300
        device.executeShellCommand("settings put secure autofill_service $app/com.hegocre.nextcloudpasswords.services.autofill.NCPAutofillService")
    }

    private fun find(selector: BySelector, timeout: Long = 90_000): UiObject2 =
        device.wait(Until.findObject(selector), timeout) ?: run {
            shot("failure")
            // Also tells what was on the screen when pictures are blocked, as in the release
            device.dumpWindowHierarchy(File(context.getExternalFilesDir(null), "failure.xml"))
            throw AssertionError("Not shown: $selector")
        }
    private fun text(text: String) = find(By.text(text))
    private fun tap(selector: BySelector) {
        try {
            find(selector).click()
        } catch (_: StaleObjectException) {
            // The screen changed since it was found, for example at the end of a sync
            find(selector).click()
        }
    }
    private fun tapText(text: String) = tap(By.text(text))
    private fun tapDesc(desc: String) = tap(By.desc(desc))
    private fun gone(text: String) = assertTrue("Still shown: $text", device.wait(Until.gone(By.text(text)), 60_000))
    private fun shot(name: String) {
        Thread.sleep(700)
        device.takeScreenshot(File(context.getExternalFilesDir(null), "$name.png"))
    }
    private fun fields(count: Int): List<UiObject2> {
        val end = System.currentTimeMillis() + 90_000
        while (System.currentTimeMillis() < end) {
            val found = device.findObjects(By.clazz("android.widget.EditText"))
            if (found.size >= count) return found
            Thread.sleep(300)
        }
        shot("failure"); throw AssertionError("No $count fields")
    }

    /** In short pieces, because Android drops keys that a slow emulator gets to after 10 seconds. */
    private fun type(text: String) = text.chunked(4).forEach {
        device.executeShellCommand("input text ${it.replace(" ", "%s")}")
    }
    private val suggestion get() = find(By.text("Testbank - alice"))

    private fun openApp() {
        context.startActivity(context.packageManager.getLaunchIntentForPackage(app)!!
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    private fun openForm(kind: String) {
        context.startActivity(Intent().setClassName("test.form", "test.form.Form").putExtra("kind", kind)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK))
        text("Form $kind")
    }

    /** Calculated here on purpose, without the code of the app. */
    private fun codes(): List<String> {
        val now = System.currentTimeMillis() / 30_000
        return listOf(now - 1, now, now + 1).map { step ->
            val mac = Mac.getInstance("HmacSHA1").apply { init(SecretKeySpec("12345678901234567890".toByteArray(), "HmacSHA1")) }
            val hash = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array())
            val offset = hash.last().toInt() and 15
            val number = ByteBuffer.wrap(hash, offset, 4).int and Int.MAX_VALUE
            (number % 1_000_000).toString().padStart(6, '0')
        }
    }

    @Test
    fun t01_login() {
        openApp()
        fields(1)[0].text = "https://10.0.2.2:8443"
        tapText("Login")
        tapText("OK")
        val grant = By.textContains("Grant access")
        find(grant, 300_000).click()
        // A slow emulator can drop the tap while the page is still being drawn
        repeat(3) { if (!device.wait(Until.gone(grant), 20_000)) device.findObject(grant)?.click() }
        // Given when the server was started with --encrypted
        InstrumentationRegistry.getArguments().getString("master")?.let { masterPassword ->
            find(By.textStartsWith("Enter master password"), 300_000).click()
            type(masterPassword)
            tapText("Save password"); shot("01-master"); tapText("OK")
        }
        text("Testbank")
        shot("01-list")
        for (label in listOf("GitHub", "Nextcloud", "Office printer", "Old forum", "Router")) text(label)
        assertNull(device.findObject(By.text("Deleted entry")))
    }

    @Test
    fun t02_filterSortAndSearch() {
        openApp()
        text("Testbank")
        tapDesc("Filter and sort"); text("Favorites"); shot("02-filter")
        tapText("Favorites"); gone("Router"); text("Work"); text("Testbank"); shot("02-favorites")
        tapDesc("Filter and sort"); tapText("Folders"); text("Home"); text("Work"); shot("02-folders")
        tapText("Work"); text("Office printer"); shot("02-folder")
        tapDesc("Back"); text("Home")
        tapDesc("Filter and sort"); tapText("One-Time Password"); gone("Home"); find(By.textStartsWith("GitHub (")); shot("02-otp")
        tapDesc("Filter and sort"); tapText("All"); text("Router")
        tapDesc("Filter and sort"); tapText("Security"); Thread.sleep(1500); shot("02-security")
        val order = device.findObjects(By.text(java.util.regex.Pattern.compile("Old forum|Nextcloud|GitHub")))
            .sortedBy { it.visibleBounds.top }.map { it.text }
        assertEquals(listOf("Old forum", "Nextcloud", "GitHub"), order)
        tapDesc("Filter and sort"); tapText("Name"); Thread.sleep(500)
        find(By.textStartsWith("Search")).click()
        fields(1)[0].text = "git"; gone("Router"); text("GitHub"); shot("02-search")
    }

    @Test
    fun t03_details() {
        openApp()
        tapText("Testbank")
        text("https://testbank.example"); text("alice")
        assertNull(device.findObject(By.text("s3cret-Bank!")))
        val shown = find(By.text(java.util.regex.Pattern.compile("\\d{3} \\d{3}"))).text.replace(" ", "")
        assertTrue("$shown not in ${codes()}", shown in codes())
        shot("03-details")
        tapDesc("Show value"); text("s3cret-Bank!")
        text("Important")
        device.swipe(360, 1200, 360, 300, 20)
        if (!device.hasObject(By.text("Encryption"))) tapText("Metadata")
        text("Encryption"); device.swipe(360, 1200, 360, 300, 20)
        text("Root Folder"); text("Hash"); shot("03-details-end")
        tapText("Metadata"); gone("Encryption")
        tapDesc("Back"); text("Router")
        tapText("Old Android code"); find(By.text(java.util.regex.Pattern.compile("\\d{3} \\d{3}")))
        text("Add Tags"); shot("03-untagged"); tapDesc("Back"); text("Router")
    }

    @Test
    fun t04_create() {
        openApp()
        text("Testbank")
        tapDesc("Create"); tapText("Password")
        text("Service"); shot("04-new")
        val (label, url, username, password) = fields(4)
        label.text = "Webshop"; url.text = "shop.example"; username.text = "carol"; password.text = "pw-1"
        tapDesc("Generate password"); shot("04-generate")
        tapText("OK"); gone("Include numbers")
        Thread.sleep(3000)
        tapText("Add One-Time Password"); text("Detect QR Code In Picture"); shot("04-code-menu")
        tapText("Add Manually"); tapText("Secret"); type(secret)
        tapDesc(context.getString(R.string.text_input_show_secret_toggle)); text(secret); shot("04-code")
        tapText("OK"); text("Configured"); shot("04-filled")
        device.swipe(360, 1200, 360, 500, 40); tapText("Add Custom Field"); shot("04-custom-field")
        device.findObjects(By.text("Name")).maxBy { it.visibleBounds.top }.click(); type("PIN")
        repeat(3) { device.swipe(360, 700, 360, 300, 20) }
        tapText("Add Tags"); tapText("Create Tag"); type("Shopping"); tapDesc("Create Tag")
        find(By.checked(true).hasDescendant(By.text("Shopping"))); tapText("Family"); shot("04-tags")
        tapText("OK"); gone("Edit Tags"); text("Shopping"); shot("04-filled-end")
        tapDesc("Save"); gone("Root Folder")
        tapText("Webshop"); text("Shopping"); text("Family"); text("PIN")
        val shown = find(By.text(java.util.regex.Pattern.compile("\\d{3} \\d{3}"))).text.replace(" ", "")
        assertTrue("$shown not in ${codes()}", shown in codes())
        shot("04-saved")
    }

    @Test
    fun t05_holdMenuFavoriteEditDelete() {
        openApp()
        text("Webshop").longClick(); text("Copy password"); shot("05-menu")
        tapText("Favorite"); find(By.desc("Favorite").hasParent(By.hasDescendant(By.text("Webshop"))))
        text("Webshop").longClick(); tapText("Edit"); text("Service"); shot("05-edit")
        fields(4)[0].text = "Webshop 2"; tapDesc("Save"); text("Webshop 2")
        text("Webshop 2").longClick(); tapText("Delete"); shot("05-delete")
        find(By.textStartsWith("This element will be deleted"))
        // The title of the dialog has the same text as its button
        device.findObjects(By.text("Delete")).maxBy { it.visibleBounds.top }.click()
        gone("Webshop 2")
    }

    @Test
    fun t06_autofillLogin() {
        openForm("login")
        fields(2)[0].click(); suggestion.also { shot("06-suggestion") }; tapText("Testbank - alice")
        val end = System.currentTimeMillis() + 90_000
        while (System.currentTimeMillis() < end && fields(2)[0].text != "alice") Thread.sleep(500)
        shot("06-filled")
        assertEquals(listOf("alice", "s3cret-Bank!"), fields(2).map { it.text })
    }

    private fun fillOtp(kind: String, count: Int): String {
        openForm(kind)
        fields(count)[0].click(); suggestion.also { shot("07-$kind-suggestion") }; tapText("Testbank - alice")
        val end = System.currentTimeMillis() + 90_000
        var code = ""
        while (System.currentTimeMillis() < end) {
            try {
                code = fields(count).joinToString("") { it.text?.filter(Char::isDigit) ?: "" }
                if (fields(count).none { it.text.orEmpty().any(Char::isLetter) } && code.length == 6) break
            } catch (_: StaleObjectException) {
                // Being filled right now, so look again
            }
            Thread.sleep(500)
        }
        shot("07-$kind-filled")
        return code
    }

    @Test
    fun t07_autofillOneTimeCode() = fillOtp("otp", 1).let { assertTrue("$it not in ${codes()}", it in codes()) }

    @Test
    fun t08_autofillOneTimeCodeInSixBoxes() = fillOtp("otp6", 6).let { assertTrue("$it not in ${codes()}", it in codes()) }

    @Test
    fun t09_otherFieldsGetNoSuggestion() {
        openForm("other")
        fields(1)[0].click()
        val isOffered = device.wait(Until.hasObject(By.textStartsWith("Testbank")), 30_000)
        shot("09-other")
        assertNotEquals(true, isOffered)
    }

    @Test
    fun t10_otherAppsCannotAskForALogin() {
        fun attack(target: String) = context.startActivity(Intent().setClassName("test.form", "test.form.Attack")
            .putExtra("target", target).putExtra("app", app).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK))
        attack("AutofillActivity"); text("refused AutofillActivity")
        attack("MainActivity"); text("Testbank")
    }

    @Test
    fun t11_settings() {
        openApp()
        text("Testbank"); tapDesc("Settings"); shot("11-menu")
        tapText("Settings"); text("General"); shot("11-settings")
        repeat(3) { device.swipe(360, 1300, 360, 300, 20) }
        text("Check for updates"); text("Not set up in this build"); shot("11-settings-end")
    }
}
