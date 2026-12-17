package com.winlauncher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Windows jaisi lock screen. Sabse upar dikhti hai, neeche ka sab kuch block rehta hai. */
@Composable
fun LockScreen() {
    var stage by remember { mutableIntStateOf(0) }

    BackHandler { if (stage == 1) stage = 0 }

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawWallpaper(Cfg.wall) }
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        if (stage == 0) {
            LockFace { stage = 1 }
        } else {
            SignIn { stage = 0 }
        }
    }
}

@Composable
private fun LockFace(onOpen: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val timeFmt = remember { SimpleDateFormat("hh:mm", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()) }
    val latest = NotifHub.items.take(3)

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { onOpen() } }
            .pointerInput(Unit) {
                detectVerticalDragGestures(onVerticalDrag = { _, dy ->
                    if (dy < -8f) onOpen()
                })
            }
    ) {
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 48.dp, bottom = 48.dp)
        ) {
            Text(
                timeFmt.format(Date(now)),
                color = Color.White,
                fontSize = 84.sp,
                fontWeight = FontWeight.Light
            )
            Text(dateFmt.format(Date(now)), color = Color.White, fontSize = 22.sp)
        }

        if (latest.isNotEmpty()) {
            Column(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 32.dp, bottom = 48.dp)
                    .width(240.dp)
            ) {
                latest.forEach { n ->
                    Text(
                        n.app + (if (n.title.isNotEmpty()) ": " + n.title else ""),
                        color = Color(0xFFEEEEF4),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }

        Text(
            "Tap ya swipe up karke sign in karo",
            color = Color(0xCCFFFFFF),
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
        )
    }
}

@Composable
private fun SignIn(onBack: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var fails by remember { mutableIntStateOf(0) }
    var blockedUntil by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(500)
        }
    }
    val blockedLeft = ((blockedUntil - now) / 1000L).coerceAtLeast(0L)

    fun submit() {
        if (blockedLeft > 0L) return
        if (Cfg.checkPin(pin)) {
            LockState.locked = false
        } else {
            fails++
            pin = ""
            if (fails >= 5) {
                fails = 0
                blockedUntil = System.currentTimeMillis() + 30000L
                error = "Bahut galat attempts. Thodi der baad try karo."
            } else {
                error = "PIN galat hai. Dobara try karo."
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x88000000))
    ) {
        Text(
            "←",
            color = Color.White,
            fontSize = 22.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .clickable { onBack() }
                .padding(16.dp)
        )

        Row(
            Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.width(220.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(84.dp)
                        .background(Color(0xFF4F83FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        Cfg.userName.take(1).uppercase(),
                        color = Color.White,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Light
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(Cfg.userName, color = Color.White, fontSize = 22.sp)
                Spacer(Modifier.height(12.dp))

                if (Cfg.hasPin) {
                    Text(
                        if (pin.isEmpty()) "PIN" else "•".repeat(pin.length),
                        color = if (pin.isEmpty()) Color(0x99FFFFFF) else Color.White,
                        fontSize = 22.sp,
                        modifier = Modifier
                            .width(180.dp)
                            .background(Color(0x44FFFFFF), RoundedCornerShape(4.dp))
                            .padding(vertical = 8.dp),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    val msg = if (blockedLeft > 0L) "$error (" + blockedLeft + "s)" else error
                    Text(
                        msg,
                        color = Color(0xFFFFB4B4),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        minLines = 2,
                        maxLines = 2
                    )
                } else {
                    Text(
                        "Sign in",
                        color = Color.White,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .background(Color(0xFF2D5BD0), RoundedCornerShape(4.dp))
                            .clickable { LockState.locked = false }
                            .padding(horizontal = 40.dp, vertical = 10.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "PIN lagane ke liye Settings > Accounts",
                        color = Color(0xAAFFFFFF),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (Cfg.hasPin) {
                Spacer(Modifier.width(24.dp))
                val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "OK")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (r in 0 until 4) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (c in 0 until 3) {
                                val k = keys[r * 3 + c]
                                PinKey(k) {
                                    when (k) {
                                        "⌫" -> pin = pin.dropLast(1)
                                        "OK" -> submit()
                                        else -> if (pin.length < 12) pin += k
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKey(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 62.dp, height = 44.dp)
            .background(
                if (label == "OK") Color(0xFF2D5BD0) else Color(0x44FFFFFF),
                RoundedCornerShape(6.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 18.sp)
    }
}
