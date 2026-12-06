package com.arrowlock.game.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.arrowlock.game.game.RewardedAds
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Gathers ad consent with Google's User Messaging Platform (required in the EEA, UK and
 * Switzerland), then starts the Mobile Ads SDK. Banners are shown only once [canShowAds] is true.
 *
 * It also keeps one rewarded video ad loaded ([RewardedAds]) and loads the next after each show.
 *
 * Create one per activity in onCreate and call [start].
 */
class AdsManager(private val activity: Activity, private val rewardedUnitId: String) : RewardedAds {
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)
    private val sdkStarted = AtomicBoolean(false)

    /** True once consent allows ads and the SDK is initialised. */
    var canShowAds by mutableStateOf(false)
        private set

    /** True when the user must be able to reopen the consent form (shown in Settings). */
    var privacyOptionsRequired by mutableStateOf(false)
        private set

    override var isReady by mutableStateOf(false)
        private set

    private val main = Handler(Looper.getMainLooper())
    private var rewardedAd: RewardedAd? = null
    private var loadingRewarded = false
    private var destroyed = false

    fun start() {
        val params = ConsentRequestParameters.Builder().build()
        consent.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                    updatePrivacyOptions()
                    if (consent.canRequestAds()) startSdk()
                }
            },
            { _ -> if (consent.canRequestAds()) startSdk() },
        )
        // Consent given in an earlier session lets ads start without waiting for the update.
        if (consent.canRequestAds()) startSdk()
        updatePrivacyOptions()
    }

    /** Reopens the consent form so the user can change their choice. */
    fun showPrivacyOptions() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ -> updatePrivacyOptions() }
    }

    private fun updatePrivacyOptions() {
        privacyOptionsRequired =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun startSdk() {
        if (!sdkStarted.compareAndSet(false, true)) return
        Thread {
            MobileAds.initialize(activity.applicationContext) {
                activity.runOnUiThread {
                    canShowAds = true
                    loadRewarded()
                }
            }
        }.start()
    }

    /** Shows the loaded rewarded ad. [onReward] runs only if the player earns the reward. */
    override fun show(onReward: () -> Unit) {
        val ad = rewardedAd ?: return
        rewardedAd = null
        isReady = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = loadRewarded()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = loadRewarded()
        }
        ad.show(activity) { _ -> onReward() }
    }

    /** Call from the activity's onDestroy. */
    fun destroy() {
        destroyed = true
        main.removeCallbacksAndMessages(null)
        rewardedAd = null
        isReady = false
    }

    private fun loadRewarded() {
        if (destroyed || loadingRewarded || rewardedAd != null || !sdkStarted.get()) return
        loadingRewarded = true
        RewardedAd.load(activity, rewardedUnitId, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                loadingRewarded = false
                if (destroyed) return
                rewardedAd = ad
                isReady = true
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                loadingRewarded = false
                rewardedAd = null
                isReady = false
                // No fill or no network: try again in a minute.
                if (!destroyed) main.postDelayed({ loadRewarded() }, 60_000)
            }
        })
    }
}
