package com.winlauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File

fun fmtSize(b: Long): String = when {
    b >= (1L shl 30) -> String.format("%.1f GB", b / 1073741824.0)
    b >= (1L shl 20) -> String.format("%.1f MB", b / 1048576.0)
    b >= 1024 -> String.format("%.0f KB", b / 1024.0)
    else -> "$b B"
}

fun fileEmoji(f: File): String {
    if (f.isDirectory) return "📁"
    return when (f.extension.lowercase()) {
        "jpg", "jpeg", "png", "webp", "gif" -> "🖼️"
        "mp4", "mkv", "3gp", "webm" -> "🎞️"
        "mp3", "m4a", "wav", "ogg", "flac" -> "🎵"
        "apk" -> "📦"
        "pdf" -> "📕"
        "zip", "rar", "7z" -> "🗜️"
        else -> "📄"
    }
}

fun openFile(ctx: Context, f: File) {
    try {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: "*/*"
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    } catch (_: Exception) {
    }
}

fun requestAllFilesAccess(ctx: Context) {
    try {
        ctx.startActivity(
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:" + ctx.packageName)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
        try {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }
}

@Composable
fun FileExplorer(resumeTick: Int) {
    val ctx = LocalContext.current
    val root = remember { Environment.getExternalStorageDirectory() }
    var path by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val hasAccess = remember(resumeTick) {
        Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()
    }
    val p = path
    val address = if (p == null) "This PC"
    else "This PC > Internal Storage" + p.removePrefix(root.path).replace("/", " > ")

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(Color(0xFF23232D))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "◀",
                color = Color.White,
                modifier = Modifier
                    .clickable {
                        val cur = path
                        path = when {
                            cur == null -> null
                            cur == root.path -> null
                            else -> File(cur).parent
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            Text(
                "⟳",
                color = Color.White,
                modifier = Modifier
                    .clickable { refresh++ }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            Text(
                address,
                color = Color(0xFFCCCCD6),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!hasAccess) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
            ) {
                Text(
                    "Files dikhane ke liye 'All files access' permission chahiye.",
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = { requestAllFilesAccess(ctx) }) { Text("Permission do") }
            }
        } else if (p == null) {
            ThisPcView(root) { path = it }
        } else {
            FolderView(p, refresh) { path = it }
        }
    }
}

@Composable
fun ThisPcView(root: File, onOpen: (String) -> Unit) {
    var sel by remember { mutableStateOf("") }
    val stat = remember { StatFs(root.path) }
    val total = stat.totalBytes
    val free = stat.availableBytes
    val usedFrac = if (total > 0) ((total - free).toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        Text("Devices and drives", color = Color(0xFFAAAAB6), fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .background(
                    if (sel == "drive") Color(0x443399FF) else Color.Transparent,
                    RoundedCornerShape(6.dp)
                )
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { sel = "drive" },
                        onDoubleTap = { onOpen(root.path) }
                    )
                }
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("💽", fontSize = 34.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Internal Storage", color = Color.White, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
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
                Spacer(Modifier.height(3.dp))
                Text(
                    fmtSize(free) + " free of " + fmtSize(total),
                    color = Color(0xFFAAAAB6),
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Folders", color = Color(0xFFAAAAB6), fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            listOf("Download", "DCIM", "Documents", "Pictures", "Music", "Movies").forEach { name ->
                Column(
                    Modifier
                        .width(84.dp)
                        .background(
                            if (sel == name) Color(0x443399FF) else Color.Transparent,
                            RoundedCornerShape(6.dp)
                        )
                        .pointerInput(name) {
                            detectTapGestures(
                                onTap = { sel = name },
                                onDoubleTap = { onOpen(File(root, name).path) }
                            )
                        }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("📁", fontSize = 30.sp)
                    Text(name, color = Color.White, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun FolderView(dir: String, refresh: Int, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    var sel by remember(dir) { mutableStateOf("") }
    val files = remember(dir, refresh) {
        File(dir).listFiles()
            ?.filter { !it.name.startsWith(".") }
            ?.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
            ?: emptyList()
    }
    if (files.isEmpty()) {
        Text(
            "Folder khali hai ya access nahi hai.",
            color = Color(0xFFAAAAB6),
            fontSize = 13.sp,
            modifier = Modifier.padding(16.dp)
        )
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            items(files, key = { it.path }) { f ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (sel == f.path) Color(0x443399FF) else Color.Transparent)
                        .pointerInput(f.path) {
                            detectTapGestures(
                                onTap = { sel = f.path },
                                onDoubleTap = {
                                    if (f.isDirectory) onOpen(f.path) else openFile(ctx, f)
                                }
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(fileEmoji(f), fontSize = 20.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        f.name,
                        color = Color.White,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (f.isFile) {
                        Text(fmtSize(f.length()), color = Color(0xFFAAAAB6), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun Notepad() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("win", Context.MODE_PRIVATE) }
    var text by remember { mutableStateOf(prefs.getString("note", "") ?: "") }
    BasicTextField(
        value = text,
        onValueChange = {
            text = it
            prefs.edit().putString("note", it).apply()
        },
        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
        cursorBrush = SolidColor(Color.White),
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
    )
}
