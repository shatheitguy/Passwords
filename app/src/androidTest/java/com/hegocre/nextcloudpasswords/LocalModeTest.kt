package com.hegocre.nextcloudpasswords

import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.hegocre.nextcloudpasswords.data.local.VaultBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runners.MethodSorters
import java.util.regex.Pattern

/** What both tests of the app without any server need. */
abstract class LocalAppTest : WholeAppTest("local") {
    protected val passcode = "2580"
    protected val backupPassword = "correct-horse-battery"
    /** Android shows the folder that was used last, which is the one for automatic backups. */
    protected val backupFile = By.text(Pattern.compile("passwords-auto-.*\\.pwbackup"))

    protected fun enterPasscode(title: String, passcode: String) {
        text(title)
        fields(1)[0].text = passcode
        tapTextWhenStill("OK")
    }

    protected fun unlock() {
        text("Input passcode")
        passcode.forEach { tapText(it.toString()) }
        gone("Input passcode")
    }

    protected fun openUnlocked() {
        openApp()
        if (device.wait(Until.hasObject(By.text("Input passcode")), 5_000) == true) unlock()
    }

    protected fun automaticBackups(): List<String> =
        device.executeShellCommand("ls /sdcard/Documents").lines().filter { it.startsWith("passwords-auto-") }

    protected fun openSettings() {
        find(By.desc("Create"))
        tapDesc("Settings")
        tapText("Settings")
        text("Save a backup")
    }
}

