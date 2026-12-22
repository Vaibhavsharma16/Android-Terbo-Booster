package com.pcturbo.booster

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var ramText: TextView
    private lateinit var storageText: TextView
    private lateinit var batteryText: TextView
    private lateinit var logText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bg = Color.parseColor("#070B14")
        val cardBg = Color.parseColor("#10182A")
        val accent = Color.parseColor("#38BDF8")
        val green = Color.parseColor("#10B981")

        val scroll = ScrollView(this).apply { setBackgroundColor(bg) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 64)
        }

        val title = TextView(this).apply {
            text = "TURBO BOOSTER"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accent)
        }
        val subtitle = TextView(this).apply {
            text = "Android Performance & Safe Optimizer"
            textSize = 14f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 8, 0, 36)
        }

        ramText = makeCard(cardBg, "RAM: Loading...")
        storageText = makeCard(cardBg, "Storage: Loading...")
        batteryText = makeCard(cardBg, "Battery: Loading...")

        val boostBtn = Button(this).apply {
            text = "⚡ 1-TAP SAFE BOOST"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setBackgroundColor(green)
            setPadding(32, 32, 32, 32)
            setOnClickListener { runSafeBoost() }
        }

        val refreshBtn = Button(this).apply {
            text = "🔄 REFRESH STATS"
            textSize = 14f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E293B"))
            setOnClickListener { refreshStats() }
        }

        logText = TextView(this).apply {
            text = "[Ready] Safe optimizer initialized (no root required)."
            textSize = 13f
            setTextColor(Color.parseColor("#6EE7B7"))
            setPadding(24, 32, 24, 24)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(ramText)
        root.addView(storageText)
        root.addView(batteryText)
        root.addView(boostBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 24 })
        root.addView(refreshBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 16 })
        root.addView(logText)

        scroll.addView(root)
        setContentView(scroll)
        refreshStats()
    }

    private fun makeCard(bgColor: Int, initial: String): TextView {
        return TextView(this).apply {
            text = initial
            textSize = 15f
            setTextColor(Color.parseColor("#E2E8F0"))
            setBackgroundColor(bgColor)
            setPadding(32, 28, 32, 28)
            gravity = Gravity.START
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
        }
    }

    private fun refreshStats() {
        // RAM Info
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        val freeGb = mi.availMem / (1024.0 * 1024.0 * 1024.0)
        val usedPct = if (totalGb > 0) ((totalGb - freeGb) / totalGb) * 100.0 else 0.0
        ramText.text = String.format(
            Locale.US,
            "RAM Usage: %.1f%% (%.2f GB free / %.2f GB total)",
            usedPct, freeGb, totalGb
        )

        // Storage Info
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeStorageGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
        val totalStorageGb = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
        storageText.text = String.format(
            Locale.US,
            "Storage: %.1f GB free / %.1f GB total",
            freeStorageGb, totalStorageGb
        )

        // Battery Info
        val batIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val tempC = (batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        batteryText.text = String.format(Locale.US, "Battery: %d%% • Temp: %.1f°C", level, tempC)
    }

    private fun clearDir(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0
        var freed = 0L
        dir.listFiles()?.forEach { f ->
            freed += if (f.isDirectory) clearDir(f) else {
                val len = f.length()
                if (f.delete()) len else 0L
            }
        }
        return freed
    }

    private fun runSafeBoost() {
        val freedBytes = clearDir(cacheDir) + clearDir(externalCacheDir)
        System.gc()
        val freedMb = freedBytes / (1024.0 * 1024.0)
        refreshStats()
        val msg = String.format(Locale.US, "Boost complete! Cleared %.2f MB app cache & hinted GC.", freedMb)
        logText.text = msg
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
