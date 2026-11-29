package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.domain.launcher.AppStoreLauncher
import com.sftwr.cleandevelopment.musicplayer.domain.model.StoreConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.StoreOption
import javax.inject.Inject

/**
 * Use case responsible for retrieving available app store rating options,
 * strictly filtered according to store policies and build flavor configuration.
 */
class GetAvailableStoresUseCase @Inject constructor(
    private val launchers: Set<@JvmSuppressWildcards AppStoreLauncher>,
    private val storeConfig: StoreConfig
) {
    operator fun invoke(context: Context, appPackageName: String): List<StoreOption> {
        val targetLaunchers = when {
            storeConfig.isMyket -> {
                // Strict policy for Myket: ONLY Myket launcher is returned.
                // All other store options, URIs, and references are omitted.
                launchers.filter { it.storeId == "myket" }
            }
            storeConfig.isBazaar -> {
                // Strict policy for Bazaar: ONLY Bazaar launcher is returned.
                launchers.filter { it.storeId == "bazaar" }
            }
            !storeConfig.showOtherStores -> {
                launchers.filter { it.storeId == storeConfig.storeName }
            }
            else -> {
                // Standard flavor (SHOW_OTHER_STORES = true): show installed or available launchers.
                val availableLaunchers = launchers.filter { it.isAvailable(context) }
                availableLaunchers.ifEmpty { launchers.toList() }
            }
        }
        return targetLaunchers.map { it.toStoreOption(appPackageName) }
    }
}
