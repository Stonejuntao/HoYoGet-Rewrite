package com.stonejuntao.hoyoget

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.stonejuntao.hoyoget.core.Prefs
import com.stonejuntao.hoyoget.net.PassportApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PassportApiTest {

    private fun api(): PassportApi {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        val prefs = Prefs(ctx)
        prefs.clearAll()
        return PassportApi(ctx, prefs)
    }

    @Test
    fun parseCookieSupportsCommonKeyVariants() {
        val a = api()
        assertEquals("100" to "tok", a.parseCookie("stoken=tok; mid=100"))
        assertEquals("100" to "tok", a.parseCookie("mid=100;stoken=tok;"))
        assertEquals("200" to "ltoken1", a.parseCookie("ltoken=ltoken1; ltuid=200"))
        assertEquals("300" to "ct1", a.parseCookie("account_id=300; cookie_token=ct1"))
        assertEquals("400" to "v2tok", a.parseCookie("ltmid_v2=400; ltoken_v2=v2tok"))
        assertEquals("500" to "ctok2", a.parseCookie("ltuid_v2=500; cookie_token_v2=ctok2"))
        // 换行分隔
        assertEquals("600" to "tok6", a.parseCookie("mid=600\nstoken=tok6"))
        // 大小写键名
        assertEquals("700" to "tok7", a.parseCookie("Mid=700; Stoken=tok7"))
    }

    @Test
    fun parseCookieRejectsIncompleteInput() {
        val a = api()
        assertNull(a.parseCookie(""))
        assertNull(a.parseCookie("stoken=onlytoken"))
        assertNull(a.parseCookie("mid=onlymid"))
        assertNull(a.parseCookie("foo=bar; baz=qux"))
        assertNull(a.parseCookie("mid=; stoken="))
    }

    @Test
    fun parseAigisParsesGeetestV4Challenge() {
        val a = api()
        val header = """{"session_id":"sid-001","data":"{\"success\":1,\"use_v4\":true,\"gt\":\"gt-key-1\",\"risk_type\":\"risk-1\"}"}"""
        val ch = a.parseAigis(mapOf("X-Rpc-Aigis" to header))
        assertNotNull(ch)
        assertEquals("sid-001", ch!!.sessionId)
        assertEquals("gt-key-1", ch.gt)
        assertEquals("risk-1", ch.riskType)
        // 头名大小写不敏感
        assertNotNull(a.parseAigis(mapOf("x-rpc-aigis" to header)))
    }

    @Test
    fun parseAigisRejectsInvalidHeaders() {
        val a = api()
        assertNull(a.parseAigis(emptyMap()))
        assertNull(a.parseAigis(mapOf("X-Rpc-Aigis" to "not-json")))
        assertNull(a.parseAigis(mapOf("X-Rpc-Aigis" to """{"session_id":"s","data":"{\"success\":0}"}""")))
        assertNull(a.parseAigis(mapOf("X-Rpc-Aigis" to """{"session_id":"s","data":"{\"success\":1,\"use_v4\":false,\"gt\":\"g\"}"}""")))
    }

    @Test
    fun aigisHeaderIsSessionSemicolonBase64NoWrap() {
        val a = api()
        val validate = """{"lot_number":"abc","captcha_output":"def","pass_token":"ghi","gen_time":"123","captcha_id":"cid"}"""
        val h = a.aigisHeader("sid-9", validate)
        val parts = h.split(";")
        assertEquals(2, parts.size)
        assertEquals("sid-9", parts[0])
        assertTrue("Base64 不应包含换行", !parts[1].contains("\n"))
        val decoded = String(Base64.decode(parts[1], Base64.NO_WRAP), Charsets.UTF_8)
        assertEquals(validate, decoded)
    }

    @Test
    fun pickQrStokenSelectsTokenType1AndMid() {
        val a = api()
        val data = org.json.JSONObject(
            """{"status":"Confirmed","tokens":[{"token_type":4,"token":"cookie-tok"},{"token_type":1,"token":"stoken-v2"}],"user_info":{"mid":"123456"}}"""
        )
        val picked = a.pickQrStoken(data)
        assertNotNull(picked)
        assertEquals("stoken-v2", picked!!.first)
        assertEquals("123456", picked.second)
    }

    @Test
    fun pickQrStokenRejectsMissingStokenOrMid() {
        val a = api()
        assertNull(a.pickQrStoken(org.json.JSONObject("""{"tokens":[{"token_type":4,"token":"x"}],"user_info":{"mid":"1"}}""")))
        assertNull(a.pickQrStoken(org.json.JSONObject("""{"tokens":[{"token_type":1,"token":"s"}],"user_info":{}}""")))
        assertNull(a.pickQrStoken(org.json.JSONObject("""{"status":"Created"}""")))
    }

    @Test
    fun qrExpiredDetectionCoversLegacyAndNewCodesAndMessages() {
        assertTrue(PassportApi.isQrExpired(-3501, ""))
        assertTrue(PassportApi.isQrExpired(-106, ""))
        assertTrue(PassportApi.isQrExpired(-1, "二维码已过期"))
        assertTrue(PassportApi.isQrExpired(-1, "二维码已失效，请重新获取"))
        assertTrue(PassportApi.isQrExpired(-1, "QRCode expired"))
        assertEquals(false, PassportApi.isQrExpired(-1, "请求频繁"))
        assertEquals(false, PassportApi.isQrExpired(0, ""))
    }

    @Test
    fun rsaEncryptionIsNoWrapPkcs1AndRandomized() {
        val a = api()
        val c1 = a.rsa("13800138000")
        val c2 = a.rsa("13800138000")
        assertNotEquals("13800138000", c1)
        assertEquals("Base64 不应包含换行", c1, c1.replace("\n", ""))
        assertTrue(c1.length > 100)
        assertNotEquals("PKCS1 随机填充应使两次密文不同", c1, c2)
        // 可被 Base64 正常解码
        val raw = Base64.decode(c1, Base64.NO_WRAP)
        assertEquals(128, raw.size) // 1024 位 RSA 密文 128 字节
    }
}
