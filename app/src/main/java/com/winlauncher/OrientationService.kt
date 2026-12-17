package com.winlauncher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager

/**
 * Saare apps landscape mein: screen par 1 pixel ka invisible overlay lagta hai jiski
 * orientation "landscape" mangi gayi hai. Android top window ki orientation follow karta hai,
 * isliye neeche khule apps bhi landscape mein aa jaate hain.
 * "Display over other apps" permission chahiye.
 */
class OrientationService : Service() {

    private var overlay: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        goForeground()
        addOverlay()
        return START_STICKY
    }

    override fun onDestroy() {
        removeOverlay()
        super.onDestroy()
    }

    private fun goForeground() {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Win Launcher", NotificationManager.IMPORTANCE_MIN)
            )
            val n = Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_rotate)
                .setContentTitle("Landscape mode on")
                .setContentText("Saare apps landscape mein khulenge")
                .setOngoing(true)
                .build()
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, n)
            }
        } catch (_: Exception) {
            // Foreground na ban paye to bhi overlay lagane ki koshish karte hain.
        }
    }

    private fun addOverlay() {
        if (overlay != null) return
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        try {
            val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val v = View(this)
            val lp = WindowManager.LayoutParams(
                1,
                1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )
            lp.gravity = Gravity.TOP or Gravity.START
            lp.screenOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            wm.addView(v, lp)
            overlay = v
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun removeOverlay() {
        val v = overlay ?: return
        try {
            val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm.removeView(v)
        } catch (_: Exception) {
        }
        overlay = null
    }

    companion object {
        private const val CHANNEL = "win_orientation"
        private const val NOTIF_ID = 4711

        fun canOverlay(ctx: Context): Boolean =
            try {
                Settings.canDrawOverlays(ctx)
            } catch (_: Exception) {
                false
            }

        /** Setting ke hisaab se service on ya off kar do. */
        fun sync(ctx: Context) {
            try {
                val i = Intent(ctx, OrientationService::class.java)
                if (Cfg.forceLandscape && canOverlay(ctx)) {
                    ctx.startService(i)
                } else {
                    ctx.stopService(i)
                }
            } catch (_: Exception) {
            }
        }

        fun requestOverlayPermission(ctx: Context) {
            try {
                ctx.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + ctx.packageName)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
            }
        }
    }
}
