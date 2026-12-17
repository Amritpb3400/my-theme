package com.winlauncher

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.asAndroidBitmap

/**
 * Jab launcher screen par nahi hota (aap koi aur app chala rahe ho), tab bhi
 * PC jaisa toast neeche-right mein dikhane ke liye. "Display over other apps" permission chahiye.
 */
object ToastOverlay {
    private val handler = Handler(Looper.getMainLooper())
    private var view: View? = null
    private var remover: Runnable? = null

    fun show(context: Context, n: WinNotif) {
        val ctx = context.applicationContext
        try {
            if (!Settings.canDrawOverlays(ctx)) return
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isInteractive) return
            hide(ctx)

            val dp = ctx.resources.displayMetrics.density
            fun px(v: Int): Int = (v * dp).toInt()

            val card = LinearLayout(ctx)
            card.orientation = LinearLayout.HORIZONTAL
            card.setPadding(px(10), px(10), px(10), px(10))
            val bg = GradientDrawable()
            bg.setColor(0xF2262630.toInt())
            bg.cornerRadius = 8f * dp
            bg.setStroke(px(1), 0xFF44444F.toInt())
            card.background = bg

            val ic = n.icon
            if (ic != null) {
                val iv = ImageView(ctx)
                iv.setImageBitmap(ic.asAndroidBitmap())
                card.addView(iv, LinearLayout.LayoutParams(px(22), px(22)))
            }

            val col = LinearLayout(ctx)
            col.orientation = LinearLayout.VERTICAL
            val colLp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            colLp.leftMargin = px(10)
            card.addView(col, colLp)

            fun tv(text: String, sizeSp: Float, color: Int, bold: Boolean, lines: Int): TextView {
                val t = TextView(ctx)
                t.text = text
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
                t.setTextColor(color)
                if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
                t.maxLines = lines
                t.ellipsize = TextUtils.TruncateAt.END
                return t
            }
            col.addView(tv(n.app + "  •  " + fmtClock(n.time), 10f, 0xFFAAAAB6.toInt(), false, 1))
            if (n.title.isNotEmpty()) col.addView(tv(n.title, 13f, Color.WHITE, true, 1))
            if (n.text.isNotEmpty()) col.addView(tv(n.text, 12f, 0xFFD0D0DA.toInt(), false, 3))

            card.setOnClickListener {
                NotifHub.open(n)
                hide(ctx)
            }

            val lp = WindowManager.LayoutParams(
                px(320),
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            )
            lp.gravity = Gravity.BOTTOM or Gravity.END
            lp.x = px(16)
            lp.y = px(16)
            val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm.addView(card, lp)
            view = card

            val r = Runnable { hide(ctx) }
            remover = r
            handler.postDelayed(r, 5000L)
        } catch (_: Exception) {
        }
    }

    fun hide(context: Context) {
        val r = remover
        if (r != null) handler.removeCallbacks(r)
        remover = null
        val v = view ?: return
        view = null
        try {
            val wm = context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm.removeView(v)
        } catch (_: Exception) {
        }
    }
}
