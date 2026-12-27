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
