package com.stonejuntao.hoyoget.net

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

/**
 * 米游社 DS 签名（还原自原版 2.4.2 / 2.116.0）。
 *
 * 原版把 salt 以 Base64 存放并逐字节 ^0x94 混淆：
 *   client_type 5 → "salt=887a728ba088de91856eaf79299cd017&t="
 *   client_type 2 → "salt=bc36a13efaf2ac7260ae2e9c96b9c033&t="
 * DS = t + "," + r + "," + md5(salt + t + "&r=" + r)
 */
object Ds {
    // 原版 2.4.2 中两段混淆的 salt（Base64）
    const val SALT_CT5_B64 = "5/X44KmsrKP1o6as9vWkrKzw8a2lrKGi8fXyo62mra338KSlo7LgqQ=="
    const val SALT_CT2_B64 = "5/X44Kn296ei9aWn8fL18qb196OmoqT18abxrfetovat96Snp7LgqQ=="

    /** 新版 Passport App 扫码使用的 4X 签名盐值（明文，对应 2.90.1 客户端）。 */
    const val SALT_V4 = "xV8v4Qu54lUKrEYFZkJhB8cuOh9Asafs"

    /** 米游社账号 SDK 2.44 / 2.120.0 使用的 DS2 盐值。 */
    const val SALT_SDK = "JwYDpKvLj6MrMqqYU6jTKF17KNO2PXoS"

    private const val CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    private val random = SecureRandom()

    /** 解码 salt：Base64 解码后每字节 xor 0x94。 */
    fun decodeSalt(b64: String): ByteArray {
        val raw = Base64.decode(b64, Base64.DEFAULT)
        for (i in raw.indices) {
            raw[i] = (raw[i].toInt() xor 0x94).toByte()
        }
        return raw
    }

    fun saltForClientType(clientType: Int): ByteArray =
        decodeSalt(if (clientType == 2) SALT_CT2_B64 else SALT_CT5_B64)

    fun md5Hex(data: ByteArray): String =
        MessageDigest.getInstance("MD5").digest(data).joinToString("") { String.format(Locale.ROOT, "%02x", it) }

    fun md5Hex(text: String): String = md5Hex(text.toByteArray(Charsets.UTF_8))

    /** 生成 DS：t,r,md5。 */
    fun sign(clientType: Int, t: Long = System.currentTimeMillis() / 1000, r: String? = null): String {
        val rr = r ?: buildString {
            repeat(6) { append(CHARS[random.nextInt(CHARS.length)]) }
        }
        val salt = saltForClientType(clientType)
        val md = MessageDigest.getInstance("MD5")
        md.update(salt)
        md.update(t.toString().toByteArray(Charsets.UTF_8))
        md.update("&r=".toByteArray(Charsets.UTF_8))
        md.update(rr.toByteArray(Charsets.UTF_8))
        val hex = md.digest().joinToString("") { String.format(Locale.ROOT, "%02x", it) }
        return "$t,$rr,$hex"
    }

    /**
     * 新版 Passport App 扫码 DS（4X）：
     *   DS = t + "," + r + "," + md5("salt=<SALT_V4>&t=<t>&r=<r>&b=<body>&q=")
     * 其中 body 必须与实际发送的请求体字节完全一致（例如 "{}" 或 {"ticket":"..."}）。
     */
    fun signV4(body: String, t: Long = System.currentTimeMillis() / 1000, r: String? = null): String =
        signWithBody(SALT_V4, body, t, r)

    /**
     * 账号 SDK（2.120.0 / 2.44.0）DS2：
     *   md5("salt=<SALT_SDK>&t=<t>&r=<r>&b=<bodyJson>&q=<query>")
     * 用于 /account/ma-cn-session/app/exchange 与 getCookieAccountInfoBySToken。
     */
    fun signSdk(
        bodyJson: String = "{}",
        query: String = "",
        t: Long = System.currentTimeMillis() / 1000,
        r: String? = null,
    ): String = signWithBody(SALT_SDK, bodyJson, t, r, query)

    private fun signWithBody(
        salt: String,
        body: String,
        t: Long,
        r: String?,
        query: String = "",
    ): String {
        val rr = r ?: (100000 + random.nextInt(100001)).toString()
        val text = "salt=$salt&t=$t&r=$rr&b=$body&q=$query"
        val hex = md5Hex(text.toByteArray(Charsets.UTF_8))
        return "$t,$rr,$hex"
    }

    /** 原版随机 10 位数字（设备 fp 种子 / 随机 ID 等）。 */
    fun randomDigits(length: Int = 10): String = buildString {
        repeat(length) { append(random.nextInt(10)) }
    }

    fun randomUuid(): String = java.util.UUID.randomUUID().toString()
}