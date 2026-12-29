package com.example.reminder

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Provides variable-tempo haptic pulses for «دوّرلي على أقوى إشارة».
 * Stronger real RSRP -> shorter pause between pulses + stronger amplitude.
 */
class SignalHaptics(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    val hasVibrator: Boolean
        get() = vibrator?.hasVibrator() == true

    /**
     * Returns recommended delay (ms) until next pulse based on real RSRP dBm.
     */
    fun intervalForRsrp(rsrpDbm: Int): Long {
        val strength = normalizeRsrp(rsrpDbm) // 0.0 (weak) .. 1.0 (strong)
        // Weak (-125 dBm): ~960ms pause; Strong (-65 dBm): ~130ms rapid pulse
        return (960f - (strength * 830f)).toLong().coerceIn(130L, 960L)
    }

    fun pulseForRsrp(rsrpDbm: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        val strength = normalizeRsrp(rsrpDbm)
        val durationMs = (32f + strength * 40f).toLong().coerceIn(32L, 72L)
        val amplitude = if (vib.hasAmplitudeControl()) {
            (95f + strength * 160f).toInt().coerceIn(95, 255)
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        try {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } catch (_: Exception) {
            // Device policy or hardware rejected vibration
        }
    }

    fun cancel() {
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
            // Ignore
        }
    }

    companion object {
        fun normalizeRsrp(rsrpDbm: Int): Float {
            return ((rsrpDbm + 125f) / 60f).coerceIn(0f, 1f)
        }
    }
}
