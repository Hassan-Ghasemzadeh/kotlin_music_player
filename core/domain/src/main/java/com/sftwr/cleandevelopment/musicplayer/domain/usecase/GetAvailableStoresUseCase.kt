package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.domain.launcher.AppStoreLauncher
import com.sftwr.cleandevelopment.musicplayer.domain.model.StoreConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.StoreOption
import com.sftwr.cleandevelopment.musicplayer.domain.strategy.DefaultStorePolicyStrategy
import com.sftwr.cleandevelopment.musicplayer.domain.strategy.StorePolicyStrategy
import javax.inject.Inject

/**
 * Use case responsible for retrieving available app store rating options,
 * strictly filtered according to store policies resolved via strategy.
 */
class GetAvailableStoresUseCase @Inject constructor(
    private val launchers: Set<@JvmSuppressWildcards AppStoreLauncher>,
    private val storeConfig: StoreConfig,
    private val storePolicyStrategy: StorePolicyStrategy = DefaultStorePolicyStrategy()
) {
    operator fun invoke(context: Context, appPackageName: String): List<StoreOption> {
        val targetLaunchers = storePolicyStrategy.filterLaunchers(launchers, storeConfig, context)
        return targetLaunchers.map { it.toStoreOption(appPackageName) }
    }
}
