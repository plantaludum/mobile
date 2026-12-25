package org.plantaludum.mobileapp.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeviceInfoIosTest {

    @Test
    fun theDeviceStatesItsSystemVersionAndItsModel() {
        val device = installedDeviceInfo().device()

        assertEquals(DevicePlatform.Ios, device.platform)
        assertTrue(device.systemVersion.isNotBlank())
        assertTrue(device.model.isNotBlank())
    }
}
