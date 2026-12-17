package com.winlauncher

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.SystemClock
import androidx.core.content.ContextCompat

/**
 * Process ke saath chalne wala hissa: screen off/on dekhta hai taaki
 * Windows jaisi lock screen dikhayi ja sake.
 */
class WinApp : Application() {

    private var offAt = 0L

    override fun onCreate() {
        super.onCreate()
        Cfg.init(this)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> offAt = SystemClock.elapsedRealtime()

                    Intent.ACTION_SCREEN_ON -> {
                        val gone = SystemClock.elapsedRealtime() - offAt
                        if (Cfg.lockOn && offAt != 0L && gone >= LOCK_AFTER_MS) {
                            LockState.locked = true
                        }
                    }

                    Intent.ACTION_USER_PRESENT -> {
                        // Android ka apna unlock hone ke baad Windows lock screen par aa jao.
                        if (Cfg.lockOn && LockState.locked && !inCall(context)) {
                            try {
                                val i = Intent(context, MainActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                context.startActivity(i)
                            } catch (_: Exception) {
                                // Android background se activity kholne na de to lock screen
                                // tab dikhegi jab aap Home dabate ho.
                            }
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun inCall(ctx: Context): Boolean {
        return try {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.mode == AudioManager.MODE_IN_CALL || am.mode == AudioManager.MODE_IN_COMMUNICATION
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        /** Itni der screen off rahe to hi lock screen dikhegi (jaise PC sleep). */
        const val LOCK_AFTER_MS = 5000L
    }
}
