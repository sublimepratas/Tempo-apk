package com.tempo.app

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

object TempoOverlayWindow {
    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    suspend fun showBedtime(context: Context, title: String, message: String) {
        if (!hasPermission(context)) return

        withContext(Dispatchers.Main.immediate) {
            val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val dismissed = CompletableDeferred<Unit>()
            val root = FrameLayout(context).apply {
                setBackgroundColor(0xB8000000.toInt())
                isClickable = true
                setOnClickListener { dismissed.complete(Unit) }
                contentDescription = "Lembrete noturno do Tempo"
            }

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                val cardPadding = dp(context, 24)
                setPadding(cardPadding, cardPadding, cardPadding, cardPadding)
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(0xFF203629.toInt(), 0xFF122017.toInt(), 0xFF0D1A12.toInt())
                ).apply {
                    cornerRadius = dp(context, 28).toFloat()
                    setStroke(dp(context, 1), 0x557DAB7A)
                }
                isClickable = true
                setOnClickListener { /* consume taps inside the card */ }
            }

            val eyebrow = TextView(context).apply {
                text = "TEMPO  •  SEU MOMENTO DE PAUSA"
                textSize = 10f
                letterSpacing = 0.12f
                setTextColor(0xFFC3FF8B.toInt())
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }
            val moon = TextView(context).apply {
                text = "🌙"
                textSize = 34f
                setPadding(0, dp(context, 16), 0, dp(context, 8))
            }
            val heading = TextView(context).apply {
                text = title
                textSize = 23f
                setTextColor(0xFFF0F5EF.toInt())
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
            }
            val body = TextView(context).apply {
                text = message
                textSize = 15f
                setTextColor(0xFFB8C9BB.toInt())
                setLineSpacing(dp(context, 3).toFloat(), 1f)
            }
            val button = TextView(context).apply {
                text = "Entendi, boa noite"
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(0xFF102014.toInt())
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(0xFFC3FF8B.toInt(), 0xFF72D77C.toInt())
                ).apply { cornerRadius = dp(context, 16).toFloat() }
                setPadding(dp(context, 18), dp(context, 15), dp(context, 18), dp(context, 15))
                setOnClickListener { dismissed.complete(Unit) }
            }

            fun addText(view: TextView, top: Int = 0) {
                card.addView(view, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { if (top > 0) topMargin = dp(context, top) })
            }
            addText(eyebrow)
            addText(moon)
            addText(heading)
            addText(body, 12)
            addText(button, 22)

            root.addView(card, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            ).apply {
                leftMargin = dp(context, 22)
                rightMargin = dp(context, 22)
                topMargin = dp(context, 28)
                bottomMargin = dp(context, 28)
            })

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.CENTER }

            var attached = false
            try {
                windowManager.addView(root, params)
                attached = true
                withTimeoutOrNull(30_000) { dismissed.await() }
            } finally {
                if (attached) runCatching { windowManager.removeView(root) }
            }
        }
    }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()
}
