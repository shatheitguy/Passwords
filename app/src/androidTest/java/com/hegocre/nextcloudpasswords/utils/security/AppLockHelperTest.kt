package com.hegocre.nextcloudpasswords.utils.security

import android.os.SystemClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.test.platform.app.InstrumentationRegistry
import com.hegocre.nextcloudpasswords.preferences.PreferencesManager
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

class AppLockHelperTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferencesManager = PreferencesManager.getInstance(context)
    private val appLockHelper = AppLockHelper.getInstance(context)
    private var hadAppLock = false

    @Before
    fun setUp() = runBlocking {
        hadAppLock = preferencesManager.getHasAppLock().first()
        appLockHelper.enableLock()
    }

    @After
    fun tearDown() = runBlocking {
        preferencesManager.setHasAppLock(hadAppLock)
        appLockHelper.enableLock()
    }

    @Test
    fun waitsUntilTheAppIsUnlocked() = runBlocking {
        preferencesManager.setHasAppLock(true)
        val unlocked = async { appLockHelper.awaitUnlocked() }

        delay(500.milliseconds)
        assertFalse(unlocked.isCompleted)

        appLockHelper.disableLock()
        withTimeout(5000.milliseconds) { unlocked.await() }
    }

    @Test
    fun doesNotWaitWithoutAppLock() = runBlocking {
        preferencesManager.setHasAppLock(false)
        withTimeout(5000.milliseconds) { appLockHelper.awaitUnlocked() }
    }

    @Test
    fun wrongPasscodesAreCountedOnlyWhenComplete() = runBlocking {
        val previousPasscode = preferencesManager.getAppLockPasscode()
        preferencesManager.setAppLockPasscode("2580")
        preferencesManager.setFailedPasscodeAttempts(0)
        try {
            for (part in listOf("", "2", "25", "258")) assertFalse(appLockHelper.checkPasscode(part).await())
            assertEquals(0, preferencesManager.getFailedPasscodeAttempts())

            repeat(4) { assertFalse(appLockHelper.checkPasscode("0000").await()) }
            assertTrue(appLockHelper.checkPasscode("2580").await())
            assertEquals(0, preferencesManager.getFailedPasscodeAttempts())

            // From the fifth on, not even the right one is accepted for a while
            repeat(5) { assertFalse(appLockHelper.checkPasscode("0000").await()) }
            assertTrue(appLockHelper.retryAt.value - SystemClock.elapsedRealtime() in 20_000L..30_000L)
            assertFalse(appLockHelper.checkPasscode("2580").await())
            assertEquals(5, preferencesManager.getFailedPasscodeAttempts())
        } finally {
            preferencesManager.setAppLockPasscode(previousPasscode)
            preferencesManager.setFailedPasscodeAttempts(0)
        }
    }
}
