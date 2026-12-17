package com.winlauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun fmtClock(t: Long): String = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(t))

/** Kya launcher ko "Notification access" mil chuka hai? */
fun notifAccessOn(ctx: Context): Boolean =
    try {
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    } catch (_: Exception) {
        false
    }

fun openNotifAccessSettings(ctx: Context) {
    try {
        ctx.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
    }
}

/** Android 13+ par sideload APK ke liye "Allow restricted settings" yahin se milta hai. */
fun openAppInfo(ctx: Context) {
    try {
        ctx.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: Exception) {
    }
}

@Composable
fun NotifCard(n: WinNotif, onOpen: () -> Unit, onClose: () -> Unit) {
    Row(
        Modifier
            .width(320.dp)
            .background(Color(0xF2262630), RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFF44444F), RoundedCornerShape(8.dp))
            .clickable { onOpen() }
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (n.icon != null) {
            Image(bitmap = n.icon, contentDescription = null, modifier = Modifier.size(22.dp))
        } else {
            Text("🔔", fontSize = 18.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                n.app + "  •  " + fmtClock(n.time),
                color = Color(0xFFAAAAB6),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (n.title.isNotEmpty()) {
                Text(
                    n.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (n.text.isNotEmpty()) {
                Text(
                    n.text,
                    color = Color(0xFFD0D0DA),
                    fontSize = 12.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            "✕",
            color = Color(0xFFAAAAB6),
            fontSize = 14.sp,
            modifier = Modifier
                .clickable { onClose() }
                .padding(start = 8.dp, bottom = 8.dp)
        )
    }
}

/** Naya notification neeche-right mein toast ki tarah 5 second ke liye. */
@Composable
fun BoxScope.NotifToast() {
    val n = NotifHub.toast
    LaunchedEffect(NotifHub.toastTick) {
        if (NotifHub.toast != null) {
            delay(5000)
            NotifHub.toast = null
        }
    }
    if (n != null && !LockState.locked) {
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        ) {
            NotifCard(n, onOpen = { NotifHub.open(n) }, onClose = { NotifHub.toast = null })
        }
    }
}

/** Taskbar ke bell / clock se khulne wala Action Center. */
@Composable
fun BoxScope.NotificationCenter(resumeTick: Int) {
    val ctx = LocalContext.current
    val list = NotifHub.items.toList()
    val accessOn = androidx.compose.runtime.remember(resumeTick) { notifAccessOn(ctx) }
    val dateText = androidx.compose.runtime.remember {
        SimpleDateFormat("EEEE, dd MMMM", Locale.getDefault()).format(Date())
    }

    Column(
        Modifier
            .align(Alignment.BottomEnd)
            .padding(6.dp)
            .width(350.dp)
            .fillMaxHeight()
            .background(Color(0xF2202028), RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFF44444F), RoundedCornerShape(10.dp))
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Notifications",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (list.isNotEmpty()) {
                Text(
                    "Clear all",
                    color = Color(0xFF4FC3F7),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clickable { NotifHub.clearAll() }
                        .padding(6.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (list.isEmpty()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
            ) {
                Text("🔔", fontSize = 30.sp)
                Spacer(Modifier.height(6.dp))
                Text("No new notifications", color = Color(0xFFAAAAB6), fontSize = 13.sp)
                if (!accessOn) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Notification access band hai. PC jaise notifications ke liye Settings > Notifications kholo.",
                        color = Color(0xFFE0B040),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Access do",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .background(Color(0xFF2D5BD0), RoundedCornerShape(4.dp))
                            .clickable { openNotifAccessSettings(ctx) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(list, key = { it.key }) { n ->
                    Box(Modifier.padding(bottom = 6.dp)) {
                        NotifCard(n, onOpen = { NotifHub.open(n) }, onClose = { NotifHub.dismiss(n) })
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(dateText, color = Color(0xFFAAAAB6), fontSize = 11.sp)
    }
}
