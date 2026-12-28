package com.example.alarm

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.VibrationPattern

object VibrationHelper {

    fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun startLoop(context: Context, pattern: VibrationPattern) {
        if (pattern == VibrationPattern.NONE || pattern.timings.isEmpty()) return
        val vibrator = getVibrator(context) ?: return
        if (!vibrator.hasVibrator()) return
        stop(context)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(pattern.timings, pattern.amplitudes, pattern.repeatIndex)
                } else {
                    VibrationEffect.createWaveform(pattern.timings, pattern.repeatIndex)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern.timings, pattern.repeatIndex)
            }
        }
    }

    fun previewOnce(context: Context, pattern: VibrationPattern) {
        if (pattern == VibrationPattern.NONE || pattern.timings.isEmpty()) return
        val vibrator = getVibrator(context) ?: return
        if (!vibrator.hasVibrator()) return
        stop(context)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(pattern.timings, pattern.amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(pattern.timings, -1)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern.timings, -1)
            }
        }
    }

    fun tick(context: Context) {
        val vibrator = getVibrator(context) ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(12, 80))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(12)
            }
        }
    }

    fun stop(context: Context) {
        runCatching { getVibrator(context)?.cancel() }
    }
}
