package com.ff.headshot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class FloatingMenuService : Service() {

    private lateinit var wm: WindowManager
    private var buttonView: View? = null
    private var menuView: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var menuParams: WindowManager.LayoutParams? = null
    private var menuVisible = false
    private var moved = false
    private var isHeadshotEnabled = false
    private val handler = Handler(Looper.getMainLooper())
    private var injectRunnable: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForeground(1, createNotification())
        createFloatingButton()
    }

    private fun createNotification(): Notification {
        val channelId = "ff_headshot_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "FF Headshot Panel",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("FF Headshot Panel")
                .setContentText("Panel is running")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .build()
        } else {
            Notification.Builder(this)
                .setContentTitle("FF Headshot Panel")
                .setContentText("Panel is running")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .build()
        }
    }

    private fun overlayType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun createFloatingButton() {
        val button = Button(this)
        button.text = "FF"
        button.textSize = 16f
        button.setBackgroundColor(Color.parseColor("#FF6B00"))
        button.setTextColor(Color.WHITE)

        val size = (60 * resources.displayMetrics.density).toInt()
        params = WindowManager.LayoutParams(
            size,
            size,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params!!.gravity = Gravity.TOP or Gravity.START
        params!!.x = 20
        params!!.y = 320

        var initX = 0
        var initY = 0
        var rawX = 0f
        var rawY = 0f

        button.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params!!.x
                    initY = params!!.y
                    rawX = ev.rawX
                    rawY = ev.rawY
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - rawX).toInt()
                    val dy = (ev.rawY - rawY).toInt()
                    if (dx * dx + dy * dy > 100) moved = true
                    params!!.x = initX + dx
                    params!!.y = initY + dy
                    wm.updateViewLayout(button, params)
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        if (!menuVisible) showMenu() else hideMenu()
                    }
                }
                else -> {}
            }
            true
        }

        wm.addView(button, params)
        buttonView = button
    }

    private fun showMenu() {
        if (menuVisible) return
        menuVisible = true

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setBackgroundColor(Color.parseColor("#1A1A2E"))
        layout.setPadding(30, 30, 30, 30)

        val title = TextView(this)
        title.text = "FF Headshot Panel"
        title.setTextColor(Color.parseColor("#FF6B00"))
        title.textSize = 16f
        layout.addView(title)

        val btnHeadshot = Button(this)
        btnHeadshot.text = if (isHeadshotEnabled) "Headshot Only: ON" else "Headshot Only: OFF"
        btnHeadshot.setOnClickListener {
            isHeadshotEnabled = !isHeadshotEnabled
            btnHeadshot.text = if (isHeadshotEnabled) "Headshot Only: ON" else "Headshot Only: OFF"

            if (isHeadshotEnabled) {
                startInjecting()
            } else {
                stopInjecting()
            }

            val intent = Intent("com.ff.headshot.TOGGLE_HEADSHOT")
            intent.putExtra("مفعل", isHeadshotEnabled)
            sendBroadcast(intent)
        }
        layout.addView(btnHeadshot)

        val btnClose = Button(this)
        btnClose.text = "Close"
        btnClose.setOnClickListener {
            hideMenu()
        }
        layout.addView(btnClose)

        menuParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        menuParams!!.gravity = Gravity.TOP or Gravity.START
        menuParams!!.x = 50
        menuParams!!.y = 400

        wm.addView(layout, menuParams)
        menuView = layout
    }

    private fun startInjecting() {
        stopInjecting()
        injectRunnable = object : Runnable {
            override fun run() {
                if (isHeadshotEnabled) {
                    val dm = resources.displayMetrics
                    val centerX = dm.widthPixels / 2
                    val centerY = dm.heightPixels / 2
                    val targetY = centerY - 145
                    ShizukuHelper.injectTap(centerX, targetY)
                    handler.postDelayed(this, 500)
                }
            }
        }
        handler.post(injectRunnable!!)
    }

    private fun stopInjecting() {
        injectRunnable?.let { handler.removeCallbacks(it) }
        injectRunnable = null
    }

    private fun hideMenu() {
        if (menuView != null) {
            wm.removeView(menuView)
            menuView = null
        }
        menuVisible = false
    }

    override fun onDestroy() {
        super.onDestroy()
        stopInjecting()
        if (buttonView != null) {
            wm.removeView(buttonView)
            buttonView = null
        }
        if (menuView != null) {
            wm.removeView(menuView)
            menuView = null
        }
    }
}
