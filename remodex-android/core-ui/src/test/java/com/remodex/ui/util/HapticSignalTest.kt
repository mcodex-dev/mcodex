package com.remodex.ui.util

import android.os.Build
import android.os.VibrationEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticSignalTest {
    @Test
    fun `selection uses predefined tick on modern android`() {
        val signal = resolveHapticSignal(HapticEvent.Selection, Build.VERSION_CODES.Q)

        assertEquals(HapticSignal.Predefined(VibrationEffect.EFFECT_TICK), signal)
    }

    @Test
    fun `primary action falls back to one shot below q`() {
        val signal = resolveHapticSignal(HapticEvent.PrimaryAction, Build.VERSION_CODES.P)

        assertEquals(HapticSignal.OneShot(20L), signal)
    }

    @Test
    fun `error always uses waveform`() {
        val signal = resolveHapticSignal(HapticEvent.Error, Build.VERSION_CODES.UPSIDE_DOWN_CAKE)

        assertTrue(signal is HapticSignal.Waveform)
        assertTrue((signal as HapticSignal.Waveform).timings.contentEquals(longArrayOf(0L, 50L, 100L, 50L)))
    }
}
