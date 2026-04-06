package com.remodex.ui.components.camera

internal enum class CameraPermissionState {
    Granted,
    RequestPermission,
    ShowRationale,
    DeniedPermanently,
}

internal fun resolveCameraPermissionState(
    hasPermission: Boolean,
    hasRequestedPermission: Boolean,
    shouldShowRationale: Boolean,
): CameraPermissionState {
    if (hasPermission) {
        return CameraPermissionState.Granted
    }

    if (!hasRequestedPermission) {
        return CameraPermissionState.RequestPermission
    }

    return if (shouldShowRationale) {
        CameraPermissionState.ShowRationale
    } else {
        CameraPermissionState.DeniedPermanently
    }
}
