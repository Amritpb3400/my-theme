package com.winlauncher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

val WALLS = listOf(
    listOf(Color(0xFF0B1E5B), Color(0xFF1E6FE0), Color(0xFF7FC4FF)),
    listOf(Color(0xFF1B0B3A), Color(0xFF7B2CBF), Color(0xFFFF6FB5)),
    listOf(Color(0xFF0B3D2E), Color(0xFF1FA67A), Color(0xFFB8F2D0)),
    listOf(Color(0xFF111111), Color(0xFF2A2A35), Color(0xFF555566)),
    listOf(Color(0xFF3B0A0A), Color(0xFFE2572B), Color(0xFFFFC46B)),
    listOf(Color(0xFF021B2B), Color(0xFF0F7C9C), Color(0xFF8FE3E8))
)

val WALL_NAMES = listOf("Bloom", "Glow", "Forest", "Night", "Sunset", "Ocean")

/** Desktop aur lock screen dono ka wallpaper yahin se banta hai. */
fun DrawScope.drawWallpaper(wall: Int) {
    val c = WALLS[wall.mod(WALLS.size)]
    drawRect(
        Brush.linearGradient(
            c,
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )
    val center = Offset(size.width * 0.72f, size.height * 0.5f)
    val r = size.height * 0.9f
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0x55FFFFFF), Color.Transparent),
            center = center,
            radius = r
        ),
        radius = r,
        center = center
    )
}
