package com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen

import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.helper.LockScreenPermissionHelper
import org.junit.Assert.assertNotNull
import org.junit.Test

class LockScreenPermissionHelperTest {

    @Test
    fun isMiuiOrHyperOs_executesWithoutExceptions() {
        val isMiui = LockScreenPermissionHelper.isMiuiOrHyperOs()
        assertNotNull(isMiui)
    }
}
