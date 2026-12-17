package com.winlauncher

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.MessageDigest
import java.util.UUID

/** Launcher ki saari settings ek jagah. Compose state hai, isliye UI apne aap update hota hai. */
object Cfg {
    private var sp: SharedPreferences? = null
    private var salt: String = ""
    private var pinHash: String = ""

    var wall by mutableIntStateOf(0)
    var forceLandscape by mutableStateOf(false)
    var toastsOn by mutableStateOf(true)
    var lockOn by mutableStateOf(false)
    var hasPin by mutableStateOf(false)
    var userName by mutableStateOf("User")

    fun init(ctx: Context) {
        if (sp != null) return
        val p = ctx.applicationContext.getSharedPreferences("win", Context.MODE_PRIVATE)
        sp = p
        wall = p.getInt("wall", 0)
        forceLandscape = p.getBoolean("force_landscape", false)
        toastsOn = p.getBoolean("toasts_on", true)
        lockOn = p.getBoolean("lock_on", true)
        userName = p.getString("user_name", "User") ?: "User"
        salt = p.getString("pin_salt", "") ?: ""
        pinHash = p.getString("pin_hash", "") ?: ""
        hasPin = pinHash.isNotEmpty()
        // Phone restart / app restart ke baad lock screen dikhe.
        if (lockOn) LockState.locked = true
    }

    fun updateWall(v: Int) {
        wall = v
        sp?.edit()?.putInt("wall", v)?.apply()
    }

    fun updateForceLandscape(v: Boolean) {
        forceLandscape = v
        sp?.edit()?.putBoolean("force_landscape", v)?.apply()
    }

    fun setToasts(v: Boolean) {
        toastsOn = v
        sp?.edit()?.putBoolean("toasts_on", v)?.apply()
    }

    fun updateLockOn(v: Boolean) {
        lockOn = v
        sp?.edit()?.putBoolean("lock_on", v)?.apply()
    }

    fun updateUserName(v: String) {
        val n = v.trim().ifEmpty { "User" }
        userName = n
        sp?.edit()?.putString("user_name", n)?.apply()
    }

    private fun hash(pin: String, s: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest((s + ":" + pin).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { String.format("%02x", it) }
    }

    fun setPin(pin: String) {
        salt = UUID.randomUUID().toString()
        pinHash = hash(pin, salt)
        hasPin = true
        sp?.edit()?.putString("pin_salt", salt)?.putString("pin_hash", pinHash)?.apply()
    }

    fun clearPin() {
        salt = ""
        pinHash = ""
        hasPin = false
        sp?.edit()?.remove("pin_salt")?.remove("pin_hash")?.apply()
    }

    fun checkPin(pin: String): Boolean = pinHash.isNotEmpty() && hash(pin, salt) == pinHash
}

/** Lock screen abhi dikh rahi hai ya nahi. */
object LockState {
    var locked by mutableStateOf(false)
}
