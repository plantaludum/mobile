package org.plantaludum.mobileapp.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeviceInfoAndroidTest {

    @Test
    fun theDeviceStatesItsSystemVersionAndItsModel() {
        val device = installedDeviceInfo().device()

        assertEquals(DevicePlatform.Android, device.platform)
        assertTrue(device.systemVersion.isNotBlank())
        assertTrue(device.model.isNotBlank())
    }
}
