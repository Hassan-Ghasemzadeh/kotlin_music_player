package com.sftwr.cleandevelopment.musicplayer.domain.strategy

import android.content.Context
import com.sftwr.cleandevelopment.musicplayer.domain.launcher.AppStoreLauncher
import com.sftwr.cleandevelopment.musicplayer.domain.model.StoreConfig
import javax.inject.Inject

/**
 * Strategy interface for store resolution policy adhering to Open/Closed Principle.
 */
interface StorePolicyStrategy {
    fun filterLaunchers(launchers: Set<AppStoreLauncher>, storeConfig: StoreConfig, context: Context): List<AppStoreLauncher>
    fun canLaunch(storeId: String, storeConfig: StoreConfig): Boolean
}

class DefaultStorePolicyStrategy @Inject constructor() : StorePolicyStrategy {
    override fun filterLaunchers(
        launchers: Set<AppStoreLauncher>,
        storeConfig: StoreConfig,
        context: Context
    ): List<AppStoreLauncher> {
        return when {
            storeConfig.isMyket -> {
                launchers.filter { it.storeId == "myket" }
            }
            storeConfig.isBazaar -> {
                launchers.filter { it.storeId == "bazaar" }
            }
            !storeConfig.showOtherStores -> {
                launchers.filter { it.storeId == storeConfig.storeName }
            }
            else -> {
                val availableLaunchers = launchers.filter { it.isAvailable(context) }
                availableLaunchers.ifEmpty { launchers.toList() }
            }
        }
    }

    override fun canLaunch(storeId: String, storeConfig: StoreConfig): Boolean {
        if (storeConfig.isMyket && storeId != "myket") return false
        if (storeConfig.isBazaar && storeId != "bazaar") return false
        return true
    }
}
