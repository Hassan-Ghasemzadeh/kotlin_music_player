package com.sftwr.cleandevelopment.musicplayer.data.ad.provider

import android.app.Activity
import android.content.Context
import android.util.Log
import ir.tapsell.mediation.Tapsell
import ir.tapsell.mediation.ad.AdStateListener
import ir.tapsell.mediation.ad.request.BannerSize
import ir.tapsell.mediation.ad.request.RequestResultListener
import ir.tapsell.mediation.ad.show.AdShowCompletionState
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "TapsellAdSdkProvider"

/**
 * Tapsell Mediation SDK implementation of [AdSdkProvider].
 */
@Singleton
class TapsellAdSdkProvider @Inject constructor() : AdSdkProvider {

    override fun initialize(context: Context, onInitialized: () -> Unit) {
        try {
            Tapsell.setInitializationListener {
                Log.d(TAG, "Tapsell Mediation Initialization callback received.")
                onInitialized()
            }
            Tapsell.initialize(context)
            Log.d(TAG, "Tapsell.initialize(context) called.")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing Tapsell Mediation SDK: ${e.message}", e)
        }
    }

    override fun setUserConsent(activityContext: Context?, userConsent: Boolean) {
        val activity = activityContext as? Activity
        try {
            if (activity != null) {
                Tapsell.setUserConsent(activity, userConsent)
                Log.d(TAG, "Tapsell.setUserConsent(activity, $userConsent) called successfully.")
            } else {
                Tapsell.setUserConsent(userConsent)
                Log.d(TAG, "Tapsell.setUserConsent($userConsent) called.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting user consent with activity: ${e.message}", e)
            try {
                Tapsell.setUserConsent(userConsent)
                Log.d(TAG, "Tapsell.setUserConsent($userConsent) fallback called.")
            } catch (ex: Exception) {
                Log.e(TAG, "Error setting user consent fallback: ${ex.message}", ex)
            }
        }
    }

    override fun requestBannerAd(
        zoneId: String,
        activity: Activity?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    ) {
        try {
            Tapsell.requestBannerAd(
                zoneId,
                BannerSize.BANNER_320_50,
                activity,
                object : RequestResultListener {
                    override fun onSuccess(adId: String) {
                        Log.d(TAG, "Banner Ad loaded successfully. adId: $adId")
                        onSuccess(adId)
                    }

                    override fun onFailure(message: String) {
                        Log.w(TAG, "Failed to load Banner Ad for zone $zoneId: $message")
                        onFailure(message)
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exception requesting banner ad: ${e.message}", e)
            onFailure(e.message ?: "Exception requesting banner ad")
        }
    }

    override fun requestNativeAd(
        zoneId: String,
        activity: Activity?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    ) {
        try {
            Tapsell.requestNativeAd(
                zoneId,
                activity,
                object : RequestResultListener {
                    override fun onSuccess(adId: String) {
                        Log.d(TAG, "Native Ad loaded successfully. adId: $adId")
                        onSuccess(adId)
                    }

                    override fun onFailure(message: String) {
                        Log.w(TAG, "Failed to load Native Ad for zone $zoneId: $message")
                        onFailure(message)
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exception requesting native ad: ${e.message}", e)
            onFailure(e.message ?: "Exception requesting native ad")
        }
    }

    override fun requestRewardedAd(
        zoneId: String,
        activity: Activity?,
        onSuccess: (adId: String) -> Unit,
        onFailure: (error: String) -> Unit
    ) {
        try {
            Tapsell.requestRewardedAd(
                zoneId,
                activity,
                object : RequestResultListener {
                    override fun onSuccess(adId: String) {
                        Log.d(TAG, "Rewarded Ad loaded successfully. adId: $adId")
                        onSuccess(adId)
                    }

                    override fun onFailure(message: String) {
                        Log.w(TAG, "Failed to load Rewarded Ad for zone $zoneId: $message")
                        onFailure(message)
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exception requesting rewarded ad: ${e.message}", e)
            onFailure(e.message ?: "Exception requesting rewarded ad")
        }
    }

    override fun showRewardedAd(
        adId: String,
        activity: Activity,
        onRewarded: () -> Unit,
        onError: (error: String) -> Unit,
        onClosed: () -> Unit
    ) {
        try {
            Tapsell.showRewardedAd(
                adId,
                activity,
                object : AdStateListener.Rewarded {
                    override fun onRewarded() {
                        Log.d(TAG, "User earned reward for adId: $adId")
                        onRewarded()
                    }

                    override fun onAdClosed(completionState: AdShowCompletionState) {
                        Log.d(TAG, "Rewarded ad closed with state: $completionState")
                        onClosed()
                    }

                    override fun onAdFailed(message: String) {
                        Log.e(TAG, "Rewarded ad failed to show: $message")
                        onError(message)
                    }

                    override fun onAdImpression() {
                        Log.d(TAG, "Rewarded ad impression logged.")
                    }

                    override fun onAdClicked() {
                        Log.d(TAG, "Rewarded ad clicked.")
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exception showing rewarded ad: ${e.message}", e)
            onError(e.message ?: "Error showing rewarded ad")
        }
    }

    override fun destroyBannerAd(zoneId: String) {
        try {
            Tapsell.destroyBannerAd(zoneId)
        } catch (e: Exception) {
            Log.e(TAG, "Error destroying banner ad $zoneId: ${e.message}")
        }
    }

    override fun destroyNativeAd(zoneId: String) {
        try {
            Tapsell.destroyNativeAd(zoneId)
        } catch (e: Exception) {
            Log.e(TAG, "Error destroying native ad $zoneId: ${e.message}")
        }
    }
}
