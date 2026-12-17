package com.winlauncher

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------- Chhote helper functions (Settings aur taskbar dono use karte hain) ----------

fun openSys(ctx: Context, action: String) {
    try {
        ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

/** (battery %, charging ho raha hai?) */
fun batteryInfo(ctx: Context): Pair<Int, Boolean> {
    val i = try {
        ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    } catch (_: Exception) {
        null
    }
    val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val st = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
    val charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
    return Pair(pct, charging)
}

fun netStatus(ctx: Context): String {
    return try {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
    } catch (_: Exception) {
        "Unknown"
    }
}

fun getBrightness(ctx: Context): Int =
    try {
        Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
    } catch (_: Exception) {
        128
    }

fun canWriteSettings(ctx: Context): Boolean =
    try {
        Settings.System.canWrite(ctx)
    } catch (_: Exception) {
        false
    }

fun setBrightness(ctx: Context, v: Int) {
    try {
        if (!Settings.System.canWrite(ctx)) return
        Settings.System.putInt(
            ctx.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        )
        Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, v.coerceIn(1, 255))
    } catch (_: Exception) {
    }
}

fun requestWriteSettings(ctx: Context) {
    try {
        ctx.startActivity(
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
    }
}

fun audioMgr(ctx: Context): AudioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

fun setMusicVolume(ctx: Context, v: Int) {
    try {
        audioMgr(ctx).setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
    } catch (_: Exception) {
    }
}

// ---------- Settings window ----------

@Composable
fun SCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .background(Color(0xFF23232D), RoundedCornerShape(6.dp))
            .padding(12.dp),
        content = content
    )
}

