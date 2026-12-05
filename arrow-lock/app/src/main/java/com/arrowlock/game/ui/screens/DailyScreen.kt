package com.arrowlock.game.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arrowlock.game.game.GameViewModel
import com.arrowlock.game.ui.components.AlIcons
import com.arrowlock.game.ui.components.GoldCoin
import com.arrowlock.game.ui.components.PillButton
import com.arrowlock.game.ui.components.Trophy
import com.arrowlock.game.ui.components.pressable
import com.arrowlock.game.ui.theme.AL
import com.arrowlock.game.ui.theme.DmSans
import com.arrowlock.game.ui.theme.Sora

/** Daily Challenges: banner with trophy, month switcher, calendar and Play button. */
@Composable
fun DailyScreen(vm: GameViewModel) {
    val month = vm.viewMonth
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Banner(
            canPrev = vm.monthOffset > -11, canNext = vm.monthOffset < 0,
            onPrev = vm::prevMonth, onNext = vm::nextMonth,
        )
        Row(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                GameViewModel.monthTitle(month), Modifier.weight(1f).testTag("monthTitle"),
                fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = AL.Ink,
            )
            Row(
                Modifier.background(Color(0xFFFFF7E3), CircleShape).padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GoldCoin()
                Spacer(Modifier.width(6.dp))
                Text(
                    "${vm.monthDoneCount()}/${month.lengthOfMonth()}", Modifier.testTag("doneCount"),
                    fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AL.Ink,
                )
            }
        }
        // calendar
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth()) {
                for (h in listOf("S", "M", "T", "W", "T", "F", "S")) {
                    Text(
                        h, Modifier.weight(1f).padding(vertical = 6.dp), textAlign = TextAlign.Center,
                        fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AL.Muted,
                    )
                }
            }
            val lead = month.atDay(1).dayOfWeek.value % 7 // Sunday first
            val days = month.lengthOfMonth()
            val cells = lead + days
            val realToday = vm.todayDate()
            for (row in 0 until (cells + 6) / 7) {
                Row(Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val idx = row * 7 + col
                        val day = idx - lead + 1
                        Box(Modifier.weight(1f).aspectRatio(1.05f), contentAlignment = Alignment.Center) {
                            if (day in 1..days) {
                                val date = month.atDay(day)
                                DayCell(
                                    day = day,
                                    isToday = date == realToday,
                                    selected = date == vm.selectedDate,
                                    future = date.isAfter(realToday),
                                    done = vm.dailyDone.containsKey(date.toString()),
                                    onClick = { vm.selectDate(date) },
                                )
                            }
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 22.dp), contentAlignment = Alignment.Center) {
            val done = vm.dailyDone.containsKey(vm.selectedDate.toString())
            PillButton(if (done) "Play Again" else "Play", vm::playDaily, tag = "dailyPlay")
        }
    }
}

@Composable
private fun DayCell(day: Int, isToday: Boolean, selected: Boolean, future: Boolean, done: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(42.dp)
            .then(if (selected) Modifier.shadow(6.dp, CircleShape, spotColor = AL.Blue) else Modifier)
            .clip(CircleShape)
            .background(if (selected) AL.Blue else Color.Transparent)
            .clickable(enabled = !future, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Day $day" }
            .testTag("day_$day"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$day", fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
            color = when {
                selected -> Color.White
                future -> Color(0xFFC9D0DC)
                isToday -> AL.Blue
                else -> AL.Ink
            },
        )
        if (done) {
            Box(
                Modifier.align(Alignment.BottomCenter).offset(y = (-4).dp).size(6.dp)
                    .background(if (selected) Color(0xFFFFE08A) else AL.Gold, CircleShape),
            )
        }
    }
}

@Composable
private fun Banner(canPrev: Boolean, canNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    Box(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .fillMaxWidth()
            .height(178.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(AL.Sky, AL.Blue, AL.Deep), Offset.Zero, Offset(900f, 700f))),
    ) {
        // soft white bokeh circles
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 360f
            val white = Color.White.copy(alpha = 0.16f)
            drawCircle(white, 45 * u, Offset(25 * u, 115 * u))
            drawCircle(white.copy(alpha = 0.10f), 23 * u, Offset(93 * u, 39 * u))
            drawCircle(white, 60 * u, Offset(size.width + 26 * u, 30 * u))
            drawCircle(white, 15 * u, Offset(size.width - 85 * u, size.height - 33 * u))
            drawCircle(white, 8 * u, Offset(128 * u, size.height - 30 * u))
        }
        Text(
            "Daily Challenges", Modifier.padding(start = 20.dp, top = 16.dp),
            fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Color.White,
        )
        Trophy(Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).size(120.dp, 124.dp))
        NavCircle(AlIcons.ChevronLeft, "Previous month", canPrev, onPrev, Modifier.align(Alignment.CenterStart).padding(start = 12.dp))
        NavCircle(AlIcons.ChevronRight, "Next month", canNext, onNext, Modifier.align(Alignment.CenterEnd).padding(end = 12.dp))
    }
}

@Composable
private fun NavCircle(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .size(38.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .background(Color.White.copy(alpha = 0.22f), CircleShape)
            .pressable(onClick, enabled)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}
