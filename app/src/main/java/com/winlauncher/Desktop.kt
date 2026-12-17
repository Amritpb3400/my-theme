package com.winlauncher

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

fun loadApps(ctx: Context): List<AppInfo> {
    val pm = ctx.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, 0)
        .filter { it.activityInfo.packageName != ctx.packageName }
        .map {
            AppInfo(
                it.loadLabel(pm).toString(),
                it.activityInfo.packageName,
                it.loadIcon(pm).toBitmap(96, 96).asImageBitmap()
            )
        }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}

fun launchApp(ctx: Context, pkg: String) {
    val intent = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        // Freeform/desktop mode wale phones par ye window ki tarah khulega, baaki par full screen.
        val dm = ctx.resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels
        val opts = ActivityOptions.makeBasic()
            .setLaunchBounds(Rect(w / 8, h / 12, w * 7 / 8, h * 11 / 12))
        ctx.startActivity(intent, opts.toBundle())
    } catch (e: Exception) {
        try {
            ctx.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}

@Composable
fun DesktopScreen(resumeTick: Int) {
    val ctx = LocalContext.current
    val density = LocalDensity.current.density
    val cfg = LocalConfiguration.current
    val wm = remember { WinManager() }
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var refresh by remember { mutableIntStateOf(0) }
    var startOpen by remember { mutableStateOf(false) }
    var qsOpen by remember { mutableStateOf(false) }
    var ncOpen by remember { mutableStateOf(false) }
    var menuAt by remember { mutableStateOf<Offset?>(null) }
    var selected by remember { mutableStateOf("") }

    LaunchedEffect(resumeTick, refresh) {
        apps = withContext(Dispatchers.Default) { loadApps(ctx) }
    }

    val closeAll: () -> Unit = {
        startOpen = false
        qsOpen = false
        ncOpen = false
        menuAt = null
    }
    BackHandler(enabled = startOpen || qsOpen || ncOpen || menuAt != null) { closeAll() }

    val openPc: () -> Unit = { wm.open("pc", "This PC", "💻", density) }
    val openNotes: () -> Unit = { wm.open("notes", "Notepad", "📝", density) }
    val openSettings: () -> Unit = {
        wm.open("settings", "Settings", "⚙️", density, 600f, 290f)
    }
    val openSettingsAt: (Int) -> Unit = { page ->
        SettingsNav.page = page
        openSettings()
    }

    val deskItems = listOf(
        DeskItem("pc", "This PC", "💻", null, openPc),
        DeskItem("notes", "Notepad", "📝", null, openNotes),
        DeskItem("settings", "Settings", "⚙️", null, openSettings)
    ) + apps.map { a ->
        DeskItem("app:" + a.pkg, a.label, null, a.icon) { launchApp(ctx, a.pkg) }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout)
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Wallpaper
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawBehind { drawWallpaper(Cfg.wall) }
                )

                // Desktop icons (columns, left se right scroll)
                LazyHorizontalGrid(
                    rows = GridCells.Adaptive(88.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    selected = ""
                                    closeAll()
                                },
                                // Long press = PC ka right-click menu
                                onLongPress = { off ->
                                    startOpen = false
                                    qsOpen = false
                                    ncOpen = false
                                    menuAt = off
                                }
                            )
                        },
                    contentPadding = PaddingValues(6.dp)
                ) {
                    gridItems(deskItems, key = { it.id }) { item ->
                        DesktopIcon(item, selected == item.id) {
                            selected = item.id
                            closeAll()
                        }
                    }
                }

                // Windows
                wm.windows.sortedBy { it.z }.forEach { win ->
                    key(win.id) {
                        if (!win.minimized) {
                            WindowFrame(win, wm) { WindowContent(win, resumeTick) }
                        }
                    }
                }

                // Popup ke bahar tap = band
                if (startOpen || qsOpen || ncOpen || menuAt != null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) { detectTapGestures { closeAll() } }
                    )
                }

                if (startOpen) {
                    StartMenu(
                        apps = apps,
                        onPc = { closeAll(); openPc() },
                        onNotes = { closeAll(); openNotes() },
                        onSettings = { closeAll(); openSettings() },
                        onLock = { closeAll(); LockState.locked = true },
                        onApp = { closeAll(); launchApp(ctx, it) }
                    )
                }
                if (qsOpen) {
                    QuickSettings(resumeTick) { closeAll(); openSettings() }
                }
                if (ncOpen) {
                    NotificationCenter(resumeTick)
                }

                // Desktop right-click menu
                val m = menuAt
                if (m != null) {
                    val menuW = 210f * density
                    val menuH = 200f * density
                    val areaW = cfg.screenWidthDp * density
                    val areaH = (cfg.screenHeightDp - 48) * density
                    val x = m.x.coerceAtMost(areaW - menuW - 8f).coerceAtLeast(0f)
                    val y = m.y.coerceAtMost(areaH - menuH - 8f).coerceAtLeast(0f)
                    Column(
                        Modifier
                            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                            .width(210.dp)
                            .background(Color(0xF2202028), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF44444F), RoundedCornerShape(8.dp))
                            .pointerInput(Unit) { detectTapGestures { } }
                            .padding(6.dp)
                    ) {
                        MenuRow("🔄", null, "Refresh") { closeAll(); refresh++ }
                        MenuRow("🎨", null, "Personalization") { closeAll(); openSettingsAt(2) }
                        MenuRow("🖥️", null, "Display settings") {
                            closeAll()
                            openSys(ctx, Settings.ACTION_DISPLAY_SETTINGS)
                        }
                        MenuRow("🔒", null, "Lock") { closeAll(); LockState.locked = true }
                        MenuRow("⚙️", null, "Settings") { closeAll(); openSettings() }
                    }
                }

                // Naya notification (toast) neeche-right mein
                NotifToast()
            }
            Taskbar(
                wm = wm,
                startOpen = startOpen,
                qsOpen = qsOpen,
                ncOpen = ncOpen,
                onStart = {
                    val o = !startOpen
                    closeAll()
                    startOpen = o
                },
                onQs = {
                    val o = !qsOpen
                    closeAll()
                    qsOpen = o
                },
                onNc = {
                    val o = !ncOpen
                    closeAll()
                    ncOpen = o
                }
            )
        }

        // Lock screen sabse upar
        if (LockState.locked) {
            LockScreen()
        }
    }
}

