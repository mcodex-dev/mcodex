package com.remodex.ui.components.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class CameraPermissionStateTest {
    @Test
    fun `granted permission returns granted state`() {
        assertEquals(
            CameraPermissionState.Granted,
            resolveCameraPermissionState(
                hasPermission = true,
                hasRequestedPermission = true,
                shouldShowRationale = false,
            ),
        )
    }

    @Test
    fun `first launch requests permission`() {
        assertEquals(
            CameraPermissionState.RequestPermission,
            resolveCameraPermissionState(
                hasPermission = false,
                hasRequestedPermission = false,
                shouldShowRationale = false,
            ),
        )
    }

    @Test
    fun `denied permission with rationale is recoverable`() {
        assertEquals(
            CameraPermissionState.ShowRationale,
            resolveCameraPermissionState(
                hasPermission = false,
                hasRequestedPermission = true,
                shouldShowRationale = true,
            ),
        )
    }

    @Test
    fun `denied permission without rationale opens settings path`() {
        assertEquals(
            CameraPermissionState.DeniedPermanently,
            resolveCameraPermissionState(
                hasPermission = false,
                hasRequestedPermission = true,
                shouldShowRationale = false,
            ),
        )
    }
}
