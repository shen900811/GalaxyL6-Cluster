package com.galaxy.l6.cluster

import android.content.Context
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.view.SurfaceView
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvSpeed: TextView
    private lateinit var tvSpeedLimit: TextView
    private lateinit var tvGear: TextView
    private lateinit var tvTbtInfo: TextView
    private lateinit var llTrafficLight: LinearLayout
    private lateinit var viewTlDot: View
    private lateinit var tvTlSeconds: TextView
    private lateinit var tvPowerPct: TextView
    private lateinit var tvEvRange: TextView
    private lateinit var tvFuelRange: TextView
    private lateinit var svAmapStream: SurfaceView

    private lateinit var amapReceiver: AmapDataReceiver
    private lateinit var amapStreamBinder: AmapStreamBinder

    private var currentSpeed = 0
    private var currentLimit = 0
    private var tlCountDownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_cluster)
        hideSystemUI()

        initViews()
        setupAmapStream()
        registerAmapBroadcast()
    }

    private fun initViews() {
        tvSpeed = findViewById(R.id.tv_speed)
        tvSpeedLimit = findViewById(R.id.tv_speed_limit)
        tvGear = findViewById(R.id.tv_gear)
        tvTbtInfo = findViewById(R.id.tv_tbt_info)
        llTrafficLight = findViewById(R.id.ll_traffic_light)
        viewTlDot = findViewById(R.id.view_tl_dot)
        tvTlSeconds = findViewById(R.id.tv_tl_seconds)
        tvPowerPct = findViewById(R.id.tv_power_pct)
        tvEvRange = findViewById(R.id.tv_ev_range)
        tvFuelRange = findViewById(R.id.tv_fuel_range)
        svAmapStream = findViewById(R.id.sv_amap_stream)
    }

    private fun setupAmapStream() {
        amapStreamBinder = AmapStreamBinder(this)
        amapStreamBinder.bindToSurfaceView(svAmapStream)
    }

    private fun registerAmapBroadcast() {
        amapReceiver = AmapDataReceiver { data ->
            runOnUiThread {
                updateNavigationUI(data)
            }
        }
        val filter = IntentFilter("AUTONAVI_STANDARD_BROADCAST_SEND")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(amapReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(amapReceiver, filter)
        }
    }

    private fun updateNavigationUI(data: NavFusionData) {
        currentLimit = data.roadLimitSpeed
        if (currentLimit > 0) {
            tvSpeedLimit.visibility = View.VISIBLE
            tvSpeedLimit.text = currentLimit.toString()
        } else {
            tvSpeedLimit.visibility = View.GONE
        }
        checkOverSpeed()

        if (data.nextRoadName.isNotEmpty()) {
            tvTbtInfo.text = "前方 ${data.segRemainDis}米 · 进入 ${data.nextRoadName}"
        } else {
            tvTbtInfo.text = "巡航模式 · 道路畅通"
        }

        if (data.trafficLightColor != "NONE" && data.trafficLightSec > 0) {
            startTrafficLightCountdown(data.trafficLightColor, data.trafficLightSec)
        } else {
            llTrafficLight.visibility = View.GONE
            tlCountDownTimer?.cancel()
        }
    }

    private fun checkOverSpeed() {
        if (currentLimit > 0 && currentSpeed > currentLimit) {
            tvSpeed.setTextColor(Color.parseColor("#EF4444"))
            if (tvSpeedLimit.animation == null) {
                val blink = AlphaAnimation(1.0f, 0.3f).apply {
                    duration = 400
                    repeatMode = Animation.REVERSE
                    repeatCount = Animation.INFINITE
                }
                tvSpeedLimit.startAnimation(blink)
            }
        } else {
            tvSpeed.setTextColor(Color.WHITE)
            tvSpeedLimit.clearAnimation()
        }
    }

    private fun startTrafficLightCountdown(color: String, seconds: Int) {
        tlCountDownTimer?.cancel()
        llTrafficLight.visibility = View.VISIBLE

        val hexColor = when (color) {
            "RED" -> "#EF4444"
            "GREEN" -> "#22C55E"
            else -> "#F59E0B"
        }
        val parsedColor = Color.parseColor(hexColor)
        viewTlDot.setBackgroundColor(parsedColor)
        tvTlSeconds.setTextColor(parsedColor)

        tlCountDownTimer = object : CountDownTimer(seconds * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = (millisUntilFinished / 1000L).toInt()
                tvTlSeconds.text = "${sec}s"
            }

            override fun onFinish() {
                llTrafficLight.visibility = View.GONE
            }
        }.start()
    }

    private fun hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(amapReceiver)
        tlCountDownTimer?.cancel()
    }
}
