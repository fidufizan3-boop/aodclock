package com.example.aod

import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** കറുത്ത പശ്ചാത്തലത്തിൽ സമയം, തീയതി, ബാറ്ററി. Lock screen-ന് മുകളിൽ കാണിക്കും. */
class AodActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var timeView: TextView
    private lateinit var dateView: TextView
    private lateinit var batteryView: TextView

    private val ticker = object : Runnable {
        override fun run() {
            updateTexts()
            handler.postDelayed(this, 5000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this

        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        // LCD ആയതിനാൽ ഏറ്റവും കുറഞ്ഞ brightness
        val lp = window.attributes
        lp.screenBrightness = 0.01f
        window.attributes = lp
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )

        buildUi()
        getSystemService(NotificationManager::class.java).cancel(2)
    }

    private fun buildUi() {
        val gray = Color.rgb(150, 150, 150)

        timeView = TextView(this).apply {
            setTextColor(gray)
            textSize = 88f
            gravity = Gravity.CENTER
        }
        dateView = TextView(this).apply {
            setTextColor(gray)
            textSize = 20f
            gravity = Gravity.CENTER
        }
        batteryView = TextView(this).apply {
            setTextColor(gray)
            textSize = 16f
            gravity = Gravity.CENTER
        }

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(timeView)
            addView(dateView)
            addView(batteryView)
        }

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(
                column,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            // തൊട്ടാൽ AOD അടയ്ക്കും, lock screen കാണിക്കും
            setOnClickListener { finish() }
        }
        setContentView(root)
    }

    private fun updateTexts() {
        val now = Date()
        timeView.text = SimpleDateFormat("hh:mm", Locale.getDefault()).format(now)
        dateView.text = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now)

        val bi = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = bi?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = bi?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
        batteryView.text = if (pct >= 0) "$pct%" + if (charging) "  ⚡" else "" else ""
    }

    /** നിശ്ചിത സമയം കഴിഞ്ഞാൽ screen-on പിടിച്ചുവെക്കുന്നത് നിർത്തും, സ്ക്രീൻ സ്വയം ഉറങ്ങും. */
    private fun startTimeout() {
        handler.removeCallbacks(timeoutTask)
        val sec = getSharedPreferences("aod", MODE_PRIVATE).getInt("sec", 30)
        if (sec > 0) handler.postDelayed(timeoutTask, sec * 1000L)
    }

    private val timeoutTask = Runnable {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        startTimeout()
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
        startTimeout()
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        private var instance: AodActivity? = null
        val visible: Boolean get() = instance != null
        fun finishNow() {
            instance?.finish()
        }
    }
}
