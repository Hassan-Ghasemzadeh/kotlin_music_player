package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.domain.launcher.AppStoreLauncher
import com.sftwr.cleandevelopment.musicplayer.domain.model.StoreConfig
import javax.inject.Inject

/**
 * Use case responsible for launching a specific store to rate the app,
 * enforcing store review policy restrictions based on flavor configuration.
 */
class LaunchStoreUseCase @Inject constructor(
    private val launchers: Set<@JvmSuppressWildcards AppStoreLauncher>,
    private val storeConfig: StoreConfig
) {
    operator fun invoke(context: Context, storeId: String, appPackageName: String) {
        if (storeConfig.isMyket && storeId != "myket") {
            // Myket build policy: reject launching non-Myket store
            return
        }
        if (storeConfig.isBazaar && storeId != "bazaar") {
            // Bazaar build policy: reject launching non-Bazaar store
            return
        }
        val launcher = launchers.find { it.storeId == storeId }
        launcher?.launch(context, appPackageName)
    }
}
