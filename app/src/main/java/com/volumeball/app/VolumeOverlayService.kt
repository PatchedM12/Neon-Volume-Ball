package com.volumeball.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

class VolumeOverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var audio: AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private val added = mutableListOf<View>()
    private var ball: TextView? = null
    private var menu: View? = null
    private var expanded = false
    private var selected = 0
    private var swipeCount = 0
    private var lastSwipe = 0L
    private var ballParams: WindowManager.LayoutParams? = null
    private val streams = listOf(
        Triple(AudioManager.STREAM_MUSIC, "Media", "♫"),
        Triple(AudioManager.STREAM_RING, "Nada dering", "♬"),
        Triple(AudioManager.STREAM_NOTIFICATION, "Notifikasi", "●"),
        Triple(AudioManager.STREAM_ALARM, "Alarm", "◷")
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun overlayType() = if (Build.VERSION.SDK_INT >= 26)
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        audio = getSystemService(AUDIO_SERVICE) as AudioManager
        startForeground(77, makeNotification())
        if (BuildConfig.MODE == "floating") addBall() else addEdgeDetectors()
    }

    private fun makeNotification(): Notification {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("volume_ball", "Volume Ball",
                NotificationManager.IMPORTANCE_LOW))
        }
        return if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, "volume_ball")
                .setContentTitle("Volume Ball aktif")
                .setContentText("Kontrol volume berjalan")
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setOngoing(true).build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Volume Ball aktif")
                .setContentText("Kontrol volume berjalan")
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setOngoing(true).build()
        }
    }

    private fun addView(view: View, params: WindowManager.LayoutParams) {
        try {
            wm.addView(view, params)
            added.add(view)
        } catch (_: Exception) { }
    }

    private fun addEdgeDetectors() {
        // Area transparan 12dp di tepi kiri/kanan. Swipe cepat dihitung lintas kedua sisi.
        for (gravity in listOf(Gravity.LEFT or Gravity.CENTER_VERTICAL, Gravity.RIGHT or Gravity.CENTER_VERTICAL)) {
            val edge = View(this).apply {
                setBackgroundColor(Color.TRANSPARENT)
                var downX = 0f
                var downY = 0f
                setOnTouchListener { _, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> { downX = event.rawX; downY = event.rawY; true }
                        MotionEvent.ACTION_UP -> {
                            val distance = abs(event.rawX - downX) + abs(event.rawY - downY)
                            val now = System.currentTimeMillis()
                            if (distance > dp(35)) {
                                if (now - lastSwipe > 1000L) swipeCount = 0
                                swipeCount++
                                lastSwipe = now
                                if (swipeCount >= 3) {
                                    swipeCount = 0
                                    showMenu()
                                }
                            }
                            true
                        }
                        else -> true
                    }
                }
            }
            val params = WindowManager.LayoutParams(dp(12), WindowManager.LayoutParams.MATCH_PARENT,
                overlayType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT).apply {
                this.gravity = gravity
            }
            addView(edge, params)
        }
    }

    private fun addBall() {
        val view = TextView(this).apply {
            text = "◖))"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xEE101A50.toInt())
                setStroke(dp(2), 0xFF16CFFF.toInt())
            }
        }
        val params = WindowManager.LayoutParams(dp(35), dp(35), overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            x = dp(8)
        }
        ballParams = params
        var startX = 0f
        var startY = 0f
        var moved = false
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX; startY = event.rawY; moved = false
                    handler.removeCallbacksAndMessages("fade")
                    view.alpha = 1f
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (startX - event.rawX).toInt()
                    val dy = (startY - event.rawY).toInt()
                    if (abs(dx) + abs(dy) > dp(5)) moved = true
                    params.x = (params.x + dx).coerceAtLeast(0)
                    params.y = params.y + dy
                    try { wm.updateViewLayout(view, params) } catch (_: Exception) {}
                    startX = event.rawX; startY = event.rawY
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) showMenu()
                    handler.postDelayed({ view.alpha = 0.35f }, 4000L)
                    true
                }
                else -> true
            }
        }
        ball = view
        addView(view, params)
        handler.postDelayed({ view.alpha = 0.35f }, 4000L)
    }

    private fun showMenu() {
        if (menu != null) {
            try { wm.removeView(menu) } catch (_: Exception) {}
            menu?.let { added.remove(it) }
            menu = null
        }
        expanded = false
        menu = buildMenu()
        val params = WindowManager.LayoutParams(dp(300), WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.CENTER
        }
        addView(menu!!, params)
    }

    private fun panel(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = GradientDrawable().apply {
            setColor(0xF20A102B.toInt())
            cornerRadius = dp(18).toFloat()
            setStroke(dp(1), 0xFF8C35FF.toInt())
        }
    }

    private fun label(text: String, size: Float = 15f): TextView = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(0xFFF0F1FF.toInt())
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun smallButton(text: String, action: () -> Unit): Button =
        Button(this).apply {
            this.text = text
            textSize = 13f
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun buildMenu(): View {
        val root = panel()
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(label("VOLUME BALL", 16f), LinearLayout.LayoutParams(0, dp(42), 1f))
        header.addView(smallButton(if (expanded) "−" else "+") {
            expanded = !expanded
            showMenu()
        })
        header.addView(smallButton("⚙") {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        })
        root.addView(header)

        if (expanded) {
            streams.forEach { stream -> root.addView(volumeRow(stream.first, stream.second, stream.third)) }
            val all = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            all.addView(smallButton("Min Semua") { streams.forEach { audio.setStreamVolume(it.first, 0, 0) }; showMenu() },
                LinearLayout.LayoutParams(0, dp(48), 1f))
            all.addView(smallButton("Max Semua") {
                streams.forEach { audio.setStreamVolume(it.first, audio.getStreamMaxVolume(it.first), 0) }
                showMenu()
            }, LinearLayout.LayoutParams(0, dp(48), 1f))
            root.addView(all)
        } else {
            val stream = streams[selected]
            root.addView(volumeRow(stream.first, stream.second, stream.third))
            val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            nav.addView(smallButton("<") { selected = (selected + streams.size - 1) % streams.size; showMenu() })
            nav.addView(label("${selected + 1}/${streams.size}", 12f), LinearLayout.LayoutParams(0, dp(46), 1f))
            nav.addView(smallButton(">") { selected = (selected + 1) % streams.size; showMenu() })
            root.addView(nav)
        }
        root.addView(smallButton("Tutup") {
            try { wm.removeView(menu) } catch (_: Exception) {}
            menu?.let { added.remove(it) }; menu = null
        })
        return root
    }

    private fun volumeRow(stream: Int, name: String, symbol: String): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(6), 0, dp(6)) }
        val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        line.addView(label("$symbol  $name", 14f))
        box.addView(line)
        val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
        val seek = SeekBar(this).apply {
            this.max = max
            progress = audio.getStreamVolume(stream)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser) audio.setStreamVolume(stream, value, 0)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        box.addView(seek)
        return box
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onDestroy() {
        added.toList().forEach { try { wm.removeView(it) } catch (_: Exception) {} }
        added.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
