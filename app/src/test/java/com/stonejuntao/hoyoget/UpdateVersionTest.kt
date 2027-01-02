package com.stonejuntao.hoyoget

import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.net.BackendApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {
    @Test
    fun versionCodeRuleMatchesOriginal() {
        // 原版 2.4.2 → 2004002；液态玻璃版 2.5.0 → 2005000
        assertEquals(2004002, BackendApi.parseVersionCode("2.4.2"))
        assertEquals(2005000, BackendApi.parseVersionCode("v2.5.0"))
        assertEquals(2005001, BackendApi.parseVersionCode("2.5.1-rc1"))
        assertEquals(2005002, BackendApi.parseVersionCode("v2.5.2"))
        assertEquals(2005003, BackendApi.parseVersionCode("v2.5.3"))
        assertEquals(2005004, BackendApi.parseVersionCode("v2.5.4"))
        assertEquals(0, BackendApi.parseVersionCode("abc"))
    }

    @Test
    fun currentVersionIsLiquidGlassBuild() {
        assertEquals("2.5.4", AppInfo.VERSION_NAME)
        assertEquals(2005004, AppInfo.VERSION_CODE)
        assertFalse(com.stonejuntao.hoyoget.core.UpdateInfo(versionName = "2.5.4", versionCode = 2005004).hasUpdate(AppInfo.VERSION_CODE))
        assertTrue(com.stonejuntao.hoyoget.core.UpdateInfo(versionName = "2.6.0", versionCode = 2006000).hasUpdate(AppInfo.VERSION_CODE))
    }
}
