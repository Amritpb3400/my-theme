package com.winlauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun BoxScope.WindowFrame(w: Win, wm: WinManager, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    val screenW = LocalConfiguration.current.screenWidthDp * d.density
    val focused = wm.focusedId == w.id
    val base: Modifier = when {
        w.maximized -> Modifier.fillMaxSize()
        w.snap == 1 -> Modifier
            .align(Alignment.TopStart)
            .fillMaxWidth(0.5f)
            .fillMaxHeight()
        w.snap == 2 -> Modifier
            .align(Alignment.TopEnd)
            .fillMaxWidth(0.5f)
            .fillMaxHeight()
        else -> Modifier
            .offset { IntOffset(w.x.roundToInt(), w.y.roundToInt()) }
            .size(with(d) { w.w.toDp() }, with(d) { w.h.toDp() })
    }

    Box(
        base
            .shadow(10.dp)
            .background(Color(0xFF15151B))
            .border(1.dp, if (focused) Color(0xFF4F83FF) else Color(0xFF55555F))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        if (e.type == PointerEventType.Press && wm.focusedId != w.id) {
                            wm.focus(w)
                        }
                    }
                }
            }
    ) {
        Column(Modifier.fillMaxSize()) {
            // Title bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .background(if (focused) Color(0xFF2D5BD0) else Color(0xFF3A3A44))
                    .pointerInput(Unit) {
                        var absX = 0f
                        detectDragGestures(
                            onDragStart = { off ->
                                if (w.snap != 0) {
                                    // Snapped window ko kheenchte hi wapas normal size
                                    val startAbs = if (w.snap == 1) off.x else screenW / 2f + off.x
                                    w.snap = 0
                                    w.x = (startAbs - w.w / 2f).coerceAtLeast(0f)
                                    w.y = 0f
                                    absX = startAbs
                                } else {
                                    absX = w.x + off.x
                                }
                            },
                            onDragEnd = {
                                // Screen ke left / right kone par chhodo to aadhi screen mein snap
                                val edge = 28f * d.density
                                if (!w.maximized) {
                                    if (absX <= edge) {
                                        w.snap = 1
                                    } else if (absX >= screenW - edge) {
                                        w.snap = 2
                                    }
                                }
                            },
                            onDragCancel = { },
                            onDrag = { change, drag ->
                                if (!w.maximized) {
                                    change.consume()
                                    w.x += drag.x
                                    w.y = (w.y + drag.y).coerceAtLeast(0f)
                                    absX += drag.x
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { wm.toggleMax(w) })
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    w.icon + "  " + w.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                )
                WinBtn("—") { wm.minimize(w) }
                WinBtn(if (w.maximized) "❐" else "☐") { wm.toggleMax(w) }
                WinBtn("✕") { wm.close(w) }
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
            ) {
                content()
            }
        }

        if (!w.maximized && w.snap == 0) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(24.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val minW = 260f * d.density
                            val minH = 160f * d.density
                            w.w = (w.w + drag.x).coerceAtLeast(minW)
                            w.h = (w.h + drag.y).coerceAtLeast(minH)
                        }
                    },
                contentAlignment = Alignment.BottomEnd
            ) {
                Text("◢", color = Color(0xFF888894), fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun WinBtn(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .width(44.dp)
            .fillMaxHeight()
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 14.sp)
    }
}
