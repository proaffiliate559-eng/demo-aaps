package com.arrowdrift.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.arrowdrift.game.game.GameViewModel
import com.arrowdrift.game.game.Screen
import com.arrowdrift.game.ui.screens.GameScreen
import com.arrowdrift.game.ui.screens.HomeScreen
import com.arrowdrift.game.ui.screens.LevelSelectScreen
import com.arrowdrift.game.ui.screens.ProfileScreen
import com.arrowdrift.game.ui.screens.SettingsHubScreen
import com.arrowdrift.game.ui.screens.GameSettingsScreen
import com.arrowdrift.game.ui.screens.HowToPlayScreen
import com.arrowdrift.game.ui.screens.PrivacyPolicyScreen
import com.arrowdrift.game.ui.screens.SplashScreen
import com.arrowdrift.game.audio.Sfx
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.arrowdrift.game.ui.theme.ArrowDriftTheme

class MainActivity : ComponentActivity() {

    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        // The animated splash runs once per cold start (not after rotation or process restore).
        val coldStart = savedInstanceState == null
        setContent {
            var showSplash by rememberSaveable { mutableStateOf(coldStart) }
            LaunchedEffect(showSplash) {
                // Light status-bar icons on the navy splash, dark icons on the white app.
                val bars = if (showSplash) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            ArrowDriftTheme {
                if (showSplash) {
                    SplashScreen(onUnlock = { vm.sound.play(Sfx.HINT) }, onFinished = { showSplash = false })
                    return@ArrowDriftTheme
                }
                AnimatedContent(
                    targetState = vm.screen,
                    transitionSpec = {
                        (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.97f)) togetherWith fadeOut(tween(180))
                    },
                    label = "screen",
                ) { screen ->
                    when (screen) {
                        Screen.HOME -> HomeScreen(vm)
                        Screen.PROFILE -> ProfileScreen(vm)
                        Screen.SETTINGS -> SettingsHubScreen(vm)
                        Screen.GAME_SETTINGS -> GameSettingsScreen(vm)
                        Screen.HOW_TO_PLAY -> HowToPlayScreen(vm)
                        Screen.PRIVACY -> PrivacyPolicyScreen(vm)
                        Screen.LEVELS -> LevelSelectScreen(vm)
                        Screen.GAME -> GameScreen(vm)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    override fun onPause() {
        vm.onPause()
        super.onPause()
    }
}
