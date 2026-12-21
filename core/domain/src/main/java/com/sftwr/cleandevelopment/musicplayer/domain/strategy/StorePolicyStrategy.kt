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

/**
 * Individual rule interface for store policy filtering.
 */
interface StorePolicyRule {
    fun matches(storeConfig: StoreConfig): Boolean
    fun filter(launchers: Set<AppStoreLauncher>, storeConfig: StoreConfig, context: Context): List<AppStoreLauncher>
    fun canLaunch(storeId: String, storeConfig: StoreConfig): Boolean
}

class MyketStorePolicyRule : StorePolicyRule {
    override fun matches(storeConfig: StoreConfig): Boolean = storeConfig.isMyket
    override fun filter(launchers: Set<AppStoreLauncher>, storeConfig: StoreConfig, context: Context): List<AppStoreLauncher> {
        return launchers.filter { it.storeId == "myket" }
    }
    override fun canLaunch(storeId: String, storeConfig: StoreConfig): Boolean = storeId == "myket"
}

class BazaarStorePolicyRule : StorePolicyRule {
    override fun matches(storeConfig: StoreConfig): Boolean = storeConfig.isBazaar
    override fun filter(launchers: Set<AppStoreLauncher>, storeConfig: StoreConfig, context: Context): List<AppStoreLauncher> {
        return launchers.filter { it.storeId == "bazaar" }
    }
    override fun canLaunch(storeId: String, storeConfig: StoreConfig): Boolean = storeId == "bazaar"
}

class DefaultStorePolicyRule : StorePolicyRule {
    override fun matches(storeConfig: StoreConfig): Boolean = true
    override fun filter(launchers: Set<AppStoreLauncher>, storeConfig: StoreConfig, context: Context): List<AppStoreLauncher> {
        return if (!storeConfig.showOtherStores) {
            launchers.filter { it.storeId == storeConfig.storeName }
        } else {
            val availableLaunchers = launchers.filter { it.isAvailable(context) }
            availableLaunchers.ifEmpty { launchers.toList() }
        }
    }
    override fun canLaunch(storeId: String, storeConfig: StoreConfig): Boolean = true
}

class DefaultStorePolicyStrategy @Inject constructor() : StorePolicyStrategy {

    private val rules: List<StorePolicyRule> = listOf(
        MyketStorePolicyRule(),
        BazaarStorePolicyRule(),
        DefaultStorePolicyRule()
    )

    override fun filterLaunchers(
        launchers: Set<AppStoreLauncher>,
        storeConfig: StoreConfig,
        context: Context
    ): List<AppStoreLauncher> {
        val matchingRule = rules.firstOrNull { it.matches(storeConfig) } ?: DefaultStorePolicyRule()
        return matchingRule.filter(launchers, storeConfig, context)
    }

    override fun canLaunch(storeId: String, storeConfig: StoreConfig): Boolean {
        if (storeConfig.isMyket && storeId != "myket") return false
        if (storeConfig.isBazaar && storeId != "bazaar") return false
        return true
    }
}
