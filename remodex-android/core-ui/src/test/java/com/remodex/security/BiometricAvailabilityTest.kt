package com.remodex.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BiometricAvailabilityTest {
    @Test
    fun `success reports biometrics available`() {
        val availability = biometricAvailabilityFrom(BiometricManager.BIOMETRIC_SUCCESS)

        assertTrue(availability.isAvailable)
        assertEquals(null, availability.errorCode)
    }

    @Test
    fun `none enrolled reports recoverable biometric error`() {
        val availability = biometricAvailabilityFrom(BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED)

        assertFalse(availability.isAvailable)
        assertEquals(BiometricPrompt.ERROR_NO_BIOMETRICS, availability.errorCode)
        assertEquals("No biometric credentials are enrolled on this device.", availability.message)
    }

    @Test
    fun `hardware unavailable reports temporary error`() {
        val availability = biometricAvailabilityFrom(BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE)

        assertFalse(availability.isAvailable)
        assertEquals(BiometricPrompt.ERROR_HW_UNAVAILABLE, availability.errorCode)
    }
}
