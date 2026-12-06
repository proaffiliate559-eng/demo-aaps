package com.arrowlock.game

import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.arrowlock.game.ads.AdsManager
import com.arrowlock.game.ads.BannerAd
import com.arrowlock.game.audio.MusicPlayer
import com.arrowlock.game.audio.SoundManager
import com.arrowlock.game.data.ProgressRepository
import com.arrowlock.game.data.SharedPrefsStore
import com.arrowlock.game.game.AndroidHaptics
import com.arrowlock.game.game.GameViewModel
import com.arrowlock.game.game.NoRewardedAds
import com.arrowlock.game.ui.AppRoot

class MainActivity : ComponentActivity() {

    private val vm: GameViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repo = ProgressRepository(SharedPrefsStore(applicationContext))
                lateinit var model: GameViewModel
                val sound = SoundManager { model.settings.sound }
                model = GameViewModel(repo, sound, AndroidHaptics(applicationContext))
                return model as T
            }
        }
    }
    private val music = MusicPlayer()
    private var started = false

    /** Unit tests run the activity under Robolectric, where streaming audio and ads are not wanted. */
    private val underTest = Build.FINGERPRINT == "robolectric"
    private val musicAllowed = !underTest
    private var adsManager: AdsManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        vm.onMusicSetting = { on -> if (on && started && musicAllowed) music.start() else music.stop() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!vm.back()) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })
        val reduced = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        val ads: AdsManager? = if (underTest) null else AdsManager(this, BuildConfig.REWARDED_AD_UNIT_ID)
        adsManager = ads
        if (ads != null) vm.rewardedAds = ads
        val banner: @Composable () -> Unit = { BannerAd(BuildConfig.BANNER_AD_UNIT_ID) }
        setContent {
            val showAds = ads != null && ads.canShowAds
            val privacyChoices = ads != null && ads.privacyOptionsRequired
            AppRoot(
                vm,
                reducedMotion = reduced,
                banner = if (showAds) banner else null,
                onPrivacyChoices = if (privacyChoices && ads != null) ({ ads.showPrivacyOptions() }) else null,
            )
        }
        ads?.start()
    }

    override fun onStart() {
        super.onStart()
        started = true
        if (vm.settings.music && musicAllowed) music.start()
    }

    override fun onDestroy() {
        adsManager?.destroy()
        adsManager = null
        // The view model outlives this activity: do not leave it holding the old ads manager.
        vm.rewardedAds = NoRewardedAds
        super.onDestroy()
    }

    /** Music stops whenever the app goes to the background. */
    override fun onStop() {
        started = false
        music.stop()
        super.onStop()
    }
}
