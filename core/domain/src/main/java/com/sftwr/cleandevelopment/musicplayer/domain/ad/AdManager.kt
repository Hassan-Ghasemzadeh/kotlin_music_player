package com.sftwr.cleandevelopment.musicplayer.domain.ad

import android.content.Context
import kotlinx.coroutines.flow.StateFlow

/**
 * Focused interface contract for checking user ad status (free vs premium).
 */
interface AdStatusProvider {
    val isAdFree: StateFlow<Boolean>
    val isInitialized: StateFlow<Boolean>
    fun setAdFree(isAdFree: Boolean)
}

/**
 * Focused interface contract for SDK initialization and GDPR consent transmission.
 */
interface AdConsentManager {
    fun initialize()
    fun setUserConsent(activityContext: Context?, userConsent: Boolean = true)
}

/**
 * Focused interface contract for requesting and destroying banner ads.
 */
interface BannerAdProvider {
    fun requestBannerAd(
        zoneId: String,
        activityContext: Context?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    )
    fun destroyBannerAd(zoneId: String)
}

/**
 * Focused interface contract for requesting and destroying native ad cards.
 */
interface NativeAdProvider {
    fun requestNativeAd(
        zoneId: String,
        activityContext: Context?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    )
    fun destroyNativeAd(zoneId: String)
}

/**
 * Focused interface contract for requesting and displaying rewarded video ads.
 */
interface RewardedAdProvider {
    fun requestRewardedAd(
        zoneId: String,
        activityContext: Context?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    )
    fun showRewardedAd(
        adId: String,
        activityContext: Context?,
        onRewarded: () -> Unit,
        onError: (error: String) -> Unit,
        onClosed: () -> Unit = {}
    )
}

/**
 * Combined interface contract for Tapsell Mediation Ad operations.
 * Enforces premium (ad-free) checks before loading any ads.
 */
interface AdManager : AdStatusProvider, AdConsentManager, BannerAdProvider, NativeAdProvider, RewardedAdProvider