/**
 * The app without any server, from the first page until everything is deleted. Needs an app that was
 * not set up yet, and the form app for [t04_autofill], see tools/e2e.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class LocalModeTest : LocalAppTest() {
    @Test
    fun t01_setUp() {
        device.executeShellCommand("sh -c rm\${IFS}-f\${IFS}/sdcard/Download/password-backup-*")
        device.executeShellCommand("sh -c rm\${IFS}-f\${IFS}/sdcard/Documents/passwords-auto-*")
        openApp()
        text("Welcome to Passwords"); shot("local-01-start")
        tapText("On my server"); text("Connect to your server"); shot("local-02-server")
        tapText("Continue"); text("URL cannot be empty"); shot("local-02-server-error")
        tapText("No server? Use this phone"); text("Not sent to any server"); shot("local-03-phone")

        tapText("Create a passcode")
        enterPasscode("Create a passcode", passcode)
        enterPasscode("Confirm passcode", "1111")
        // They don't match, so it starts again
        enterPasscode("Create a passcode", passcode)
        enterPasscode("Confirm passcode", passcode)
        find(By.desc("Create")); shot("local-04-empty")
        assertNull(device.findObject(By.textContains("connect to server")))
    }

    @Test
    fun t02_createPasswords() {
        openUnlocked()
        tapDesc("Create"); tapText("Create Password"); text("Service")
        fill("Testbank", "https://testbank.example", "alice", "s3cret-Bank!")
        tapDesc("Save"); text("Testbank")

        tapDesc("Create"); tapText("Create Password"); text("Service")
        fill("Webshop", "", "carol", "")
        tapDesc("Generate password"); text("Include numbers"); shot("local-05-generate")
        tapText("OK"); gone("Include numbers")
        fun password(): UiObject2 = fields(4)[3]
        val end = System.currentTimeMillis() + 20_000
        while (password().text.orEmpty().length < 12 && System.currentTimeMillis() < end) Thread.sleep(300)
        assertTrue("Nothing generated: ${password().text}", password().text.length >= 12)
        tapDesc("Save"); text("Webshop"); shot("local-06-list")

        tapText("Testbank"); text("alice"); tapDesc("Show value"); text("s3cret-Bank!"); shot("local-07-details")
    }

    @Test
    fun t03_asksForThePasscodeAfterClosing() {
        device.pressHome(); device.sleep(); Thread.sleep(1500); device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        openApp()
        text("Input passcode"); shot("local-08-locked")
        assertNull(device.findObject(By.text("Testbank")))
        unlock()
        text("Testbank"); text("Webshop")
    }

    @Test
    fun t04_autofill() {
        openUnlocked(); text("Testbank")
        openForm("login")
        fields(2)[0].click(); tapText("Testbank - alice")
        if (device.wait(Until.hasObject(By.text("Input passcode")), 5_000) == true) unlock()
        val end = System.currentTimeMillis() + 60_000
        while (System.currentTimeMillis() < end && fields(2)[0].text != "alice") Thread.sleep(500)
        shot("local-09-autofill")
        assertEquals(listOf("alice", "s3cret-Bank!"), fields(2).map { it.text })
    }

    @Test
    fun t05_saveBackup() {
        openUnlocked(); openSettings(); shot("local-10-settings")
        assertNull(device.findObject(By.text("Show icons")))
        tapText("Save a backup"); text("Choose a backup password")
        fill("short", "short")
        tapText("Continue"); text("Use at least 10 characters")
        fill(backupPassword, "something-else")
        tapText("Continue"); text("The passwords don't match"); shot("local-11-backup-password")
        fields(2)[1].text = backupPassword
        tapText("Continue")
        find(By.text(Pattern.compile("save", Pattern.CASE_INSENSITIVE)).clazz("android.widget.Button").enabled(true)).click()
        text("Save a backup")
        Thread.sleep(2000); shot("local-12-backup-saved")
        val files = device.executeShellCommand("ls /sdcard/Download /sdcard/Documents")
        assertTrue(files, "password-backup-" in files)
    }

    @Test
    fun t06_automaticBackup() {
        openUnlocked(); openSettings()
        tapText("Automatic backup"); text("Choose a backup password"); shot("local-13-auto-password")
        fill(backupPassword, backupPassword)
        tapText("Continue")
        // Android's own pages for choosing a folder
        tap(By.text(Pattern.compile("use this folder", Pattern.CASE_INSENSITIVE)))
        tap(By.text(Pattern.compile("allow", Pattern.CASE_INSENSITIVE)))
        find(By.textStartsWith("On. Last backup")); shot("local-13-auto-on")
        val first = automaticBackups().single()

        openUnlocked()
        tapDesc("Create"); tapText("Create Password"); text("Service")
        fill("Added later", "", "dave", "later-password")
        tapDesc("Save"); text("Added later")
        // Saved even though the app is not open anymore
        device.pressHome()
        val end = System.currentTimeMillis() + 90_000
        while (System.currentTimeMillis() < end && automaticBackups() == listOf(first)) Thread.sleep(1000)
        assertNotEquals(first, automaticBackups().single())
    }

    @Test
    fun t07_deleteEverything() {
        openUnlocked(); text("Testbank")
        tapDesc("Settings"); text("Not connected to a server"); shot("local-13-menu")
        tapText("Delete all passwords"); find(By.textStartsWith("All passwords on this phone will be deleted"))
        shot("local-14-delete")
        // The app restarts here, which also ends this run. LocalRestoreTest checks what is left.
        tapText("Delete")
        Thread.sleep(10_000)
    }
}

/** A new start with the backup of [LocalModeTest], which has to run before. */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class LocalRestoreTest : LocalAppTest() {
    @Test
    fun t01_restoreBackup() {
        openApp()
        text("Welcome to Passwords")
        tapText("On this phone"); tapText("Restore a backup")
        find(backupFile, 60_000).click()
        text("Enter the password that you chose for this backup.")
        fields(1)[0].text = "wrong-password"; tapText("Continue")
        text("Wrong password, or the file is damaged"); shot("local-15-wrong-password")
        fields(1)[0].text = backupPassword; tapText("Continue")
        enterPasscode("Create a passcode", passcode)
        enterPasscode("Confirm passcode", passcode)
        text("Testbank"); text("Webshop"); text("Added later"); shot("local-16-restored")
        tapText("Testbank"); text("alice"); tapDesc("Show value"); text("s3cret-Bank!")
    }

    @Test
    fun t02_restoringAgainAddsNothing() {
        openUnlocked(); openSettings()
        tapText("Restore a backup")
        find(backupFile, 60_000).click()
        fields(1)[0].text = backupPassword; tapText("Continue")
        gone("Enter the password that you chose for this backup.")
        text("Save a backup"); shot("local-17-restored-again")
        // It was not turned on again, but the last file has to be there still
        text("Save an encrypted backup by itself after every change")
    }

    @Test
    fun t03_automaticBackupIsCompleteAndOpens() {
        val file = device.executeShellCommand("cat /sdcard/Documents/${automaticBackups().single()}")
        val passwords = VaultBackup.open(file.toByteArray(), backupPassword).passwords
        assertEquals(setOf("Testbank", "Webshop", "Added later"), passwords.map { it.label }.toSet())
        assertEquals("later-password", passwords.single { it.label == "Added later" }.password)
    }
}
