package com.neopulsar.pic2pdf.core.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import javax.inject.Inject
import javax.inject.Singleton

// TODO: Replace with your real Rewarded Ad Unit ID before publishing
private const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

@Singleton
class RewardedAdManager @Inject constructor(
    private val context: Context
) {
    private var rewardedAd: RewardedAd? = null

    /**
     * Loads a new rewarded ad.
     */
    fun loadAd() {
        if (rewardedAd != null) return // Don't load if an ad is already loaded

        val adRequest = com.google.android.gms.ads.AdRequest.Builder().build()
        RewardedAd.load(context, REWARDED_AD_UNIT_ID, adRequest, object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewardedAd = ad
                Log.d("RewardedAd", "Ad was loaded.")
            }
            override fun onAdFailedToLoad(error: LoadAdError) {
                Log.e("RewardedAd", "Ad failed to load: ${error.message}")
                rewardedAd = null
            }
        })
    }

    /**
     * Shows the loaded ad to the user.
     * @param onRewardGranted A callback to be invoked if the user successfully earns the reward.
     */
    fun showAd(activity: Activity, onRewardGranted: () -> Unit) {
        if (rewardedAd == null) {
            Log.w("RewardedAd", "Ad is not ready to be shown.")
            // Optionally, load another ad here
            loadAd()
            return
        }

        rewardedAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                // Ad was dismissed. Pre-load the next one.
                rewardedAd = null
                loadAd()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.e("RewardedAd", "Ad failed to show: ${error.message}")
                rewardedAd = null
            }
        }

        rewardedAd?.show(activity) { rewardItem ->
            // User earned the reward.
            Log.d("RewardedAd", "User earned the reward: ${rewardItem.amount} ${rewardItem.type}")
            onRewardGranted()
        }
    }
}