@Composable
fun WindowContent(win: Win, resumeTick: Int) {
    when (win.kind) {
        "pc" -> FileExplorer(resumeTick)
        "notes" -> Notepad()
        "settings" -> SettingsApp(resumeTick)
    }
}

@Composable
fun DesktopIcon(item: DeskItem, selected: Boolean, onSelect: () -> Unit) {
    Column(
        Modifier
            .width(84.dp)
            .padding(2.dp)
            .background(
                if (selected) Color(0x553399FF) else Color.Transparent,
                RoundedCornerShape(6.dp)
            )
            .pointerInput(item.id) {
                detectTapGestures(
                    onTap = { onSelect() },
                    onDoubleTap = { item.open() }
                )
            }
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (item.icon != null) {
            Image(bitmap = item.icon, contentDescription = null, modifier = Modifier.size(44.dp))
        } else {
            Text(item.emoji ?: "", fontSize = 34.sp)
        }
        Text(
            item.label,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun BoxScope.StartMenu(
    apps: List<AppInfo>,
    onPc: () -> Unit,
    onNotes: () -> Unit,
    onSettings: () -> Unit,
    onLock: () -> Unit,
    onApp: (String) -> Unit
) {
    Column(
        Modifier
            .align(Alignment.BottomStart)
            .padding(6.dp)
            .width(300.dp)
            .height(330.dp)
            .background(Color(0xF2202028), RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFF44444F), RoundedCornerShape(10.dp))
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(8.dp)
    ) {
        MenuRow("💻", null, "This PC", onPc)
        MenuRow("📝", null, "Notepad", onNotes)
        MenuRow("⚙️", null, "Settings", onSettings)
        Box(
            Modifier
                .padding(vertical = 6.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF44444F))
        )
        Text("All apps", color = Color(0xFFAAAAB6), fontSize = 11.sp, modifier = Modifier.padding(4.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(apps, key = { it.pkg }) { a ->
                MenuRow(null, a.icon, a.label) { onApp(a.pkg) }
            }
        }
        Box(
            Modifier
                .padding(vertical = 6.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF44444F))
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(26.dp)
                    .background(Color(0xFF4F83FF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(Cfg.userName.take(1).uppercase(), color = Color.White, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                Cfg.userName,
                color = Color.White,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                "🔒 Lock",
                color = Color.White,
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable { onLock() }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun MenuRow(emoji: String?, icon: ImageBitmap?, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(28.dp))
        } else {
            Text(emoji ?: "", fontSize = 22.sp, modifier = Modifier.width(28.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(label, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
