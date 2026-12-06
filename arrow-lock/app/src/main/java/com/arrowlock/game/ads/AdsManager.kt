package com.arrowlock.game.ads

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Gathers ad consent with Google's User Messaging Platform (required in the EEA, UK and
 * Switzerland), then starts the Mobile Ads SDK. Banners are shown only once [canShowAds] is true.
 *
 * Create one per activity in onCreate and call [start].
 */
class AdsManager(private val activity: Activity) {
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)
    private val sdkStarted = AtomicBoolean(false)

    /** True once consent allows ads and the SDK is initialised. */
    var canShowAds by mutableStateOf(false)
        private set

    /** True when the user must be able to reopen the consent form (shown in Settings). */
    var privacyOptionsRequired by mutableStateOf(false)
        private set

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
                activity.runOnUiThread { canShowAds = true }
            }
        }.start()
    }
}
