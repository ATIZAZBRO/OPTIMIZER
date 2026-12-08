package com.ffpro.optimizer

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

data class SensiProfile(
    val general: Int,
    val redDot: Int,
    val scope2x: Int,
    val scope4x: Int,
    val sniper: Int,
    val recommendedDpi: Int,
    val fireButtonPct: Int
)

object SystemOptimizer {

    fun hasSecureSettingsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasWriteSettingsPermission(context: Context): Boolean {
        return Settings.System.canWrite(context)
    }

    fun boostRam(context: Context): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = context.packageManager
        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        var cleaned = 0
        for (app in packages) {
            if (app.packageName == context.packageName) continue
            if ((app.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0) {
                am.killBackgroundProcesses(app.packageName)
                cleaned++
            }
        }
        return cleaned
    }

    fun applyFastAnimations(context: Context, scale: Float = 0.5f): Result<Unit> {
        if (!hasSecureSettingsPermission(context)) {
            return Result.failure(SecurityException("WRITE_SECURE_SETTINGS not granted"))
        }
        return runCatching {
            val cr = context.contentResolver
            Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, scale)
            Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, scale)
            Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
        }
    }

    fun applyPointerSpeed(context: Context, speed: Int = 5): Result<Unit> {
        if (!hasWriteSettingsPermission(context)) {
            return Result.failure(SecurityException("WRITE_SETTINGS not granted"))
        }
        return runCatching {
            val clamped = speed.coerceIn(-7, 7)
            Settings.System.putInt(context.contentResolver, "pointer_speed", clamped)
        }
    }

    fun applyDisplayDpi(context: Context, dpi: Int): Result<Unit> {
        if (!hasSecureSettingsPermission(context)) {
            return Result.failure(SecurityException("WRITE_SECURE_SETTINGS not granted"))
        }
        return runCatching {
            val safeDpi = dpi.coerceIn(320, 600)
            Settings.Secure.putString(context.contentResolver, "display_density_forced", safeDpi.toString())
        }
    }

    fun calculateSensi(specs: DeviceSpecs): SensiProfile {
        var general = 95
        var redDot = 91
        var scope2x = 83
        var scope4x = 75
        var sniper = 58
        var dpi = specs.densityDpi + 40
        var fireBtn = 48

        if (specs.totalRamGb <= 3.5) {
            general += 4
            redDot += 4
            dpi += 20
        } else if (specs.totalRamGb >= 7.5) {
            general -= 2
        }

        if (specs.refreshRateHz >= 120) {
            general -= 4
            redDot -= 3
            scope2x -= 2
        } else if (specs.refreshRateHz >= 90) {
            general -= 2
            redDot -= 1
        }

        if (specs.widthPx >= 1080) {
            fireBtn = 50
        }

        return SensiProfile(
            general = general.coerceIn(82, 100),
            redDot = redDot.coerceIn(76, 100),
            scope2x = scope2x.coerceIn(68, 100),
            scope4x = scope4x.coerceIn(62, 96),
            sniper = sniper.coerceIn(45, 85),
            recommendedDpi = dpi.coerceIn(390, 560),
            fireButtonPct = fireBtn
        )
    }
}
