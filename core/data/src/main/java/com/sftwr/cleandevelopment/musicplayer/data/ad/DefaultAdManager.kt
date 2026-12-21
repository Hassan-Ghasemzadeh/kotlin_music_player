package com.sftwr.cleandevelopment.musicplayer.data.ad

import android.app.Activity
import android.content.Context
import android.util.Log
import com.sftwr.cleandevelopment.musicplayer.data.ad.provider.AdSdkProvider
import com.sftwr.cleandevelopment.musicplayer.data.ad.provider.TapsellAdSdkProvider
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PremiumRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "DefaultAdManager"

/**
 * Production implementation of [AdManager] integrating [AdSdkProvider] (Tapsell Mediation SDK).
 * Respects user premium ad-free preferences and handles safe context invocation.
 */
@Singleton
class DefaultAdManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val premiumRepository: PremiumRepository,
    private val adSdkProvider: AdSdkProvider = TapsellAdSdkProvider()
) : AdManager {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val _isAdFree = MutableStateFlow(false)
    override val isAdFree: StateFlow<Boolean> = _isAdFree.asStateFlow()

    private val _isInitialized = MutableStateFlow(false)
    override val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    init {
        scope.launch {
            premiumRepository.isAdFree.collect { adFree ->
                _isAdFree.value = adFree
            }
        }
        initialize()
    }

    override fun initialize() {
        if (_isInitialized.value) return
        scope.launch(Dispatchers.IO) {
            adSdkProvider.initialize(context) {
                _isInitialized.value = true
            }
        }
    }

    override fun setUserConsent(activityContext: Context?, userConsent: Boolean) {
        adSdkProvider.setUserConsent(activityContext, userConsent)
    }

    override fun setAdFree(isAdFree: Boolean) {
        scope.launch {
            premiumRepository.setAdFree(isAdFree)
        }
    }

    private suspend fun ensureSdkInitialized() {
        if (!_isInitialized.value) {
            Log.d(TAG, "Ensuring Ad SDK initialization...")
            initialize()
            withTimeoutOrNull(3000) {
                _isInitialized.first { it }
            }
            _isInitialized.value = true
        }
    }

    override fun requestBannerAd(
        zoneId: String,
        activityContext: Context?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    ) {
        if (_isAdFree.value) {
            Log.d(TAG, "User is premium. Bypassing requestBannerAd for zone: $zoneId")
            scope.launch(Dispatchers.Main) { onFailure("User is premium (ad-free)") }
            return
        }

        val activity = activityContext as? Activity
        if (activity != null && (activity.isFinishing || activity.isDestroyed)) {
            Log.w(TAG, "Activity is finishing or destroyed. Aborting banner ad request.")
            scope.launch(Dispatchers.Main) { onFailure("Activity is finishing or destroyed") }
            return
        }

        if (activity != null) {
            setUserConsent(activity, true)
        }

        scope.launch(Dispatchers.Main) {
            ensureSdkInitialized()

            adSdkProvider.requestBannerAd(
                zoneId = zoneId,
                activity = activity,
                onSuccess = { adId -> scope.launch(Dispatchers.Main) { onSuccess(adId) } },
                onFailure = { error -> scope.launch(Dispatchers.Main) { onFailure(error) } }
            )
        }
    }

    override fun requestNativeAd(
        zoneId: String,
        activityContext: Context?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    ) {
        if (_isAdFree.value) {
            Log.d(TAG, "User is premium. Bypassing requestNativeAd for zone: $zoneId")
            scope.launch(Dispatchers.Main) { onFailure("User is premium (ad-free)") }
            return
        }

        val activity = activityContext as? Activity
        if (activity != null && (activity.isFinishing || activity.isDestroyed)) {
            Log.w(TAG, "Activity is finishing or destroyed. Aborting native ad request.")
            scope.launch(Dispatchers.Main) { onFailure("Activity is finishing or destroyed") }
            return
        }

        if (activity != null) {
            setUserConsent(activity, true)
        }

        scope.launch(Dispatchers.Main) {
            ensureSdkInitialized()

            adSdkProvider.requestNativeAd(
                zoneId = zoneId,
                activity = activity,
                onSuccess = { adId -> scope.launch(Dispatchers.Main) { onSuccess(adId) } },
                onFailure = { error -> scope.launch(Dispatchers.Main) { onFailure(error) } }
            )
        }
    }

    override fun requestRewardedAd(
        zoneId: String,
        activityContext: Context?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    ) {
        if (_isAdFree.value) {
            Log.d(TAG, "User is premium. Rewarded ad automatically granted for zone: $zoneId")
            scope.launch(Dispatchers.Main) { onSuccess("PREMIUM_BYPASS_AD_ID") }
            return
        }

        val activity = activityContext as? Activity
        if (activity != null && (activity.isFinishing || activity.isDestroyed)) {
            Log.w(TAG, "Activity is finishing or destroyed. Aborting rewarded ad request.")
            scope.launch(Dispatchers.Main) { onFailure("Activity is finishing or destroyed") }
            return
        }

        if (activity != null) {
            setUserConsent(activity, true)
        }

        scope.launch(Dispatchers.Main) {
            ensureSdkInitialized()

            adSdkProvider.requestRewardedAd(
                zoneId = zoneId,
                activity = activity,
                onSuccess = { adId -> scope.launch(Dispatchers.Main) { onSuccess(adId) } },
                onFailure = { error -> scope.launch(Dispatchers.Main) { onFailure(error) } }
            )
        }
    }

    override fun showRewardedAd(
        adId: String,
        activityContext: Context?,
        onRewarded: () -> Unit,
        onError: (error: String) -> Unit,
        onClosed: () -> Unit
    ) {
        if (_isAdFree.value || adId == "PREMIUM_BYPASS_AD_ID") {
            Log.d(TAG, "User is premium or bypass active. Unlocking reward directly.")
            scope.launch(Dispatchers.Main) {
                onRewarded()
                onClosed()
            }
            return
        }

        val activity = activityContext as? Activity
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            Log.w(TAG, "Activity is finishing or destroyed. Aborting showing rewarded ad.")
            scope.launch(Dispatchers.Main) { onError("Activity is finishing or destroyed") }
            return
        }

        setUserConsent(activity, true)

        adSdkProvider.showRewardedAd(
            adId = adId,
            activity = activity,
            onRewarded = { scope.launch(Dispatchers.Main) { onRewarded() } },
            onError = { error -> scope.launch(Dispatchers.Main) { onError(error) } },
            onClosed = { scope.launch(Dispatchers.Main) { onClosed() } }
        )
    }

    override fun destroyBannerAd(zoneId: String) {
        adSdkProvider.destroyBannerAd(zoneId)
    }

    override fun destroyNativeAd(zoneId: String) {
        adSdkProvider.destroyNativeAd(zoneId)
    }
}
