package com.sftwr.cleandevelopment.musicplayer.data.ad.provider

import android.app.Activity
import android.content.Context

/**
 * Strategy interface isolating provider-specific Ad SDK operations (Tapsell, Google AdMob, etc.)
 * adhering to the Open/Closed Principle.
 */
interface AdSdkProvider {
    fun initialize(context: Context, onInitialized: () -> Unit)
    fun setUserConsent(activityContext: Context?, userConsent: Boolean)
    fun requestBannerAd(
        zoneId: String,
        activity: Activity?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    )
    fun requestNativeAd(
        zoneId: String,
        activity: Activity?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    )
    fun requestRewardedAd(
        zoneId: String,
        activity: Activity?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    )
    fun showRewardedAd(
        adId: String,
        activity: Activity,
        onRewarded: () -> Unit,
        onError: (error: String) -> Unit,
        onClosed: () -> Unit
    )
    fun destroyBannerAd(zoneId: String)
    fun destroyNativeAd(zoneId: String)
}
