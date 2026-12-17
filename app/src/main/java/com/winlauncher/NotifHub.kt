package com.winlauncher

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** Ek notification (PC ke toast / Action Center ke liye). */
class WinNotif(
    val key: String,
    val pkg: String,
    val app: String,
    val title: String,
    val text: String,
    val time: Long,
    val icon: ImageBitmap?,
    val intent: PendingIntent?
)

/** Saare notifications yahan jama hote hain; UI isi ko dekhta hai. */
object NotifHub {
    val items = mutableStateListOf<WinNotif>()
    var toast by mutableStateOf<WinNotif?>(null)
    var toastTick by mutableIntStateOf(0)
    var service: NotifService? = null

    /** Launcher abhi screen par dikh raha hai ya nahi (MainActivity set karta hai). */
    var launcherVisible = false

    fun setAll(list: List<WinNotif>) {
        items.clear()
        items.addAll(list.sortedByDescending { it.time })
    }

    /**
     * Notification list mein jodta hai.
     * Return true = launcher dikh nahi raha, isliye dusre apps ke upar overlay toast dikhana chahiye.
     */
    fun add(n: WinNotif): Boolean {
        val old = items.firstOrNull { it.key == n.key }
        val same = old != null && old.title == n.title && old.text == n.text
        items.removeAll { it.key == n.key }
        items.add(0, n)
        if (!Cfg.toastsOn || same) return false
        if (launcherVisible) {
            toast = n
            toastTick++
            return false
        }
        return true
    }

    fun remove(key: String) {
        items.removeAll { it.key == key }
        if (toast?.key == key) toast = null
    }

    fun dismiss(n: WinNotif) {
        items.removeAll { it.key == n.key }
        if (toast?.key == n.key) toast = null
        try {
            service?.cancelNotification(n.key)
        } catch (_: Exception) {
        }
    }

    fun clearAll() {
        items.clear()
        toast = null
        try {
            service?.cancelAllNotifications()
        } catch (_: Exception) {
        }
    }

    /** Notification par click: us app mein khol do aur list se hata do. */
    fun open(n: WinNotif) {
        try {
            n.intent?.send()
        } catch (_: Exception) {
        }
        dismiss(n)
    }
}

class NotifService : NotificationListenerService() {

    private val main = Handler(Looper.getMainLooper())

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotifHub.service = this
        val current = try {
            activeNotifications?.mapNotNull { convert(it) } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        main.post { NotifHub.setAll(current) }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotifHub.service = null
        try {
            requestRebind(ComponentName(this, NotifService::class.java))
        } catch (_: Exception) {
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val s = sbn ?: return
        val w = convert(s) ?: return
        main.post {
            val needOverlay = NotifHub.add(w)
            if (needOverlay) ToastOverlay.show(applicationContext, w)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val s = sbn ?: return
        val key = s.key
        main.post { NotifHub.remove(key) }
    }

    private fun convert(sbn: StatusBarNotification): WinNotif? {
        if (sbn.packageName == packageName) return null
        if (sbn.isOngoing) return null
        val n = sbn.notification ?: return null
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null

        val ex = n.extras
        val title = ex?.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = (ex?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: ex?.getCharSequence(Notification.EXTRA_TEXT))?.toString() ?: ""
        if (title.isEmpty() && text.isEmpty()) return null

        val pm = packageManager
        val app = try {
            pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (_: Exception) {
            sbn.packageName
        }
        val icon = try {
            pm.getApplicationIcon(sbn.packageName).toBitmap(64, 64).asImageBitmap()
        } catch (_: Exception) {
            null
        }
        return WinNotif(sbn.key, sbn.packageName, app, title, text, sbn.postTime, icon, n.contentIntent)
    }
}
