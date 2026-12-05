package com.arrowlock.game

import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.arrowlock.game.audio.MusicPlayer
import com.arrowlock.game.audio.SoundManager
import com.arrowlock.game.data.ProgressRepository
import com.arrowlock.game.data.SharedPrefsStore
import com.arrowlock.game.game.AndroidHaptics
import com.arrowlock.game.game.GameViewModel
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

    /** Unit tests run the activity under Robolectric, where streaming audio is not wanted. */
    private val musicAllowed = Build.FINGERPRINT != "robolectric"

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
        setContent { AppRoot(vm, reducedMotion = reduced) }
    }

    override fun onStart() {
        super.onStart()
        started = true
        if (vm.settings.music && musicAllowed) music.start()
    }

    /** Music stops whenever the app goes to the background. */
    override fun onStop() {
        started = false
        music.stop()
        super.onStop()
    }
}
