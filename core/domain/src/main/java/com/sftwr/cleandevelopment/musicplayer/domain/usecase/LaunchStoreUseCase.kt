package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.domain.launcher.AppStoreLauncher
import com.sftwr.cleandevelopment.musicplayer.domain.model.StoreConfig
import com.sftwr.cleandevelopment.musicplayer.domain.strategy.DefaultStorePolicyStrategy
import com.sftwr.cleandevelopment.musicplayer.domain.strategy.StorePolicyStrategy
import javax.inject.Inject

/**
 * Use case responsible for launching a specific store to rate the app,
 * enforcing store review policy restrictions resolved via strategy.
 */
class LaunchStoreUseCase @Inject constructor(
    private val launchers: Set<@JvmSuppressWildcards AppStoreLauncher>,
    private val storeConfig: StoreConfig,
    private val storePolicyStrategy: StorePolicyStrategy = DefaultStorePolicyStrategy()
) {
    operator fun invoke(context: Context, storeId: String, appPackageName: String) {
        if (!storePolicyStrategy.canLaunch(storeId, storeConfig)) {
            return
        }
        val launcher = launchers.find { it.storeId == storeId }
        launcher?.launch(context, appPackageName)
    }
}
