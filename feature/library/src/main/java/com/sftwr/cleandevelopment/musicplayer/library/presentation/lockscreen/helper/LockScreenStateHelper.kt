package com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.helper

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager
import android.util.Log

/**
 * Helper object providing keyguard and power state verification for the Lock Screen Player feature.
 * Ensures the Lock Screen Player activity is launched and displayed ONLY when the keyguard is locked
 * and never over an unlocked, interactive user session.
 */
object LockScreenStateHelper {

    private const val TAG = "LockScreenStateHelper"

    private fun safeLogD(tag: String, msg: String) {
        runCatching { Log.d(tag, msg) }
    }

    /**
     * Checks if the keyguard (device lock screen) is currently locked.
     */
    fun isKeyguardLocked(context: Context): Boolean {
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return keyguardManager?.isKeyguardLocked ?: false
    }

    /**
     * Checks if the device screen/power is interactive.
     */
    fun isInteractive(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return powerManager?.isInteractive ?: true
    }

    /**
     * Verifies whether the Lock Screen Player should be launched or displayed.
     * Logs `isKeyguardLocked`, `isInteractive`, `lockScreenEnabled`, and the current state.
     *
     * @return `true` ONLY if lockScreenEnabled is true AND keyguard is locked.
     *         `false` if keyguard is unlocked or if the device is in an unlocked interactive state.
     */
    fun shouldDisplayLockScreenPlayer(
        context: Context,
        lockScreenEnabled: Boolean,
        screenOrLifecycleState: String
    ): Boolean {
        return shouldDisplayLockScreenPlayer(
            isKeyguardLocked = isKeyguardLocked(context),
            isInteractive = isInteractive(context),
            lockScreenEnabled = lockScreenEnabled,
            screenOrLifecycleState = screenOrLifecycleState
        )
    }

    /**
     * Overload for verifying Lock Screen Player launch/display conditions directly with state parameters.
     * Useful for diagnostic checks and pure unit testing.
     */
    fun shouldDisplayLockScreenPlayer(
        isKeyguardLocked: Boolean,
        isInteractive: Boolean,
        lockScreenEnabled: Boolean,
        screenOrLifecycleState: String
    ): Boolean {
        val timestamp = System.currentTimeMillis()

        safeLogD(
            TAG,
            "[$timestamp] Display check at state '$screenOrLifecycleState': " +
                    "isKeyguardLocked=$isKeyguardLocked, isInteractive=$isInteractive, " +
                    "lockScreenEnabled=$lockScreenEnabled"
        )

        if (!lockScreenEnabled) {
            safeLogD(
                TAG,
                "[$timestamp] Display check failed for state '$screenOrLifecycleState': " +
                        "Lock Screen Player setting is disabled by user."
            )
            return false
        }

        if (!isKeyguardLocked) {
            safeLogD(
                TAG,
                "[$timestamp] Display check failed for state '$screenOrLifecycleState': " +
                        "Keyguard is NOT locked (unlocked session, isInteractive=$isInteractive). " +
                        "Lock Screen Activity must NOT launch or remain displayed."
            )
            return false
        }

        safeLogD(
            TAG,
            "[$timestamp] Display check passed for state '$screenOrLifecycleState': " +
                    "Keyguard is locked and Lock Screen Player feature is enabled."
        )
        return true
    }
}
