package com.mhmdwaelanwr.keyviora

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceProfileTest {
    @Test fun recognizesOppoAndRealmeAcrossBrandVariants() {
        assertEquals(DeviceProfile.Family.COLOR_OS, DeviceProfile.family("OPPO", "oppo"))
        assertEquals(DeviceProfile.Family.REALME, DeviceProfile.family("OPPO", "realme"))
        assertEquals(DeviceProfile.Family.REALME, DeviceProfile.family("realme", "realme"))
    }

    @Test fun retainsHonorAndGenericAndroidSupport() {
        assertEquals(DeviceProfile.Family.HONOR, DeviceProfile.family("HONOR", "Honor"))
        assertEquals(DeviceProfile.Family.ANDROID, DeviceProfile.family("Google", "google"))
    }
}