@Composable
fun STitle(text: String) {
    Text(
        text,
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
fun SBtn(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = Color.White,
        fontSize = 12.sp,
        modifier = Modifier
            .background(Color(0xFF2D5BD0), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
fun SRow(title: String, sub: String? = null, trailing: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp)
            if (sub != null) {
                Text(sub, color = Color(0xFFAAAAB6), fontSize = 11.sp)
            }
        }
        Spacer(Modifier.width(8.dp))
        trailing()
    }
}

@Composable
fun SNote(text: String, warn: Boolean = false) {
    Text(
        text,
        color = if (warn) Color(0xFFE0B040) else Color(0xFFAAAAB6),
        fontSize = 11.sp,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

/** Settings window kis page par khule (desktop right-click se Personalization ke liye). */
object SettingsNav {
    var page by mutableIntStateOf(0)
}

@Composable
fun SettingsApp(resumeTick: Int) {
    val page = SettingsNav.page
    val pages = listOf(
        "🖥️  System",
        "📶  Network & devices",
        "🎨  Personalization",
        "🔔  Notifications",
        "👤  Accounts",
        "📱  Apps & display",
        "ℹ️  About"
    )

    Row(Modifier.fillMaxWidth().fillMaxHeight()) {
        Column(
            Modifier
                .width(165.dp)
                .fillMaxHeight()
                .background(Color(0xFF1B1B23))
                .verticalScroll(rememberScrollState())
                .padding(6.dp)
        ) {
            Row(
                Modifier.padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .background(Color(0xFF4F83FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(Cfg.userName.take(1).uppercase(), color = Color.White, fontSize = 16.sp)
                }
                Spacer(Modifier.width(8.dp))
                Text(Cfg.userName, color = Color.White, fontSize = 13.sp, maxLines = 1)
            }
            Spacer(Modifier.height(6.dp))
            pages.forEachIndexed { i, label ->
                Text(
                    label,
                    color = Color.White,
                    fontSize = 13.sp,
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .background(
                            if (page == i) Color(0x553399FF) else Color.Transparent,
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { SettingsNav.page = i }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            when (page) {
                0 -> SystemPage(resumeTick)
                1 -> NetworkPage()
                2 -> PersonalizationPage()
                3 -> NotificationsPage(resumeTick)
                4 -> AccountsPage()
                5 -> AppsPage(resumeTick)
                else -> AboutPage()
            }
        }
    }
}

@Composable
fun SystemPage(resumeTick: Int) {
    val ctx = LocalContext.current
    STitle("System")

    // Brightness
    val canWrite = remember(resumeTick) { canWriteSettings(ctx) }
    var bright by remember { mutableFloatStateOf(getBrightness(ctx).toFloat()) }
    SCard {
        Text("☀️  Brightness", color = Color.White, fontSize = 13.sp)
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
            SNote("Brightness badalne ke liye 'Modify system settings' permission chahiye.", warn = true)
            SBtn("Permission do") { requestWriteSettings(ctx) }
        }
    }

    // Volume
    val maxV = remember { audioMgr(ctx).getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableFloatStateOf(audioMgr(ctx).getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    SCard {
        Text("🔊  Volume", color = Color.White, fontSize = 13.sp)
        Slider(
            value = vol,
            onValueChange = {
                vol = it
                setMusicVolume(ctx, it.toInt())
            },
            valueRange = 0f..maxV.toFloat(),
            steps = (maxV - 1).coerceAtLeast(0)
        )
    }

    // Battery
    val bat = remember(resumeTick) { batteryInfo(ctx) }
    SCard {
        val txt = if (bat.first >= 0) {
            bat.first.toString() + "%" + (if (bat.second) "  (charging)" else "")
        } else {
            "Unknown"
        }
        SRow("🔋  Battery", txt) {
            SBtn("Battery saver") { openSys(ctx, Settings.ACTION_BATTERY_SAVER_SETTINGS) }
        }
    }

    // Storage
    val root = remember { Environment.getExternalStorageDirectory() }
    val stat = remember { StatFs(root.path) }
    val total = stat.totalBytes
    val free = stat.availableBytes
    val usedFrac = if (total > 0) ((total - free).toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    SCard {
        Text("💽  Storage", color = Color.White, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(Color(0xFF3A3A44))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(usedFrac)
                    .fillMaxHeight()
                    .background(Color(0xFF4F83FF))
            )
        }
        SNote(fmtSize(free) + " free of " + fmtSize(total))
    }
}

@Composable
fun NetworkPage() {
    val ctx = LocalContext.current
    STitle("Network & devices")
    SCard {
        SRow("📶  Internet", netStatus(ctx)) {
            SBtn("Open") { openSys(ctx, Settings.ACTION_WIFI_SETTINGS) }
        }
        SRow("🔵  Bluetooth", "Devices connect / pair karo") {
            SBtn("Open") { openSys(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) }
        }
        SRow("🖥️  Display", "Font size, screen timeout") {
            SBtn("Open") { openSys(ctx, Settings.ACTION_DISPLAY_SETTINGS) }
        }
        SRow("🔈  Sound", "Ringtone, vibration") {
            SBtn("Open") { openSys(ctx, Settings.ACTION_SOUND_SETTINGS) }
        }
    }
    SNote("Wi-Fi aur Bluetooth on/off Android kisi app ko seedha karne nahi deta, isliye ye buttons Android ki asli setting kholte hain.")
}

@Composable
fun PersonalizationPage() {
    STitle("Personalization")
    SCard {
        Text("Background", color = Color.White, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        WALLS.indices.toList().chunked(3).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                row.forEach { i ->
                    val sel = Cfg.wall == i
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .size(width = 104.dp, height = 62.dp)
                                .background(Brush.linearGradient(WALLS[i]), RoundedCornerShape(6.dp))
                                .border(
                                    if (sel) 2.dp else 1.dp,
                                    if (sel) Color(0xFF4F83FF) else Color(0xFF55555F),
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { Cfg.updateWall(i) }
                        )
                        Text(WALL_NAMES[i], color = Color(0xFFAAAAB6), fontSize = 11.sp)
                    }
                }
            }
        }
    }
    SNote("Desktop par khali jagah long press karke bhi Personalization khol sakte ho.")
}
