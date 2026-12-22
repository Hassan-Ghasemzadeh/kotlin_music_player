package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import android.content.Context
import android.content.ContextWrapper
import com.sftwr.cleandevelopment.musicplayer.domain.launcher.AppStoreLauncher
import com.sftwr.cleandevelopment.musicplayer.domain.model.StoreConfig
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchStoreUseCaseTest {

    private val context = TestContext()
    private val myketLauncher = FakeAppStoreLauncher("myket", "Myket", "ir.myket.internal")
    private val bazaarLauncher = FakeAppStoreLauncher("bazaar", "Cafe Bazaar", "com.farsitel.bazaar")
    private val googlePlayLauncher = FakeAppStoreLauncher("google_play", "Google Play Store", "com.android.vending")
    private val launchers: Set<AppStoreLauncher> = setOf(myketLauncher, bazaarLauncher, googlePlayLauncher)

    @Test
    fun invoke_inMyketFlavor_launchesMyketAndRejectsOtherStores() {
        val storeConfig = StoreConfig(
            storeName = "myket",
            isMyket = true,
            isBazaar = false,
            showOtherStores = false
        )
        val useCase = LaunchStoreUseCase(launchers, storeConfig)

        // Try launching Bazaar in Myket flavor -> should be rejected
        useCase(context, "bazaar", "com.example.app")
        assertFalse(bazaarLauncher.isLaunched)

        // Try launching Myket in Myket flavor -> should succeed
        useCase(context, "myket", "com.example.app")
        assertTrue(myketLauncher.isLaunched)
    }

    @Test
    fun invoke_inBazaarFlavor_launchesBazaarAndRejectsOtherStores() {
        val storeConfig = StoreConfig(
            storeName = "bazaar",
            isMyket = false,
            isBazaar = true,
            showOtherStores = false
        )
        val useCase = LaunchStoreUseCase(launchers, storeConfig)

        // Try launching Myket in Bazaar flavor -> should be rejected
        useCase(context, "myket", "com.example.app")
        assertFalse(myketLauncher.isLaunched)

        // Try launching Bazaar in Bazaar flavor -> should succeed
        useCase(context, "bazaar", "com.example.app")
        assertTrue(bazaarLauncher.isLaunched)
    }

    private class FakeAppStoreLauncher(
        override val storeId: String,
        override val storeName: String,
        override val packageName: String,
        override val marketUriTemplate: String = "$storeId://details?id={package}",
        override val webUrlTemplate: String = "https://$storeId.com/app/{package}"
    ) : AppStoreLauncher {
        var isLaunched = false

        override fun isAvailable(context: Context): Boolean = true

        override fun launch(context: Context, appPackageName: String) {
            isLaunched = true
        }
    }

    private class TestContext : ContextWrapper(null)
}
