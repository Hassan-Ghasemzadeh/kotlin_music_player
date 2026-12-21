package com.sftwr.cleandevelopment.musicplayer.library.core.sensor

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShakeDetectorFactory @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    fun create(onShake: () -> Unit): ShakeDetector {
        return ShakeDetector(context, onShake)
    }
}
