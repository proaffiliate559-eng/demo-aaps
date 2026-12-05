package com.arrowlock.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowlock.game.core.Tier
import com.arrowlock.game.ui.components.AlIcons
import com.arrowlock.game.ui.components.NavRow
import com.arrowlock.game.ui.theme.AL
import com.arrowlock.game.ui.theme.DmSans
import com.arrowlock.game.ui.theme.Sora

/** Profile: avatar, "Player", tier and unlocked level, and one Settings row. */
@Composable
fun ProfileScreen(tier: Tier, unlocked: Int, onSettings: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth().padding(top = 36.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(92.dp).shadow(14.dp, CircleShape, spotColor = AL.Blue)
                    .background(Brush.linearGradient(listOf(AL.Sky, AL.Blue)), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AlIcons.Person, contentDescription = "Avatar", tint = Color.White, modifier = Modifier.size(50.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("Player", fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = AL.Ink)
            Spacer(Modifier.height(4.dp))
            Text("${tier.label} tier · Level $unlocked unlocked", fontFamily = DmSans, fontSize = 15.sp, color = AL.Muted)
        }
        NavRow(AlIcons.Gear, "Settings", onSettings)
    }
}
