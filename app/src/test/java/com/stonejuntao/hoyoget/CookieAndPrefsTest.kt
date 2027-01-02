package com.stonejuntao.hoyoget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.stonejuntao.hoyoget.core.Announcement
import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.core.CookieExport
import com.stonejuntao.hoyoget.core.GameRole
import com.stonejuntao.hoyoget.core.Prefs
import com.stonejuntao.hoyoget.core.UserAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CookieAndPrefsTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun cookieExportMatchesOriginalFormat() {
        val expected = "stoken=TOK;mid=123;stmid=123;stmid_v2=123;ltmid=123;ltmid_v2=123;" +
            "stuid=456;stuid_v2=456;ltuid=456;ltuid_v2=456;account_id=456;account_id_v2=456;"
        assertEquals(expected, CookieExport.build("123", "TOK", "456"))
    }

    @Test
    fun prefsDefaultsMatchOriginal() {
        val p = Prefs(context)
        p.clearAll()
        assertEquals("x", p.mid)
        assertEquals("x", p.stoken)
        assertEquals(0, p.getUrlCount)
        assertFalse(p.showUrl)          // showUrlSwitchState 默认 false
        assertTrue(p.jumpToWx)          // jumpToWxSwitchState 默认 true
        assertTrue(p.showDonateTip)     // showDonateTip 默认 true
        assertEquals(0, p.defaultPage)
        assertEquals(0, p.adbExecMode)
        assertEquals(0, p.adbExecMethod)
        assertEquals(0, p.theme)        // 跟随系统（液态玻璃版默认）
        assertEquals(3, p.accentMode)   // 跟随系统主题
        assertEquals(Prefs.DEFAULT_ACCENT, p.accentColor)
        assertEquals(1f, p.rgbSpeed, 0.0001f)
        assertEquals(0.2f, p.cardAlphaNormal, 0.0001f)
        assertEquals(0.55f, p.cardAlphaBg, 0.0001f)
        assertEquals("", p.bgImagePath)
        assertTrue(p.bgImageDark)
        assertEquals(-1, p.privacyVersion)
        assertEquals(AppInfo.VERSION_CODE, p.ignoreAppver)
    }

    @Test
    fun prefsPersistAcrossInstances() {
        val p = Prefs(context)
        p.clearAll()
        p.mid = "1001"
        p.stoken = "st-abc"
        p.showUrl = true
        p.jumpToWx = false
        p.showDonateTip = false
        p.defaultPage = 2
        p.adbExecMode = 1
        p.adbExecMethod = 1
        p.theme = 1
        p.accentMode = 1
        p.accentColor = 0xFF51A7E0L
        p.rgbSpeed = 2.5f
        p.cardAlphaNormal = 0.4f
        p.cardAlphaBg = 0.7f
        p.bgImagePath = "/data/bg.img"
        p.bgImageColor = 0xFF123456L
        p.getUrlCount = 7
        p.privacyVersion = AppInfo.PRIVACY_VERSION
        p.userList = "[]"

        val q = Prefs(context)
        assertEquals("1001", q.mid)
        assertEquals("st-abc", q.stoken)
        assertTrue(q.showUrl)
        assertFalse(q.jumpToWx)
        assertFalse(q.showDonateTip)
        assertEquals(2, q.defaultPage)
        assertEquals(1, q.adbExecMode)
        assertEquals(1, q.adbExecMethod)
        assertEquals(1, q.theme)
        assertEquals(1, q.accentMode)
        assertEquals(0xFF51A7E0L, q.accentColor)
        assertEquals(2.5f, q.rgbSpeed, 0.0001f)
        assertEquals(0.4f, q.cardAlphaNormal, 0.0001f)
        assertEquals(0.7f, q.cardAlphaBg, 0.0001f)
        assertEquals("/data/bg.img", q.bgImagePath)
        assertEquals(0xFF123456L, q.bgImageColor)
        assertEquals(7, q.getUrlCount)
        assertEquals(AppInfo.PRIVACY_VERSION, q.privacyVersion)
    }

    @Test
    fun resetThemeAndClearAllWork() {
        val p = Prefs(context)
        p.clearAll()
        p.theme = 1
        p.accentMode = 2
        p.cardAlphaNormal = 0.9f
        p.cardAlphaBg = 0.9f
        p.bgImagePath = "/x"
        p.bgImageColor = 0xFF000000L
        p.resetThemeToDefault()
        assertEquals(0, p.theme)
        assertEquals(3, p.accentMode)
        assertEquals(0.2f, p.cardAlphaNormal, 0.0001f)
        assertEquals(0.55f, p.cardAlphaBg, 0.0001f)
        assertEquals("", p.bgImagePath)
        assertEquals(0L, p.bgImageColor)

        p.mid = "42"
        p.clearAll()
        assertEquals("x", p.mid)
        assertEquals("x", p.stoken)
    }

    @Test
    fun userAccountJsonRoundTrip() {
        val users = listOf(
            UserAccount("1001", "tok1", "旅行者", "https://img/1.png", "4567", "ck1"),
            UserAccount("1002", "tok2", "开拓者", "", "4568", ""),
        )
        val raw = UserAccount.listToJson(users)
        assertEquals(users, UserAccount.listFromJson(raw))
        assertTrue(UserAccount.listFromJson("not json").isEmpty())
        assertTrue(UserAccount.listFromJson("""[{"mid":"","stoken":"x"}]""").isEmpty())
        assertTrue(UserAccount.listFromJson("""[{"mid":"1","stoken":""}]""").isEmpty())
    }

    @Test
    fun gameRoleJsonRoundTripAndName() {
        val roles = listOf(
            GameRole("hk4e_cn", "100000001", "旅行者", 60, "cn_gf01", "天空岛", "1001"),
            GameRole("nap_cn", "100000002", "法厄同", 50, "prod_gf_cn", "新艾利都", "1001"),
        )
        val raw = GameRole.listToJson(roles)
        assertEquals(roles, GameRole.listFromJson(raw))
        assertEquals("原神", roles[0].gameName)
        assertEquals("绝区零", roles[1].gameName)
        assertEquals("崩坏：星穹铁道", GameRole("hkrpg_cn", "1", "", 1, "", "").gameName)
    }

    @Test
    fun appInfoConstantsMatchOriginal242() {
        assertEquals("2.5.2", AppInfo.VERSION_NAME)
        assertEquals(2005002, AppInfo.VERSION_CODE)
        assertEquals("小伙伴", AppInfo.DEVELOPER_NAME)
        assertEquals("Mozilla/5.0 miHoYoBBS/2.116.0 HoYoGet/2.4.2", AppInfo.UA)
        assertEquals("bll8iq97cem8", AppInfo.APP_ID_BBS)
        assertEquals("bll8iq97cem8", AppInfo.APP_ID_QR)
        assertEquals("2.90.1", AppInfo.QR_APP_VERSION)
        assertEquals("Mozilla/5.0 miHoYoBBS/2.90.1 Capture/2.2.0", AppInfo.QR_UA)
        assertEquals("https://ys.mihoyo.com/cloud/#/", com.stonejuntao.hoyoget.core.CloudGame.GENSHIN.defaultUrl)
        assertEquals("https://sr.mihoyo.com/cloud/#/", com.stonejuntao.hoyoget.core.CloudGame.STAR_RAIL.defaultUrl)
        // 编译期常量回归保护
        val a = Announcement()
        assertEquals("", a.title)
    }
}
