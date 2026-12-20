package com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad

import android.content.Context
import android.widget.Toast
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager

/**
 * Reusable helper function to load and show a Tapsell Rewarded Ad for unlocking premium features
 * (such as downloading songs or audio effects).
 * If the user is premium ([AdManager.isAdFree]), [onRewardUnlocked] is triggered instantly without showing an ad.
 */
fun showRewardedAdToUnlockFeature(
    context: Context,
    adManager: AdManager,
    zoneId: String = "6afc5041728e2256843b0be5",
    featureName: String = "Song Download",
    onRewardUnlocked: () -> Unit,
    onAdDismissOrError: () -> Unit = {}
) {
    val activity = context.findActivity()
    if (activity == null) {
        Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_activity_unavailable), Toast.LENGTH_SHORT).show()
        onAdDismissOrError()
        return
    }

    if (adManager.isAdFree.value) {
        onRewardUnlocked()
        return
    }

    Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_loading_rewarded_ad, featureName), Toast.LENGTH_SHORT).show()

    adManager.requestRewardedAd(
        zoneId = zoneId,
        activityContext = activity,
        onSuccess = { adId ->
            if (adId == "PREMIUM_BYPASS_AD_ID") {
                onRewardUnlocked()
                return@requestRewardedAd
            }

            var rewardEarned = false

            adManager.showRewardedAd(
                adId = adId,
                activityContext = activity,
                onRewarded = {
                    rewardEarned = true
                    Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_feature_unlocked, featureName), Toast.LENGTH_SHORT).show()
                    onRewardUnlocked()
                },
                onError = { error ->
                    if (!rewardEarned) {
                        Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_failed_to_show_ad, error), Toast.LENGTH_SHORT).show()
                        onAdDismissOrError()
                    }
                },
                onClosed = {
                    if (!rewardEarned) {
                        onAdDismissOrError()
                    }
                }
            )
        },
        onFailure = { error ->
            Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.toast_could_not_load_ad, error), Toast.LENGTH_SHORT).show()
            onAdDismissOrError()
        }
    )
}
