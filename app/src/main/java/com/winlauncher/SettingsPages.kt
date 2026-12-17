package com.winlauncher

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SField(value: String, onChange: (String) -> Unit, hint: String, secret: Boolean = false) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF15151B), RoundedCornerShape(4.dp))
            .border(1.dp, Color(0xFF55555F), RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        if (value.isEmpty()) {
            Text(hint, color = Color(0xFF777784), fontSize = 13.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
            cursorBrush = SolidColor(Color.White),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (secret) KeyboardType.NumberPassword else KeyboardType.Text
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun NotificationsPage(resumeTick: Int) {
    val ctx = LocalContext.current
    val on = remember(resumeTick) { notifAccessOn(ctx) }
    val canOv = remember(resumeTick) { OrientationService.canOverlay(ctx) }
    STitle("Notifications")
    SCard {
        SRow(
            "Notification access",
            if (on) "On: notifications PC jaise dikhenge" else "Off: abhi PC-style notifications nahi aayenge"
        ) {
            SBtn(if (on) "Manage" else "Turn on") { openNotifAccessSettings(ctx) }
        }
        if (!on) {
            SNote(
                "Agar toggle grey ho ya 'Restricted setting' likha aaye: App info kholo, upar-right ka ⋮ dabao, " +
                    "'Allow restricted settings' chuno, phir wapas aakar access on karo.",
                warn = true
            )
            SBtn("Open App info") { openAppInfo(ctx) }
        }
    }
    SCard {
        SRow("Pop-up toast", "Naya notification neeche-right corner mein dikhao") {
            Switch(checked = Cfg.toastsOn, onCheckedChange = { Cfg.setToasts(it) })
        }
        SRow(
            "Dusre apps ke upar bhi dikhao",
            if (canOv) "Allowed: WhatsApp/Chrome mein bhi toast aayega" else "'Display over other apps' permission chahiye"
        ) {
            if (!canOv) {
                SBtn("Allow") { OrientationService.requestOverlayPermission(ctx) }
            }
        }
        SRow("Test", "Ek demo notification bhejo") {
            SBtn("Send test") {
                val t = System.currentTimeMillis()
                NotifHub.add(
                    WinNotif(
                        "test-" + t,
                        ctx.packageName,
                        "Win Launcher",
                        "Test notification",
                        "Ye PC jaisa notification hai. Click karo ya ✕ dabao.",
                        t,
                        null,
                        null
                    )
                )
            }
        }
    }
    SNote("Notification center kholne ke liye taskbar mein neeche-right ka 🔔 ya clock dabao.")
}

@Composable
fun AccountsPage() {
    var name by remember { mutableStateOf(Cfg.userName) }
    var pin by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }

    STitle("Accounts")
    SCard {
        Text("Your name", color = Color.White, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        SField(name, { name = it; Cfg.updateUserName(it) }, "User")
    }
    SCard {
        SRow("Windows lock screen", "Screen off ke baad lock screen aur sign-in dikhao") {
            Switch(checked = Cfg.lockOn, onCheckedChange = { Cfg.updateLockOn(it) })
        }
        SNote("Android ka apna lock (PIN / fingerprint) alag se chalta rahega. Ye uske upar ek extra Windows-style layer hai.")
        SRow("Lock now", "Abhi lock screen dikhao") {
            SBtn("Lock") { LockState.locked = true }
        }
    }
    SCard {
        Text(
            if (Cfg.hasPin) "Sign-in PIN: set hai" else "Sign-in PIN: set nahi hai (sirf click se sign in hoga)",
            color = Color.White,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(6.dp))
        SField(pin, { pin = it.filter { c -> c.isDigit() }.take(12) }, "Naya PIN (kam se kam 4 digit)", secret = true)
        Spacer(Modifier.height(8.dp))
        Row {
            SBtn("Set PIN") {
                if (pin.length >= 4) {
                    Cfg.setPin(pin)
                    pin = ""
                    msg = "PIN set ho gaya."
                } else {
                    msg = "PIN kam se kam 4 digit ka hona chahiye."
                }
            }
            if (Cfg.hasPin) {
                Spacer(Modifier.width(8.dp))
                SBtn("Remove PIN") {
                    Cfg.clearPin()
                    msg = "PIN hata diya."
                }
            }
        }
        if (msg.isNotEmpty()) {
            SNote(msg)
        }
    }
}

@Composable
fun AppsPage(resumeTick: Int) {
    val ctx = LocalContext.current
    val canOv = remember(resumeTick) { OrientationService.canOverlay(ctx) }

    STitle("Apps & display")
    SCard {
        SRow("Saare apps landscape mein", "Dusre apps bhi landscape mein khulenge") {
            Switch(
                checked = Cfg.forceLandscape,
                onCheckedChange = { on ->
                    Cfg.updateForceLandscape(on)
                    if (on && !OrientationService.canOverlay(ctx)) {
                        OrientationService.requestOverlayPermission(ctx)
                    }
                    OrientationService.sync(ctx)
                }
            )
        }
        SRow(
            "Display over other apps",
            if (canOv) "Allowed" else "Not allowed: landscape ke liye zaroori"
        ) {
            if (!canOv) {
                SBtn("Allow") { OrientationService.requestOverlayPermission(ctx) }
            }
        }
        SNote(
            "Ye trick sab phones par ek jaisi nahi chalti. Camera, banking ya call apps landscape mein cramped dikh sakte hain. " +
                "Koi app theek na khule to ye switch off kar do.",
            warn = true
        )
    }
    SCard {
        SRow("Default home app", "Win Launcher ko Home banao") {
            SBtn("Choose") { openSys(ctx, Settings.ACTION_HOME_SETTINGS) }
        }
    }
    SNote(
        "Dusre apps ko chhoti floating window mein kholne ke liye: Developer options > 'Enable freeform windows' on karo " +
            "aur phone restart karo."
    )
}

@Composable
fun AboutPage() {
    val ctx = LocalContext.current
    STitle("About")
    SCard {
        SRow("Device", Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + Build.MODEL) { }
        SRow("Android", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")") { }
        SRow("Win Launcher", "Version 2.0") { }
    }
    SCard {
        SRow("Android ki asli Settings", "Baaki saari settings ke liye") {
            SBtn("Open") { openSys(ctx, Settings.ACTION_SETTINGS) }
        }
    }
}
