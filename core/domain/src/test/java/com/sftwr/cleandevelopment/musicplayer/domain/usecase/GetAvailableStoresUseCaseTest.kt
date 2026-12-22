package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import android.content.Context
import android.content.ContextWrapper
import com.sftwr.cleandevelopment.musicplayer.domain.launcher.AppStoreLauncher
import com.sftwr.cleandevelopment.musicplayer.domain.model.StoreConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetAvailableStoresUseCaseTest {

    private val context = TestContext()
    private val myketLauncher = FakeAppStoreLauncher("myket", "Myket", "ir.myket.internal")
    private val bazaarLauncher = FakeAppStoreLauncher("bazaar", "Cafe Bazaar", "com.farsitel.bazaar")
    private val googlePlayLauncher = FakeAppStoreLauncher("google_play", "Google Play Store", "com.android.vending")
    private val launchers: Set<AppStoreLauncher> = setOf(myketLauncher, bazaarLauncher, googlePlayLauncher)

    @Test
    fun invoke_inMyketFlavor_returnsOnlyMyketStore() {
        val storeConfig = StoreConfig(
            storeName = "myket",
            isMyket = true,
            isBazaar = false,
            showOtherStores = false
        )
        val useCase = GetAvailableStoresUseCase(launchers, storeConfig)
        val result = useCase(context, "com.example.app")

        assertEquals(1, result.size)
        assertEquals("myket", result[0].id)
        assertEquals("Myket", result[0].name)
    }

    @Test
    fun invoke_inBazaarFlavor_returnsOnlyBazaarStore() {
        val storeConfig = StoreConfig(
            storeName = "bazaar",
            isMyket = false,
            isBazaar = true,
            showOtherStores = false
        )
        val useCase = GetAvailableStoresUseCase(launchers, storeConfig)
        val result = useCase(context, "com.example.app")

        assertEquals(1, result.size)
        assertEquals("bazaar", result[0].id)
        assertEquals("Cafe Bazaar", result[0].name)
    }

    @Test
    fun invoke_inStandardFlavor_returnsAllAvailableStores() {
        val storeConfig = StoreConfig(
            storeName = "standard",
            isMyket = false,
            isBazaar = false,
            showOtherStores = true
        )
        val useCase = GetAvailableStoresUseCase(launchers, storeConfig)
        val result = useCase(context, "com.example.app")

        assertEquals(3, result.size)
        assertTrue(result.any { it.id == "myket" })
        assertTrue(result.any { it.id == "bazaar" })
        assertTrue(result.any { it.id == "google_play" })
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
