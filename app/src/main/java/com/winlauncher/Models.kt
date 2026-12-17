package com.winlauncher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap

data class AppInfo(val label: String, val pkg: String, val icon: ImageBitmap)

class DeskItem(
    val id: String,
    val label: String,
    val emoji: String?,
    val icon: ImageBitmap?,
    val open: () -> Unit
)

/** Ek floating window ki state (position, size, minimize, maximize). Sab px mein. */
class Win(
    val id: Int,
    val kind: String,
    val title: String,
    val icon: String,
    x0: Float,
    y0: Float,
    w0: Float,
    h0: Float
) {
    var x by mutableFloatStateOf(x0)
    var y by mutableFloatStateOf(y0)
    var w by mutableFloatStateOf(w0)
    var h by mutableFloatStateOf(h0)
    var minimized by mutableStateOf(false)
    var maximized by mutableStateOf(false)
    var z by mutableIntStateOf(0)

    /** 0 = normal, 1 = aadhi screen left, 2 = aadhi screen right (Windows snap) */
    var snap by mutableIntStateOf(0)
}

class WinManager {
    val windows = mutableStateListOf<Win>()
    var focusedId by mutableIntStateOf(-1)
    private var zc = 0
    private var nid = 1

    fun open(
        kind: String,
        title: String,
        icon: String,
        density: Float,
        wDp: Float = 520f,
        hDp: Float = 250f
    ) {
        val existing = windows.firstOrNull { it.kind == kind }
        if (existing != null) {
            focus(existing)
            return
        }
        val n = windows.size % 5
        val win = Win(
            nid++, kind, title, icon,
            (90f + 30f * n) * density,
            (6f + 16f * n) * density,
            wDp * density,
            hDp * density
        )
        windows.add(win)
        focus(win)
    }

    fun focus(w: Win) {
        w.minimized = false
        zc++
        w.z = zc
        focusedId = w.id
    }

    fun minimize(w: Win) {
        w.minimized = true
        if (focusedId == w.id) focusedId = -1
    }

    fun close(w: Win) {
        windows.remove(w)
        if (focusedId == w.id) focusedId = -1
    }

    fun toggleMax(w: Win) {
        w.snap = 0
        w.maximized = !w.maximized
    }

    /** Taskbar ke end wala "Show desktop": sab minimize, dobara dabane par wapas. */
    fun toggleDesktop() {
        if (windows.isEmpty()) return
        if (windows.all { it.minimized }) {
            windows.forEach { it.minimized = false }
            windows.maxByOrNull { it.z }?.let { focus(it) }
        } else {
            windows.forEach { it.minimized = true }
            focusedId = -1
        }
    }

    fun toggleTask(w: Win) {
        if (w.minimized || focusedId != w.id) focus(w) else minimize(w)
    }
}
