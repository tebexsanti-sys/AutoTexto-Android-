package com.autotexto.app

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

class FloatingBubbleService : Service() {
    private var windowManager: WindowManager? = null
    private var bubble: TextView? = null
    private var params: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        params = WindowManager.LayoutParams(58, 58, type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24; y = 220
        }
        bubble = TextView(this).apply {
            text = "💬"
            textSize = 25f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFF168653.toInt()) }
            setTextColor(0xFFFFFFFF.toInt())
            elevation = 12f
            setOnClickListener {
                val launch = packageManager.getLaunchIntentForPackage(packageName)
                launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                if (launch != null) startActivity(launch)
            }
            setOnTouchListener(object : android.view.View.OnTouchListener {
                private var downX = 0f; private var downY = 0f; private var startX = 0; private var startY = 0
                override fun onTouch(v: android.view.View, event: android.view.MotionEvent): Boolean {
                    val p = params ?: return false
                    when (event.action) {
                        android.view.MotionEvent.ACTION_DOWN -> { downX = event.rawX; downY = event.rawY; startX = p.x; startY = p.y; return true }
                        android.view.MotionEvent.ACTION_MOVE -> { p.x = startX + (event.rawX - downX).toInt(); p.y = startY + (event.rawY - downY).toInt(); windowManager?.updateViewLayout(v, p); return true }
                        android.view.MotionEvent.ACTION_UP -> { if (kotlin.math.abs(event.rawX - downX) + kotlin.math.abs(event.rawY - downY) < 12) performClick(); return true }
                    }
                    return false
                }
            })
        }
        windowManager?.addView(bubble, params)
    }

    override fun onDestroy() {
        bubble?.let { try { windowManager?.removeView(it) } catch (_: Exception) {} }
        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
