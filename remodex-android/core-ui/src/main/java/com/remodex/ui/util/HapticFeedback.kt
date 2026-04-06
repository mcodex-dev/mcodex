package com.remodex.ui.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HapticFeedback @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun lightImpact() {
        perform(HapticEvent.Selection)
    }

    fun mediumImpact() {
        perform(HapticEvent.PrimaryAction)
    }

    fun success() {
        perform(HapticEvent.Success)
    }

    fun error() {
        perform(HapticEvent.Error)
    }

    fun notification() {
        perform(HapticEvent.Notification)
    }

    fun perform(event: HapticEvent) {
        val activeVibrator = vibrator ?: return
        if (!activeVibrator.hasVibrator()) {
            return
        }

        when (val signal = resolveHapticSignal(event, Build.VERSION.SDK_INT)) {
            is HapticSignal.Predefined -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    activeVibrator.vibrate(VibrationEffect.createPredefined(signal.effectId))
                }
            }

            is HapticSignal.OneShot -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    activeVibrator.vibrate(
                        VibrationEffect.createOneShot(
                            signal.durationMillis,
                            VibrationEffect.DEFAULT_AMPLITUDE,
                        ),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    activeVibrator.vibrate(signal.durationMillis)
                }
            }

            is HapticSignal.Waveform -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    activeVibrator.vibrate(VibrationEffect.createWaveform(signal.timings, -1))
                } else {
                    @Suppress("DEPRECATION")
                    activeVibrator.vibrate(signal.timings, -1)
                }
            }
        }
    }
}
