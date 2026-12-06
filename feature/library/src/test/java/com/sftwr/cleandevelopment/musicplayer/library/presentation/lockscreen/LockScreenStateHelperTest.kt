package com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen

import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.helper.LockScreenStateHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockScreenStateHelperTest {

    @Test
    fun shouldDisplayLockScreenPlayer_whenSettingDisabled_returnsFalse() {
        val result = LockScreenStateHelper.shouldDisplayLockScreenPlayer(
            isKeyguardLocked = true,
            isInteractive = false,
            lockScreenEnabled = false,
            screenOrLifecycleState = "TEST_DISABLED"
        )
        assertFalse(result)
    }

    @Test
    fun shouldDisplayLockScreenPlayer_whenKeyguardUnlockedAndInteractive_returnsFalse() {
        val result = LockScreenStateHelper.shouldDisplayLockScreenPlayer(
            isKeyguardLocked = false,
            isInteractive = true,
            lockScreenEnabled = true,
            screenOrLifecycleState = "TEST_UNLOCKED_INTERACTIVE"
        )
        assertFalse(result)
    }

    @Test
    fun shouldDisplayLockScreenPlayer_whenKeyguardUnlockedAndNotInteractive_returnsFalse() {
        val result = LockScreenStateHelper.shouldDisplayLockScreenPlayer(
            isKeyguardLocked = false,
            isInteractive = false,
            lockScreenEnabled = true,
            screenOrLifecycleState = "TEST_UNLOCKED_NON_INTERACTIVE"
        )
        assertFalse(result)
    }

    @Test
    fun shouldDisplayLockScreenPlayer_whenKeyguardLockedAndEnabled_returnsTrue() {
        val result = LockScreenStateHelper.shouldDisplayLockScreenPlayer(
            isKeyguardLocked = true,
            isInteractive = false,
            lockScreenEnabled = true,
            screenOrLifecycleState = "TEST_LOCKED"
        )
        assertTrue(result)
    }
}
