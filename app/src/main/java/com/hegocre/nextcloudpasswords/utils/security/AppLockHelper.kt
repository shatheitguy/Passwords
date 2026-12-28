package com.hegocre.nextcloudpasswords.utils.security

import android.os.SystemClock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.hegocre.nextcloudpasswords.preferences.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes

class AppLockHelper private constructor(context: Context) {
    private val preferencesManager = PreferencesManager.getInstance(context)
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var reLockJob: Job? = null

    private var _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean>
        get() = _isLocked.asStateFlow()

    private var lastResetTime = 0L

    // Counted from when the app starts, so neither restarting it nor changing the clock helps
    private val _retryAt = MutableStateFlow(
        SystemClock.elapsedRealtime() + lockoutAfter(preferencesManager.getFailedPasscodeAttempts()).inWholeMilliseconds
    )

    /** When a passcode can be entered again, in [SystemClock.elapsedRealtime]. */
    val retryAt: StateFlow<Long>
        get() = _retryAt.asStateFlow()

    private val passcodeMutex = Mutex()

    init {
        // For as long as the app runs, and not only while it is open. Otherwise it could be opened
        // without the passcode when it was closed right before the screen was turned off.
        ContextCompat.registerReceiver(
            context.applicationContext,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = enableLock()
            },
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    /** Called with every added digit, so only entries as long as the passcode count as attempts. */
    fun checkPasscode(passcode: String): Deferred<Boolean> {
        return scope.async(Dispatchers.Default) {
            passcodeMutex.withLock {
                val correctPasscode = preferencesManager.getAppLockPasscode() ?: return@async false
                if (passcode.length != correctPasscode.length) return@async false
                if (SystemClock.elapsedRealtime() < _retryAt.value) return@async false

                val isCorrect = passcode == correctPasscode
                val failedAttempts =
                    if (isCorrect) 0 else preferencesManager.getFailedPasscodeAttempts() + 1
                preferencesManager.setFailedPasscodeAttempts(failedAttempts)
                _retryAt.value =
                    SystemClock.elapsedRealtime() + lockoutAfter(failedAttempts).inWholeMilliseconds
                isCorrect
            }
        }
    }

    fun disableLock() {
        val currentTime = System.currentTimeMillis()
        if (!_isLocked.value && currentTime - lastResetTime < 1000) return
        lastResetTime = currentTime

        reLockJob?.cancel()
        _isLocked.value = false
        reLockJob = scope.launch {
            delay(2.minutes)
            enableLock()
        }
    }

    fun enableLock() {
        reLockJob?.cancel()
        _isLocked.value = true
    }

    /** Returns as soon as the app is not locked, right away if the app lock is off. */
    suspend fun awaitUnlocked() {
        combine(preferencesManager.getHasAppLock(), isLocked) { hasAppLock, isLocked ->
            hasAppLock && isLocked
        }.first { shouldLock -> !shouldLock }
    }

    companion object {
        /** How long to wait after a number of wrong passcodes in a row. */
        fun lockoutAfter(failedAttempts: Int): Duration = when {
            failedAttempts < 5 -> Duration.ZERO
            else -> (30.seconds * (1 shl (failedAttempts - 5).coerceAtMost(10))).coerceAtMost(15.minutes)
        }

        private var instance: AppLockHelper? = null

        fun getInstance(context: Context): AppLockHelper {
            synchronized(this) {
                var tempInstance = instance
                if (tempInstance == null) {
                    tempInstance = AppLockHelper(context)
                }
                instance = tempInstance
                return tempInstance
            }
        }
    }
}