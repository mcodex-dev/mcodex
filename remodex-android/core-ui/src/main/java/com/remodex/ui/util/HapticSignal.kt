package com.remodex.ui.util

internal enum class HapticEvent {
    Selection,
    PrimaryAction,
    Success,
    Error,
    Notification,
}

internal sealed interface HapticSignal {
    data class Predefined(val effectId: Int) : HapticSignal
    data class OneShot(val durationMillis: Long) : HapticSignal
    data class Waveform(val timings: LongArray) : HapticSignal
}

internal fun resolveHapticSignal(event: HapticEvent, sdkInt: Int): HapticSignal {
    return when (event) {
        HapticEvent.Selection -> {
            if (sdkInt >= android.os.Build.VERSION_CODES.Q) {
                HapticSignal.Predefined(android.os.VibrationEffect.EFFECT_TICK)
            } else {
                HapticSignal.OneShot(5L)
            }
        }

        HapticEvent.PrimaryAction -> {
            if (sdkInt >= android.os.Build.VERSION_CODES.Q) {
                HapticSignal.Predefined(android.os.VibrationEffect.EFFECT_CLICK)
            } else {
                HapticSignal.OneShot(20L)
            }
        }

        HapticEvent.Success -> {
            if (sdkInt >= android.os.Build.VERSION_CODES.Q) {
                HapticSignal.Predefined(android.os.VibrationEffect.EFFECT_DOUBLE_CLICK)
            } else {
                HapticSignal.Waveform(longArrayOf(0L, 50L, 100L, 50L))
            }
        }

        HapticEvent.Error -> HapticSignal.Waveform(longArrayOf(0L, 50L, 100L, 50L))
        HapticEvent.Notification -> {
            if (sdkInt >= android.os.Build.VERSION_CODES.Q) {
                HapticSignal.Predefined(android.os.VibrationEffect.EFFECT_TICK)
            } else {
                HapticSignal.OneShot(5L)
            }
        }
    }
}
