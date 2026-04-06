package com.remodex.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt

data class BiometricAvailability(
    val isAvailable: Boolean,
    val errorCode: Int? = null,
    val message: String? = null,
)

internal fun biometricAvailabilityFrom(resultCode: Int): BiometricAvailability {
    return when (resultCode) {
        BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability(isAvailable = true)
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricAvailability(
            isAvailable = false,
            errorCode = BiometricPrompt.ERROR_HW_NOT_PRESENT,
            message = "Biometric hardware is not available on this device.",
        )

        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricAvailability(
            isAvailable = false,
            errorCode = BiometricPrompt.ERROR_HW_UNAVAILABLE,
            message = "Biometric hardware is temporarily unavailable.",
        )

        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability(
            isAvailable = false,
            errorCode = BiometricPrompt.ERROR_NO_BIOMETRICS,
            message = "No biometric credentials are enrolled on this device.",
        )

        BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricAvailability(
            isAvailable = false,
            errorCode = BiometricPrompt.ERROR_SECURITY_UPDATE_REQUIRED,
            message = "A security update is required before biometrics can be used.",
        )

        BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED -> BiometricAvailability(
            isAvailable = false,
            errorCode = BiometricPrompt.ERROR_NO_BIOMETRICS,
            message = "Biometric authentication is not supported on this device.",
        )

        BiometricManager.BIOMETRIC_STATUS_UNKNOWN -> BiometricAvailability(
            isAvailable = false,
            errorCode = BiometricPrompt.ERROR_HW_UNAVAILABLE,
            message = "Biometric availability could not be confirmed right now.",
        )

        else -> BiometricAvailability(
            isAvailable = false,
            errorCode = BiometricPrompt.ERROR_HW_UNAVAILABLE,
            message = "Biometric authentication is unavailable right now.",
        )
    }
}
