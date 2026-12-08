package com.ffpro.optimizer

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var specsText: TextView
    private lateinit var sensiText: TextView
    private lateinit var statusText: TextView
    private var currentSpecs: DeviceSpecs? = null
    private var currentSensi: SensiProfile? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#080B12"))
            setPadding(36, 48, 36, 48)
        }

        val title = TextView(this).apply {
            text = "FF PRO SYSTEM OPTIMIZER"
            textSize = 20f
            setTextColor(Color.parseColor("#FF5E1A"))
            setPadding(0, 0, 0, 20)
        }

        specsText = createCardTextView()
        sensiText = createCardTextView()
        statusText = createCardTextView()

        val boostRamBtn = createButton("1. Boost RAM (Kill Background Apps)") {
            val count = SystemOptimizer.boostRam(this)
            refreshTelemetry()
            toast("Trimmed $count background app processes")
        }

        val pointerBtn = createButton("2. Max Touch Pointer Speed") {
            SystemOptimizer.applyPointerSpeed(this, 6)
                .onSuccess { toast("System pointer_speed set to +6") }
                .onFailure {
                    toast("Grant Modify System Settings first")
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:$packageName")
                        )
                    )
                }
        }

        val animBtn = createButton("3. Set 0.5x System Animations") {
            SystemOptimizer.applyFastAnimations(this, 0.5f)
                .onSuccess { toast("Animation scales set to 0.5x") }
                .onFailure {
                    toast("Run ADB grant: WRITE_SECURE_SETTINGS")
                }
        }

        val dpiBtn = createButton("4. Apply Recommended Safe DPI") {
            val targetDpi = currentSensi?.recommendedDpi ?: 440
            SystemOptimizer.applyDisplayDpi(this, targetDpi)
                .onSuccess {
                    refreshTelemetry()
                    toast("Display DPI changed to $targetDpi")
                }
                .onFailure {
                    toast("Run ADB grant: WRITE_SECURE_SETTINGS")
                }
        }

        root.addView(title)
        root.addView(specsText)
        root.addView(sensiText)
        root.addView(boostRamBtn)
        root.addView(pointerBtn)
        root.addView(animBtn)
        root.addView(dpiBtn)
        root.addView(statusText)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#080B12"))
            addView(root)
        }
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refreshTelemetry()
    }

    private fun refreshTelemetry() {
        val specs = HardwareTelemetry.collect(this)
        val sensi = SystemOptimizer.calculateSensi(specs)
        currentSpecs = specs
        currentSensi = sensi

        specsText.text = buildString {
            appendLine("DEVICE TELEMETRY (LIVE)")
            appendLine("Model: ${specs.model}")
            appendLine("SoC: ${specs.soc}")
            appendLine("CPU: ${specs.cpuCores} Cores (${specs.cpuAbi})")
            appendLine("GPU: ${specs.gpuRenderer}")
            appendLine("RAM: ${specs.availRamGb} GB free / ${specs.totalRamGb} GB total")
            appendLine("Display: ${specs.widthPx}x${specs.heightPx} | ${specs.densityDpi} DPI | ${specs.refreshRateHz} Hz")
            appendLine("Battery: ${specs.batteryPct}% (${specs.batteryTempC}°C)")
            append("OS: ${specs.androidVersion}")
        }

        sensiText.text = buildString {
            appendLine("AUTO-TUNED PRO SENSI")
            appendLine("General: ${sensi.general}  |  Red Dot: ${sensi.redDot}")
            appendLine("2x Scope: ${sensi.scope2x}  |  4x Scope: ${sensi.scope4x}")
            appendLine("Sniper: ${sensi.sniper}  |  Fire Button: ${sensi.fireButtonPct}%")
            append("Recommended Safe DPI: ${sensi.recommendedDpi}")
        }

        val secureOk = SystemOptimizer.hasSecureSettingsPermission(this)
        val writeOk = SystemOptimizer.hasWriteSettingsPermission(this)
        statusText.text = buildString {
            appendLine("SYSTEM PERMISSIONS")
            appendLine("Modify System Settings: ${if (writeOk) "GRANTED" else "NEEDS ALLOW"}")
            appendLine("Secure Settings (DPI/Anim): ${if (secureOk) "GRANTED" else "NEEDS ADB/SHIZUKU"}")
            if (!secureOk) {
                append("ADB: adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS")
            }
        }
    }

    private fun createCardTextView(): TextView {
        return TextView(this).apply {
            setBackgroundColor(Color.parseColor("#111622"))
            setTextColor(Color.parseColor("#F1F5F9"))
            textSize = 13f
            setPadding(28, 24, 28, 24)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 0, 0, 22)
            layoutParams = params
        }
    }

    private fun createButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setBackgroundColor(Color.parseColor("#FF5E1A"))
            setTextColor(Color.WHITE)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 0, 0, 16)
            layoutParams = params
            setOnClickListener { onClick() }
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
