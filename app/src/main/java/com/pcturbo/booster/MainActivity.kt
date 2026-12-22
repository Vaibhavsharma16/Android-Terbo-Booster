package com.pcturbo.booster

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var ramPctText: TextView
    private lateinit var ramDetailText: TextView
    private lateinit var ramBar: ProgressBar
    private lateinit var storageDetailText: TextView
    private lateinit var storageBar: ProgressBar
    private lateinit var batteryText: TextView
    private lateinit var guardStatusText: TextView
    private lateinit var logText: TextView

    private var autoGuardEnabled = true
    private var autoCleanCount = 0
    private val handler = Handler(Looper.getMainLooper())

    private val autoGuardTask = object : Runnable {
        override fun run() {
            if (autoGuardEnabled) {
                val freedMb = cleanCacheSafe()
                autoCleanCount++
                val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                guardStatusText.text = "ACTIVE • Last auto-clean: $timeStr (${String.format(Locale.US, "%.2f", freedMb)} MB) • Runs: $autoCleanCount"
                refreshStats()
            }
            handler.postDelayed(this, 60_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bg = Color.parseColor("#050914")
        val scroll = ScrollView(this).apply { setBackgroundColor(bg) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 60, 44, 64)
        }

        // Brand Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundRect(Color.parseColor("#0D1528"), 28f, Color.parseColor("#1F3A5F"))
            setPadding(36, 36, 36, 36)
        }
        header.addView(TextView(this).apply {
            text = "⚡ MAYALISM"
            textSize = 12f
            letterSpacing = 0.25f
            setTextColor(Color.parseColor("#38BDF8"))
            typeface = Typeface.DEFAULT_BOLD
        })
        header.addView(TextView(this).apply {
            text = "TURBO BOOSTER"
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, 4, 0, 6)
        })
        header.addView(TextView(this).apply {
            text = "PRO ANDROID PERFORMANCE & AUTO-GUARD"
            textSize = 11f
            letterSpacing = 0.12f
            setTextColor(Color.parseColor("#6EE7B7"))
        })
        root.addView(header, lpBottom(24))

        // RAM Card
        val ramCard = makeCard()
        ramCard.addView(makeLabel("MEMORY (RAM)"))
        ramPctText = TextView(this).apply {
            text = "—%"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#38BDF8"))
        }
        ramDetailText = makeSub("Scanning RAM...")
        ramBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        ramCard.addView(ramPctText)
        ramCard.addView(ramDetailText)
        ramCard.addView(ramBar, lpTop(12))
        root.addView(ramCard, lpBottom(20))

        // Storage Card
        val storeCard = makeCard()
        storeCard.addView(makeLabel("STORAGE"))
        storageDetailText = makeSub("Scanning storage...")
        storageBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        storeCard.addView(storageDetailText)
        storeCard.addView(storageBar, lpTop(12))
        root.addView(storeCard, lpBottom(20))

        // Battery / Thermal Card
        val batCard = makeCard()
        batCard.addView(makeLabel("BATTERY & THERMAL"))
        batteryText = makeSub("Checking battery...")
        batCard.addView(batteryText)
        root.addView(batCard, lpBottom(20))

        // Auto-Guard Status Card
        val guardCard = makeCard()
        guardCard.addView(makeLabel("AUTO-GUARD (BACKGROUND OPTIMIZER)"))
        guardStatusText = makeSub("ACTIVE • Runs every 60s automatically")
        guardStatusText.setTextColor(Color.parseColor("#6EE7B7"))
        guardCard.addView(guardStatusText)
        root.addView(guardCard, lpBottom(24))

        // Primary 1-Tap Boost Button
        root.addView(makeButton("⚡ 1-TAP SUPER BOOST", "#10B981", "#059669") {
            val freed = cleanCacheSafe()
            refreshStats()
            val msg = String.format(Locale.US, "Super Boost done! Freed %.2f MB cache & tuned memory.", freed)
            logText.text = msg
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }, lpBottom(16))

        // Auto-Guard Toggle
        val guardBtn = makeButton("🛡️ AUTO-GUARD: ON", "#0284C7", "#0369A1") {}
        guardBtn.setOnClickListener {
            autoGuardEnabled = !autoGuardEnabled
            guardBtn.text = if (autoGuardEnabled) "🛡️ AUTO-GUARD: ON" else "🛡️ AUTO-GUARD: PAUSED"
            guardStatusText.text = if (autoGuardEnabled) "ACTIVE • Auto-cleaning every 60s" else "PAUSED • Tap to resume"
            guardStatusText.setTextColor(if (autoGuardEnabled) Color.parseColor("#6EE7B7") else Color.parseColor("#FCD34D"))
        }
        root.addView(guardBtn, lpBottom(24))

        // System Optimization Shortcuts
        root.addView(makeLabel("ANDROID SYSTEM OPTIMIZATION SHORTCUTS"))
        root.addView(makeButton("🔋 Battery & Power Settings", "#1E293B", "#0F172A") {
            openSetting(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        }, lpTopBottom(10, 12))
        root.addView(makeButton("🧹 Storage & Cache Manager", "#1E293B", "#0F172A") {
            openSetting(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
        }, lpBottom(12))
        root.addView(makeButton("⚙️ Developer Options (Animations)", "#1E293B", "#0F172A") {
            openSetting(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        }, lpBottom(12))
        root.addView(makeButton("📱 App Manager (Disable Bloat)", "#1E293B", "#0F172A") {
            openSetting(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)
        }, lpBottom(20))

        // Action Log
        val logCard = makeCard()
        logCard.addView(makeLabel("ACTIVITY LOG"))
        logText = makeSub("[Ready] Mayalism Turbo Booster Pro initialized safely (no root required).")
        logCard.addView(logText)
        root.addView(logCard, lpBottom(20))

        scroll.addView(root)
        setContentView(scroll)

        refreshStats()
        handler.postDelayed(autoGuardTask, 10_000L)
    }

    override fun onDestroy() {
        handler.removeCallbacks(autoGuardTask)
        super.onDestroy()
    }

    private fun openSetting(action: String) {
        try {
            startActivity(Intent(action))
        } catch (e: Exception) {
            Toast.makeText(this, "Setting not available on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun roundRect(fill: Int, radius: Float, stroke: Int? = null): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = radius
            setColor(fill)
            if (stroke != null) setStroke(2, stroke)
        }
    }

    private fun makeCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundRect(Color.parseColor("#0F172A"), 24f, Color.parseColor("#1E3A5F"))
            setPadding(32, 28, 32, 28)
        }
    }

    private fun makeLabel(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 11f
            letterSpacing = 0.14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 0, 0, 8)
        }
    }

    private fun makeSub(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(Color.parseColor("#E2E8F0"))
        }
    }

    private fun makeButton(label: String, c1: String, c2: String, onClick: (View) -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 15f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
            ).apply { cornerRadius = 20f }
            setPadding(24, 30, 24, 30)
            setOnClickListener(onClick)
        }
    }

    private fun lpBottom(px: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = px }

    private fun lpTop(px: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = px }

    private fun lpTopBottom(t: Int, b: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = t; bottomMargin = b }

    private fun refreshStats() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        val freeGb = mi.availMem / (1024.0 * 1024.0 * 1024.0)
        val usedPct = if (totalGb > 0) ((totalGb - freeGb) / totalGb) * 100.0 else 0.0
        ramPctText.text = String.format(Locale.US, "%.0f%%", usedPct)
        ramDetailText.text = String.format(Locale.US, "%.2f GB free of %.2f GB total", freeGb, totalGb)
        ramBar.progress = usedPct.toInt().coerceIn(0, 100)

        val stat = StatFs(Environment.getDataDirectory().path)
        val freeSt = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
        val totalSt = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
        val usedStPct = if (totalSt > 0) ((totalSt - freeSt) / totalSt) * 100.0 else 0.0
        storageDetailText.text = String.format(Locale.US, "%.1f GB free of %.1f GB (%.0f%% used)", freeSt, totalSt, usedStPct)
        storageBar.progress = usedStPct.toInt().coerceIn(0, 100)

        val bat = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = bat?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val tempC = (bat?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        batteryText.text = String.format(Locale.US, "%d%% charged • Temperature: %.1f°C", level, tempC)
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

    private fun cleanCacheSafe(): Double {
        val freedBytes = clearDir(cacheDir) + clearDir(externalCacheDir)
        System.gc()
        return freedBytes / (1024.0 * 1024.0)
    }
}
