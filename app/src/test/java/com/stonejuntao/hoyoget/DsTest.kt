package com.stonejuntao.hoyoget

import com.stonejuntao.hoyoget.net.Ds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.security.MessageDigest
import java.util.Locale

/** DS 签名：salt 解码与 md5 拼接必须与原版 2.4.2 完全一致。 */
@RunWith(RobolectricTestRunner::class)
class DsTest {

    private fun md5(s: String): String =
        MessageDigest.getInstance("MD5").digest(s.toByteArray(Charsets.UTF_8))
            .joinToString("") { String.format(Locale.ROOT, "%02x", it) }

    @Test
    fun saltDecodesToOriginalStrings() {
        assertEquals("salt=887a728ba088de91856eaf79299cd017&t=", String(Ds.saltForClientType(5)))
        assertEquals("salt=bc36a13efaf2ac7260ae2e9c96b9c033&t=", String(Ds.saltForClientType(2)))
        assertEquals("salt=887a728ba088de91856eaf79299cd017&t=", String(Ds.saltForClientType(3)))
    }

    @Test
    fun signMatchesManualMd5ForClientType5() {
        val t = 1700000000L
        val r = "AbC123"
        val expect = "1700000000,AbC123," + md5("salt=887a728ba088de91856eaf79299cd017&t=1700000000&r=AbC123")
        assertEquals(expect, Ds.sign(5, t, r))
    }

    @Test
    fun signMatchesManualMd5ForClientType2() {
        val t = 1700000000L
        val r = "xY9z01"
        val expect = "1700000000,xY9z01," + md5("salt=bc36a13efaf2ac7260ae2e9c96b9c033&t=1700000000&r=xY9z01")
        assertEquals(expect, Ds.sign(2, t, r))
    }

    @Test
    fun signV4MatchesFixedVectorForQrBody() {
        val body = """{"ticket":"abc"}"""
        val ds = Ds.signV4(body, 1700000000L, "123456")
        // md5("salt=xV8v4Qu54lUKrEYFZkJhB8cuOh9Asafs&t=1700000000&r=123456&b={\"ticket\":\"abc\"}&q=")
        assertEquals("1700000000,123456,e04267a3f6dd002d456bca00657ce838", ds)
    }

    @Test
    fun signSdkMatchesFixedVectorForTokenExchange() {
        val body = """{"dst_token_type":2,"mid":"1","src_token":{"token":"x","token_type":1}}"""
        assertEquals(
            "1700000000,123456,73ea19ad39b49bb607b5b6ee216fd5eb",
            Ds.signSdk(body, "", 1700000000L, "123456"),
        )
    }

    @Test
    fun signV4UsesActualBodyAndSixDigitNonce() {
        assertEquals(
            "1700000000,123456," + md5("""salt=xV8v4Qu54lUKrEYFZkJhB8cuOh9Asafs&t=1700000000&r=123456&b={}&q="""),
            Ds.signV4("{}", 1700000000L, "123456"),
        )
        val parts = Ds.signV4("{}").split(",")
        assertEquals(3, parts.size)
        assertEquals(6, parts[1].length)
        assertTrue(parts[1].all { it.isDigit() })
        assertEquals(32, parts[2].length)
    }

    @Test
    fun signProducesExpectedFormat() {
        val before = System.currentTimeMillis() / 1000
        val s = Ds.sign(5)
        val after = System.currentTimeMillis() / 1000
        val parts = s.split(",")
        assertEquals(3, parts.size)
        val t = parts[0].toLong()
        assertTrue("timestamp $t not in [$before, $after]", t in before..after)
        assertEquals(6, parts[1].length)
        assertTrue(parts[1].all { it.isLetterOrDigit() })
        assertEquals(32, parts[2].length)
        assertTrue(parts[2].all { it in '0'..'9' || it in 'a'..'f' })
    }
}
