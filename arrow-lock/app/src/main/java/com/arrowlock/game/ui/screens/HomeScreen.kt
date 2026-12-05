package com.arrowlock.game.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowlock.game.ui.components.ArrowLockLogo
import com.arrowlock.game.ui.components.PillButton
import com.arrowlock.game.ui.theme.AL
import com.arrowlock.game.ui.theme.DmSans
import com.arrowlock.game.ui.theme.Sora

/** Home: logo, title, tagline and one big New Game button. There is no level list anywhere. */
@Composable
fun HomeScreen(level: Int, onNewGame: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ArrowLockLogo(Modifier.size(128.dp).shadow(22.dp, RoundedCornerShape(30.dp), ambientColor = AL.LogoNavy))
        Spacer(Modifier.height(22.dp))
        Text("Arrow Lock", fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 36.sp, color = AL.Ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "Tap an arrow to slide it out along its own path. Clear the board before your hearts run out.",
            Modifier.widthIn(max = 320.dp),
            fontFamily = DmSans, fontSize = 16.sp, lineHeight = 24.sp, color = AL.Muted, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(34.dp))
        PillButton("New Game", onNewGame, sub = "Level $level", big = true, tag = "newGame")
    }
}
