package com.winlauncher

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun Taskbar(
    wm: WinManager,
    startOpen: Boolean,
    qsOpen: Boolean,
    ncOpen: Boolean,
    onStart: () -> Unit,
    onQs: () -> Unit,
    onNc: () -> Unit
) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var bat by remember { mutableStateOf(batteryInfo(ctx)) }
    var net by remember { mutableStateOf(netStatus(ctx)) }
    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            now = System.currentTimeMillis()
            if (tick % 15 == 0) {
                bat = batteryInfo(ctx)
                net = netStatus(ctx)
            }
            tick++
            delay(1000)
        }
    }
    val timeF = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val dateF = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val count = NotifHub.items.size

    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(Color(0xE61C1C24)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(56.dp)
                .fillMaxHeight()
                .background(if (startOpen) Color(0x443399FF) else Color.Transparent)
                .clickable { onStart() },
            contentAlignment = Alignment.Center
        ) {
            Text("⊞", color = Color(0xFF4FC3F7), fontSize = 26.sp)
        }

        Row(
            Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            wm.windows.forEach { w ->
                val active = wm.focusedId == w.id && !w.minimized
                Box(
                    Modifier
                        .padding(horizontal = 2.dp, vertical = 5.dp)
                        .width(130.dp)
                        .fillMaxHeight()
                        .background(
                            if (active) Color(0x553399FF) else Color(0x22FFFFFF),
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { wm.toggleTask(w) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        w.icon + " " + w.title,
                        color = Color.White,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // System tray: network, volume, battery -> Quick settings
        Row(
            Modifier
                .fillMaxHeight()
                .background(if (qsOpen) Color(0x443399FF) else Color.Transparent)
                .clickable { onQs() }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val netIcon = when (net) {
                "Wi-Fi" -> "📶"
                "Offline" -> "✈️"
                else -> "📡"
            }
            Text(netIcon, fontSize = 14.sp)
            Spacer(Modifier.width(6.dp))
            Text("🔊", fontSize = 14.sp)
            Spacer(Modifier.width(6.dp))
            val batTxt = (if (bat.second) "⚡" else "🔋") + (if (bat.first >= 0) bat.first.toString() + "%" else "")
            Text(batTxt, color = Color.White, fontSize = 11.sp)
        }

        // Clock + bell -> Notification center
        Row(
            Modifier
                .fillMaxHeight()
                .background(if (ncOpen) Color(0x443399FF) else Color.Transparent)
                .clickable { onNc() }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Text(timeF.format(Date(now)), color = Color.White, fontSize = 11.sp)
                Text(dateF.format(Date(now)), color = Color.White, fontSize = 10.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                if (count > 0) "🔔 " + count else "🔔",
                color = Color.White,
                fontSize = 13.sp
            )
        }

        // Show desktop (taskbar ka sabse right wala patla hissa)
        Box(
            Modifier
                .width(10.dp)
                .fillMaxHeight()
                .background(Color(0x22FFFFFF))
                .clickable { wm.toggleDesktop() }
        )
    }
}

@Composable
private fun QTile(emoji: String, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .width(98.dp)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(width = 92.dp, height = 44.dp)
                .background(
                    if (active) Color(0xFF2D5BD0) else Color(0xFF3A3A44),
                    RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = 20.sp)
        }
        Text(
            label,
            color = Color(0xFFCCCCD6),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 3.dp, bottom = 6.dp)
        )
    }
}

fun openInternetPanel(ctx: Context) {
    try {
        ctx.startActivity(
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
        openSys(ctx, Settings.ACTION_WIFI_SETTINGS)
    }
}

/** Taskbar ke tray (wifi / volume / battery) se khulne wala Quick Settings panel. */
@Composable
fun BoxScope.QuickSettings(resumeTick: Int, onSettings: () -> Unit) {
    val ctx = LocalContext.current
    val net = remember(resumeTick) { netStatus(ctx) }
    val bat = remember(resumeTick) { batteryInfo(ctx) }
    val canWrite = remember(resumeTick) { canWriteSettings(ctx) }
    val maxV = remember { audioMgr(ctx).getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableFloatStateOf(audioMgr(ctx).getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    var bright by remember { mutableFloatStateOf(getBrightness(ctx).toFloat()) }

    Column(
        Modifier
            .align(Alignment.BottomEnd)
            .padding(6.dp)
            .width(318.dp)
            .fillMaxHeight()
            .background(Color(0xF2202028), RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFF44444F), RoundedCornerShape(10.dp))
            .pointerInput(Unit) { detectTapGestures { } }
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QTile("📶", net, net == "Wi-Fi") { openInternetPanel(ctx) }
            QTile("🔵", "Bluetooth", false) { openSys(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) }
            QTile("🔄", "Landscape", Cfg.forceLandscape) {
                val on = !Cfg.forceLandscape
                Cfg.updateForceLandscape(on)
                if (on && !OrientationService.canOverlay(ctx)) {
                    OrientationService.requestOverlayPermission(ctx)
                }
                OrientationService.sync(ctx)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QTile("🔔", "Pop-ups", Cfg.toastsOn) { Cfg.setToasts(!Cfg.toastsOn) }
            QTile("🔒", "Lock", false) { LockState.locked = true }
            QTile("⚙️", "Settings", false) { onSettings() }
        }

        Text("🔊  Volume", color = Color.White, fontSize = 12.sp)
        Slider(
            value = vol,
            onValueChange = {
                vol = it
                setMusicVolume(ctx, it.toInt())
            },
            valueRange = 0f..maxV.toFloat(),
            steps = (maxV - 1).coerceAtLeast(0)
        )

        Text("☀️  Brightness", color = Color.White, fontSize = 12.sp)
        if (canWrite) {
            Slider(
                value = bright,
                onValueChange = {
                    bright = it
                    setBrightness(ctx, it.toInt())
                },
                valueRange = 1f..255f
            )
        } else {
            Spacer(Modifier.height(4.dp))
            Text(
                "Brightness ke liye permission do",
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier
                    .background(Color(0xFF2D5BD0), RoundedCornerShape(4.dp))
                    .clickable { requestWriteSettings(ctx) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
            Spacer(Modifier.height(8.dp))
        }

        val batTxt = if (bat.first >= 0) {
            bat.first.toString() + "%" + (if (bat.second) "  (charging)" else "")
        } else {
            "Unknown"
        }
        Text("🔋  Battery  " + batTxt, color = Color(0xFFCCCCD6), fontSize = 12.sp)
    }
}
