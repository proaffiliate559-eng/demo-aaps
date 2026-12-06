package com.arrowlock.game.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowlock.game.game.GameViewModel
import com.arrowlock.game.game.Screen
import com.arrowlock.game.ui.components.AlIcons
import com.arrowlock.game.ui.components.pressable
import com.arrowlock.game.ui.screens.DailyScreen
import com.arrowlock.game.ui.screens.GameScreen
import com.arrowlock.game.ui.screens.HomeScreen
import com.arrowlock.game.ui.screens.HowToPlayScreen
import com.arrowlock.game.ui.screens.PrivacyScreen
import com.arrowlock.game.ui.screens.ProfileScreen
import com.arrowlock.game.ui.screens.SettingsScreen
import com.arrowlock.game.ui.screens.SplashScreen
import com.arrowlock.game.ui.screens.WinScreen
import com.arrowlock.game.ui.theme.AL
import com.arrowlock.game.ui.theme.ArrowLockTheme
import com.arrowlock.game.ui.theme.DmSans
import com.arrowlock.game.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

private val TABBED = setOf(Screen.HOME, Screen.DAILY, Screen.PROFILE)

/** Screens with no banner: the splash and the win celebration. */
private val NO_BANNER = setOf(Screen.SPLASH, Screen.WIN)

/**
 * The whole app UI: one activity, screens switched by the view model, bottom tabs on Home/Daily/Profile.
 *
 * [banner] draws the ad banner (null = no ads, as in tests). It sits at the bottom of every
 * screen except the splash and win screens, above the tab bar where there is one.
 * [onPrivacyChoices] reopens the ad consent form; null hides that Settings row.
 */
@Composable
fun AppRoot(
    vm: GameViewModel,
    reducedMotion: Boolean = false,
    banner: (@Composable () -> Unit)? = null,
    onPrivacyChoices: (() -> Unit)? = null,
) {
    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        ArrowLockTheme {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                Column(Modifier.fillMaxSize()) {
                    val showBanner = banner != null && vm.screen !in NO_BANNER
                    val tabbed = vm.screen in TABBED
                    AnimatedContent(
                        targetState = vm.screen,
                        // The banner (or tab bar) below takes care of the navigation bar inset.
                        modifier = Modifier.weight(1f).then(
                            if (showBanner) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier,
                        ),
                        transitionSpec = {
                            val d = if (reducedMotion) 1 else 280
                            (fadeIn(tween(d)) + slideInVertically(tween(d)) { it / 60 }) togetherWith fadeOut(tween(if (reducedMotion) 1 else 120))
                        },
                        label = "screens",
                    ) { screen ->
                        ScreenContent(vm, screen, onPrivacyChoices)
                    }
                    if (showBanner && banner != null) {
                        Column(
                            Modifier.fillMaxWidth().background(Color.White).then(
                                if (tabbed) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                            ),
                        ) {
                            // A gap and a line keep the ad apart from the game's buttons.
                            Box(Modifier.fillMaxWidth().height(6.dp))
                            Box(Modifier.fillMaxWidth().height(1.dp).background(AL.Pale2))
                            Box(Modifier.testTag("banner")) { banner() }
                        }
                    }
                    if (tabbed) TabBar(vm.screen) { vm.go(it) }
                }
                Toast(vm)
            }
        }
    }
}

@Composable
private fun ScreenContent(vm: GameViewModel, screen: Screen, onPrivacyChoices: (() -> Unit)?) {
    val safe = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
    when (screen) {
        Screen.SPLASH -> SplashScreen(onUnlockSound = { vm.sound.unlock() }, onDone = vm::finishSplash)
        Screen.HOME -> Box(safe) { HomeScreen(vm.unlocked, vm::newGame) }
        Screen.DAILY -> Box(safe) { DailyScreen(vm) }
        Screen.PROFILE -> Box(safe) { ProfileScreen(vm.tier, vm.unlocked) { vm.go(Screen.SETTINGS) } }
        Screen.SETTINGS -> Box(safe) {
            SettingsScreen(
                settings = vm.settings,
                resetConfirm = vm.resetConfirm,
                onBack = { vm.go(Screen.PROFILE) },
                onSound = vm::setSound,
                onVibration = vm::setVibration,
                onMusic = vm::setMusic,
                onRequestReset = vm::requestReset,
                onCancelReset = vm::cancelReset,
                onConfirmReset = vm::confirmReset,
                onHowTo = { vm.go(Screen.HOW_TO) },
                onPrivacy = { vm.go(Screen.PRIVACY) },
                onPrivacyChoices = onPrivacyChoices,
            )
        }
        Screen.HOW_TO -> Box(safe) { HowToPlayScreen { vm.go(Screen.SETTINGS) } }
        Screen.PRIVACY -> Box(safe) { PrivacyScreen { vm.go(Screen.SETTINGS) } }
        Screen.GAME -> {
            val g = vm.game
            if (g != null) Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) { GameScreen(vm, g) }
        }
        Screen.WIN -> {
            val w = vm.win
            if (w != null) WinScreen(w, onStar = { vm.sound.star(it) }, onNext = vm::winNext, onMain = vm::winMain)
        }
    }
}

@Composable
private fun TabBar(active: Screen, onSelect: (Screen) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White).windowInsetsPadding(WindowInsets.navigationBars)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(AL.Pale2))
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            Tab(AlIcons.Home, "Home", active == Screen.HOME) { onSelect(Screen.HOME) }
            Tab(AlIcons.Calendar, "Daily", active == Screen.DAILY) { onSelect(Screen.DAILY) }
            Tab(AlIcons.User, "Profile", active == Screen.PROFILE) { onSelect(Screen.PROFILE) }
        }
    }
}

@Composable
private fun Tab(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val color = if (active) AL.Blue else AL.Muted
    Column(
        Modifier.widthIn(min = 80.dp).pressable(onClick, role = Role.Tab).testTag("tab_$label"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(56.dp, 30.dp).background(if (active) AL.TabPill else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        }
        Text(label, Modifier.padding(top = 3.dp), fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = color)
    }
}

@Composable
private fun Toast(vm: GameViewModel) {
    val msg = vm.toast
    val id = vm.toastId
    LaunchedEffect(id) {
        if (msg != null) {
            delay(2200)
            vm.clearToast(id)
        }
    }
    Box(Modifier.fillMaxSize().padding(bottom = 120.dp), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = msg != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            Text(
                msg ?: "",
                Modifier.padding(horizontal = 16.dp).background(AL.Ink, RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 11.dp).testTag("toast"),
                fontFamily = DmSans, fontSize = 14.sp, color = Color.White,
            )
        }
    }
}
