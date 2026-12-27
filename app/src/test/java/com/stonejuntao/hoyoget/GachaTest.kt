package com.stonejuntao.hoyoget

import com.stonejuntao.hoyoget.adb.GachaLinkParser
import com.stonejuntao.hoyoget.core.GameRole
import com.stonejuntao.hoyoget.net.GachaUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 抽卡链接拼装（逐字对齐原版 e91.a）与链接正则（原版 nx.a）。 */
class GachaTest {

    private val genshinRole = GameRole("hk4e_cn", "100000001", "旅行者", 60, "cn_gf01", "天空岛")
    private val zzzRole = GameRole("nap_cn", "100000002", "法厄同", 50, "prod_gf_cn", "新艾利都")
    private val hsrRole = GameRole("hkrpg_cn", "100000003", "开拓者", 70, "prod_gf_cn", "星际和平公司")

    @Test
    fun authKeyEncodingReplacesPlusSlashEquals() {
        assertEquals("a%2Bb%2Fc%3D", GachaUrl.encodeAuthKey("a+b/c="))
        assertEquals("nochange123", GachaUrl.encodeAuthKey("nochange123"))
    }

    @Test
    fun genshinUrlMatchesOriginalFormatExactly() {
        val url = GachaUrl.build(genshinRole, "abc+def/ghi=")!!
        val expected = "https://public-operation-hk4e.mihoyo.com/gacha_info/api/getGachaLog" +
            "?win_mode=fullscreen&no_joypad_close=1&authkey_ver=1&sign_type=2&auth_appid=webview_gacha" +
            "&init_type=301&lang=zh-cn&device_type=mobile&plat_type=android&region=cn_gf01&authkey=abc%2Bdef%2Fghi%3D" +
            "&game_biz=hk4e_cn&gacha_type=301&page=1&size=5&end_id=0"
        assertEquals(expected, url)
    }

    @Test
    fun zzzUrlMatchesOriginalFormatExactly() {
        val url = GachaUrl.build(zzzRole, "KEY+1/2=")!!
        val expected = "https://public-operation-nap.mihoyo.com/common/gacha_record/api/getGachaLog" +
            "?authkey_ver=1&sign_type=2&auth_appid=webview_gacha&win_mode=fullscreen&font_thickness_mode=1" +
            "&init_log_gacha_type=2001&init_log_gacha_base_type=2&ui_layout=&button_mode=default" +
            "&plat_type=android&is_gacha=1&no_joypad_close=1&authkey=KEY%2B1%2F2%3D&lang=zh-cn&region=prod_gf_cn" +
            "&game_biz=nap_cn&page=1&size=5&gacha_type=2001&real_gacha_type=2&end_id="
        assertEquals(expected, url)
    }

    @Test
    fun unsupportedGameBizReturnsNull() {
        assertNull(GachaUrl.build(hsrRole, "key"))
    }

    @Test
    fun parsesUrlFromRealisticLogcatLine() {
        val line = "11-06 12:00:00.000  1234  1234 I OpenGLRenderer: " +
            "https://public-operation-hk4e.mihoyo.com/gacha_info/api/getGachaLog?win_mode=fullscreen&authkey=abc%2Bdef&game_biz=hk4e_cn&gacha_type=301&page=1"
        assertEquals(
            "https://public-operation-hk4e.mihoyo.com/gacha_info/api/getGachaLog?win_mode=fullscreen&authkey=abc%2Bdef&game_biz=hk4e_cn&gacha_type=301&page=1",
            GachaLinkParser.findUrl(line),
        )
    }

    @Test
    fun parsesAllSupportedHostFamilies() {
        val urls = listOf(
            "https://webstatic.mihoyo.com/x/gacha?a=1&authkey=k1",
            "https://webstatic-sea.hoyoverse.com/x/gacha?a=1&authkey=k2",
            "https://hk4e-api.mihoyo.com/x/gacha?a=1&authkey=k3",
            "https://hk4e-api-os.hoyoverse.com/x/gacha?a=1&authkey=k4",
            "https://api-takumi.mihoyo.com/x/gacha?a=1&authkey=k5",
            "https://api-os-takumi.hoyoverse.com/x/gacha?a=1&authkey=k6",
            "https://gs.mihoyo.com/x/gacha?a=1&authkey=k7",
            "https://public-operation-hk4e.mihoyo.com/x/gacha?a=1&authkey=k8",
            "https://public-operation-hkrpg.mihoyo.com/x/gacha?a=1&authkey=k9",
            "https://public-operation-nap.mihoyo.com/x/gacha?a=1&authkey=k10",
            "https://aki-gm-resources.aki-game.com/x/gacha?a=1",
            "https://aki-gm-resources-oversea.aki-game.net/x/gacha?a=1",
        )
        urls.forEach { u ->
            assertEquals("failed for $u", u, GachaLinkParser.findUrl("prefix $u suffix"))
            assertEquals("failed in text for $u", u, GachaLinkParser.findUrlInText("line1\n$u\nline3"))
        }
    }

    @Test
    fun rejectsNonMatchingUrls() {
        assertNull(GachaLinkParser.findUrl("https://example.com/gacha?authkey=1"))
        assertNull(GachaLinkParser.findUrl("http://public-operation-hk4e.mihoyo.com/gacha?authkey=1"))
        assertNull(GachaLinkParser.findUrl("https://public-operation-hk4e.mihoyo.com/api/getGachaLog?region=cn_gf01"))
        assertNull(GachaLinkParser.findUrlInText("no link here at all"))
    }

    @Test
    fun trimsTrailingQuotesAndSemicolons() {
        val url = "https://public-operation-nap.mihoyo.com/common/gacha_record/api/getGachaLog?authkey=abc&game_biz=nap_cn"
        assertEquals(url, GachaLinkParser.findUrl("\"$url\";"))
        assertTrue(GachaLinkParser.findUrl("$url)") == url)
    }
}
