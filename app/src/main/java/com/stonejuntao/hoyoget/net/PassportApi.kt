package com.stonejuntao.hoyoget.net

import android.content.Context
import android.util.Base64
import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.core.Prefs
import org.json.JSONObject
import java.net.URLEncoder
import java.security.KeyFactory
import java.security.spec.X509EncodedKeySpec
import java.util.UUID
import javax.crypto.Cipher

/**
 * 米哈游 passport 登录接口（对照原版 i70 / za / m71，并适配 2026 年底官方登录升级）。
 *
 * 2027-01 实测：
 * - 旧 `ddxf5dufpuyo` 扫码已下线，米游社扫码会提示“请使用最新的网页来登录”；
 *   现改用与米游社 App 同 app_id（bll8iq97cem8）的新版 Passport App 扫码流程
 *   （client_type=3、2.90.1 版本头、4X DS 签名），确认后仍直接返回 stoken（token_type=1）。
 * - 短信登录 `captcha` 必须明文提交（RSA 加密会被服务端判为“验证码错误” -3205）；
 *   仅 mobile 与 area_code 需要 RSA 加密。
 *
 * 注意：账号 SDK 接口（loginByPassword / loginByMobileCaptcha / createLoginCaptcha /
 * createQRLogin / queryQRLoginStatus / getCookieAccountInfoBySToken）不发普通 DS，
 * 仅新版扫码使用 4X DS；DS 还用于 api-takumi 的绑定接口。
 */
class PassportApi(private val context: Context, private val prefs: Prefs) {

    data class LoginResult(
        val stoken: String,
        val mid: String,
        val nickname: String = "",
        val uid: String = "",
        val avatar: String = "",
    )

    data class QrTicket(val url: String, val ticket: String)

    enum class QrState { INIT, SCANNED, CONFIRMED, EXPIRED, ERROR }

    data class QrStatus(
        val state: QrState,
        val stoken: String = "",
        val mid: String = "",
        val message: String = "",
    )

    data class AigisChallenge(val sessionId: String, val gt: String, val riskType: String)

    sealed interface SmsResult {
        data object Sent : SmsResult
        data class NeedAigis(val challenge: AigisChallenge) : SmsResult
        data class Failed(val message: String) : SmsResult
    }

    sealed interface PasswordResult {
        data class Success(val stoken: String, val mid: String) : PasswordResult
        data class NeedAigis(val challenge: AigisChallenge) : PasswordResult
        data class Failed(val message: String, val code: Int) : PasswordResult
    }

    data class AccountProfile(val uid: String, val nickname: String, val avatar: String)

    private val deviceId: String get() = DeviceFp.deviceId(context, prefs)
    private val deviceFp: String get() = DeviceFp.ensure(context, prefs)
    /** 账号 SDK 请求头里的 x-rpc-lifecycle_id，每个进程一个即可。 */
    private val lifecycleId: String by lazy { UUID.randomUUID().toString() }

    // ---------------- 公共请求头（严格对齐原版 / 新版账号 SDK） ----------------

    /** 账号 SDK 2.120.0 / 2.44.0 的公共头（用于 token 交换、账号资料查询）。 */
    private fun sdkHeaders(): MutableMap<String, String> {
        fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
        return mutableMapOf(
            "x-rpc-app_id" to AppInfo.APP_ID_BBS,
            "x-rpc-client_type" to "2",
            "x-rpc-device_id" to enc(deviceId),
            "x-rpc-device_fp" to enc(deviceFp),
            "x-rpc-device_name" to enc(DeviceFp.deviceName()),
            "x-rpc-device_model" to enc(DeviceFp.deviceModel()),
            "x-rpc-sys_version" to enc(AppInfo.SYS_VERSION),
            "x-rpc-game_biz" to "bbs_cn",
            "x-rpc-app_version" to "2.120.0",
            "x-rpc-sdk_version" to "2.44.0",
            "x-rpc-lifecycle_id" to lifecycleId,
            "x-rpc-account_version" to "2.44.0",
            "Accept" to "application/json",
            "Content-Type" to "application/json",
            "User-Agent" to AppInfo.UA,
        )
    }

    /**
     * 新版 Passport App 扫码请求头（与米游社 App 扫码一致）。
     * 必须带以「实际发送的 body」计算的 4X DS；body 变化时 DS 也要重新计算。
     */
    private fun qrHeaders(body: String): Map<String, String> = mapOf(
        "x-rpc-app_id" to AppInfo.APP_ID_QR,
        "x-rpc-client_type" to "3",
        "x-rpc-device_id" to deviceId,
        "User-Agent" to AppInfo.QR_UA,
        "Content-Type" to "application/json",
        "x-rpc-app_version" to AppInfo.QR_APP_VERSION,
        "x-rpc-sdk_version" to AppInfo.QR_APP_VERSION,
        "x-rpc-account_version" to AppInfo.QR_APP_VERSION,
        "x-rpc-game_biz" to "bbs_cn",
        "DS" to Ds.signV4(body),
    )

    /** 账号 SDK 登录接口的公共 header（原版 v60 / i70）。 */
    private fun accountHeaders(aigis: String? = null): MutableMap<String, String> {
        val m = mutableMapOf(
            "User-Agent" to AppInfo.UA,
            "Accept" to "application/json",
            "Content-Type" to "application/json",
            "x-rpc-app_id" to AppInfo.APP_ID_BBS,
            "x-rpc-device_fp" to deviceFp,
            "x-rpc-device_name" to DeviceFp.deviceName(),
            "x-rpc-device_model" to DeviceFp.deviceModel(),
            "x-rpc-app_version" to AppInfo.MIYOUSHE_APP_VERSION,
            "x-rpc-client_type" to "2",
            "x-rpc-device_id" to deviceId,
            "x-rpc-sdk_version" to AppInfo.ACCOUNT_SDK_VERSION,
            "x-rpc-account_version" to AppInfo.ACCOUNT_SDK_VERSION,
            "x-rpc-sys_version" to AppInfo.SYS_VERSION,
            "x-rpc-game_biz" to "bbs_cn",
        )
        if (aigis != null) m["x-rpc-aigis"] = aigis
        return m
    }

    // ---------------- RSA ----------------

    /**
     * 官方 RSAUtils.encryptByPublicKey：RSA/None/PKCS1Padding + Base64.NO_WRAP。
     * 必须 NO_WRAP，否则 Base64 默认每 76 字符换行，服务端解密失败（-3002）。
     */
    fun rsa(text: String): String {
        val key = KeyFactory.getInstance("RSA").generatePublic(
            X509EncodedKeySpec(Base64.decode(RSA_PUBLIC_KEY, Base64.NO_WRAP))
        )
        val cipher = Cipher.getInstance("RSA/None/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        return Base64.encodeToString(cipher.doFinal(text.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }

    // ---------------- 人机验证 ----------------

    /** 解析响应头 X-Rpc-Aigis（原版 -3101 分支）。 */
    fun parseAigis(headers: Map<String, String>): AigisChallenge? = runCatching {
        val raw = headers.entries.firstOrNull { it.key.equals("X-Rpc-Aigis", true) }?.value ?: return null
        val outer = JSONObject(raw)
        val sessionId = outer.getString("session_id")
        val data = JSONObject(outer.getString("data"))
        if (data.optInt("success") != 1 || !data.optBoolean("use_v4")) return null
        AigisChallenge(sessionId, data.getString("gt"), data.getString("risk_type"))
    }.getOrNull()

    /** x-rpc-aigis = session_id + ";" + Base64(NO_WRAP, validateJson)（原版 zp2）。 */
    fun aigisHeader(sessionId: String, validateJson: String): String =
        sessionId + ";" + Base64.encodeToString(validateJson.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    // ---------------- 扫码登录 ----------------

    fun createQrLogin(): QrTicket {
        val body = JSONObject()
        val raw = body.toString()
        val resp = Http.postJson(
            "https://passport-api.mihoyo.com/account/ma-cn-passport/app/createQRLogin",
            body,
            qrHeaders(raw),
        )
        if (resp.retcode() != 0) throw Http.ApiException(resp.retcode(), resp.message().ifBlank { "获取二维码失败" })
        val data = resp.json.optJSONObject("data") ?: throw Http.ApiException(-1, "二维码响应为空")
        val url = data.optString("url")
        val ticket = data.optString("ticket").ifBlank { ticketFromQrUrl(url) }
        if (url.isBlank() || ticket.isBlank()) throw Http.ApiException(-1, "二维码响应缺少 url 或 ticket")
        return QrTicket(url, ticket)
    }

    fun queryQrStatus(ticket: String): QrStatus {
        val body = JSONObject().put("ticket", ticket)
        val raw = body.toString()
        val resp = Http.postJson(
            "https://passport-api.mihoyo.com/account/ma-cn-passport/app/queryQRLoginStatus",
            body,
            qrHeaders(raw),
        )
        val code = resp.retcode()
        if (isQrExpired(code, resp.message())) return QrStatus(QrState.EXPIRED)
        if (code != 0) return QrStatus(QrState.ERROR, message = resp.message())
        val data = resp.json.optJSONObject("data") ?: return QrStatus(QrState.ERROR, message = "扫码状态响应为空")
        return when (val status = data.optString("status")) {
            "Init", "Created" -> QrStatus(QrState.INIT)
            "Scanned" -> QrStatus(QrState.SCANNED)
            "Confirmed" -> {
                val picked = pickQrStoken(data)
                    ?: return QrStatus(QrState.ERROR, message = "扫码确认成功但未返回登录凭据，请重试")
                QrStatus(state = QrState.CONFIRMED, stoken = picked.first, mid = picked.second)
            }
            "Expired", "Canceled" -> QrStatus(QrState.EXPIRED)
            else -> QrStatus(QrState.ERROR, message = status.ifBlank { "未知扫码状态" })
        }
    }

    /** 从新扫码响应中取 token_type=1 的 stoken（数组里可能先出现其它 token）及配套 mid。 */
    internal fun pickQrStoken(data: JSONObject): Pair<String, String>? {
        val tokens = data.optJSONArray("tokens") ?: return null
        var stoken = ""
        for (i in 0 until tokens.length()) {
            val o = tokens.optJSONObject(i) ?: continue
            val type = if (o.has("token_type")) o.optString("token_type") else o.optString("tokenType")
            if (type == "1" || type == "1.0") {
                val t = o.optString("token")
                if (t.isNotBlank()) {
                    stoken = t
                    break
                }
            }
        }
        val mid = data.optJSONObject("user_info")?.optString("mid").orEmpty()
        if (stoken.isBlank() || mid.isBlank()) return null
        return stoken to mid
    }

    private fun ticketFromQrUrl(url: String): String =
        runCatching { android.net.Uri.parse(url).getQueryParameter("tk").orEmpty() }.getOrDefault("")

    // ---------------- 短信验证码 ----------------

    fun sendSmsCaptcha(mobile: String, aigis: String = ""): SmsResult {
        val body = JSONObject()
            .put("mobile", rsa(mobile))
            .put("area_code", rsa("+86"))
        val headers = accountHeaders(aigis)
        val resp = Http.postJson(
            "https://passport-api.mihoyo.com/account/ma-cn-verifier/verifier/createLoginCaptcha",
            body,
            headers,
        )
        val code = resp.retcode()
        if (code == 0) {
            if (resp.json.optJSONObject("data")?.optBoolean("geetest") == true) {
                val gt = resp.json.optJSONObject("data")?.optJSONObject("geetest")
                val gtId = gt?.optString("gt").orEmpty()
                val risk = gt?.optString("risk_type").orEmpty()
                val sid = gt?.optString("session_id").orEmpty()
                if (gtId.isNotBlank() && sid.isNotBlank()) {
                    return SmsResult.NeedAigis(AigisChallenge(sid, gtId, risk))
                }
            }
            return SmsResult.Sent
        }
        if (code == -3101 && aigis.isBlank()) {
            parseAigis(resp.headers)?.let { return SmsResult.NeedAigis(it) }
        }
        return SmsResult.Failed(resp.message().ifBlank { "请求验证码失败($code)" })
    }

    fun loginBySms(mobile: String, captcha: String): LoginResult {
        // 实测官方 App 接口：captcha 必须明文提交；若像旧代码那样 RSA 加密，服务端会稳定返回
        // retcode -3205「验证码错误」（与验证码本身是否正确无关）。仅手机号与区号需要 RSA。
        val body = JSONObject()
            .put("area_code", rsa("+86"))
            .put("mobile", rsa(mobile))
            .put("action_type", "login_by_mobile_captcha")
            .put("captcha", captcha)
        val resp = Http.postJson(
            "https://passport-api.mihoyo.com/account/ma-cn-passport/app/loginByMobileCaptcha",
            body,
            accountHeaders(),
        )
        if (resp.retcode() != 0) throw Http.ApiException(resp.retcode(), resp.message().ifBlank { "验证码登录失败" })
        val data = resp.json.getJSONObject("data")
        val info = data.optJSONObject("user_info")
        return LoginResult(
            stoken = data.getJSONObject("token").getString("token"),
            mid = info?.optString("mid").orEmpty(),
        )
    }

    // ---------------- 密码登录 ----------------

    /** 原版 v60.y：account/password 均 RSA 加密；-3101 时返回人机验证挑战。 */
    fun loginByPassword(account: String, password: String, aigis: String = ""): PasswordResult {
        val body = JSONObject()
            .put("account", rsa(account))
            .put("password", rsa(password))
        val resp = Http.postJson(
            "https://passport-api.mihoyo.com/account/ma-cn-passport/app/loginByPassword",
            body,
            accountHeaders(aigis),
        )
        val code = resp.retcode()
        return when {
            code == 0 -> {
                val data = resp.json.getJSONObject("data")
                PasswordResult.Success(
                    data.getJSONObject("token").getString("token"),
                    data.getJSONObject("user_info").getString("mid"),
                )
            }
            code == -3101 && aigis.isBlank() -> {
                val challenge = parseAigis(resp.headers)
                if (challenge != null) PasswordResult.NeedAigis(challenge)
                else PasswordResult.Failed("无法解析人机验证参数", code)
            }
            code == -3235 -> PasswordResult.Failed("请在新设备登录验证后重试", code)
            else -> PasswordResult.Failed(resp.message().ifBlank { "账号密码登录失败($code)" }, code)
        }
    }

    // ---------------- 账号资料 ----------------

    /**
     * stoken → 米游社社区资料（uid / 昵称 / 头像）。
     *
     * 新版扫码拿到的 stoken 是 v2 凭据，旧的 getCookieAccountInfoBySToken 对部分账号会返回
     * -464；因此优先走官方 SDK 的会话交换：
     *   exchange(stoken → ltoken_v2) → profileByLtoken(ltoken_v2, mid)
     * 失败时再回退旧的 getCookieAccountInfoBySToken + getUserFullInfo。
     */
    fun fetchProfile(mid: String, stoken: String): AccountProfile {
        val ltoken = runCatching { exchangeToken(stoken, mid, 2) }.getOrNull()
        if (!ltoken.isNullOrBlank()) {
            profileByLtoken(ltoken, mid)?.let { return it }
        }
        val uid = getUidByStoken(mid, stoken)
        val (nickname, avatar) = getUserFullInfo(uid)
        return AccountProfile(uid, nickname, avatar)
    }

    /** 官方会话 token 交换：POST /account/ma-cn-session/app/exchange（dst 2=LTOKEN, 4=COOKIE_TOKEN）。 */
    fun exchangeToken(stoken: String, mid: String, dstTokenType: Int): String {
        val body = JSONObject()
            .put("dst_token_type", dstTokenType)
            .put("mid", mid)
            .put("src_token", JSONObject().put("token", stoken).put("token_type", 1))
        val raw = body.toString()
        val headers = sdkHeaders()
        headers["DS"] = Ds.signSdk(raw)
        val resp = Http.postJson(
            "https://passport-api.mihoyo.com/account/ma-cn-session/app/exchange",
            body,
            headers,
        )
        if (resp.retcode() != 0) throw Http.ApiException(resp.retcode(), resp.message().ifBlank { "换取会话令牌失败" })
        val token = resp.json.optJSONObject("data")?.optJSONObject("token")?.optString("token").orEmpty()
        if (token.isBlank()) throw Http.ApiException(-1, "换取会话令牌失败：返回为空")
        return token
    }

    /** 用 ltoken_v2 读取当前登录用户资料（绕开 getCookieAccountInfoBySToken 的 -464）。 */
    private fun profileByLtoken(ltoken: String, mid: String): AccountProfile? = runCatching {
        val headers = mapOf(
            "Accept" to "application/json, text/plain, */*",
            "Accept-Language" to "zh-CN,zh;q=0.9",
            "Origin" to "https://www.miyoushe.com",
            "Referer" to "https://www.miyoushe.com/",
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36",
            "x-rpc-app_version" to "2.102.0",
            "x-rpc-client_type" to "4",
            "x-rpc-device_fp" to deviceFp,
            "x-rpc-device_id" to deviceId,
            "Cookie" to "ltoken_v2=$ltoken; ltmid_v2=$mid",
        )
        val resp = Http.getJson("https://bbs-api.miyoushe.com/user/wapi/getUserFullInfo?gids=2", headers)
        if (resp.retcode() != 0) return null
        val info = resp.json.optJSONObject("data")?.optJSONObject("user_info") ?: return null
        val uid = info.optString("uid")
        if (uid.isBlank()) return null
        AccountProfile(uid, info.optString("nickname"), info.optString("avatar_url"))
    }.getOrNull()

    fun getUidByStoken(mid: String, stoken: String): String {
        val headers = sdkHeaders().apply {
            put("DS", Ds.signSdk("{}"))
            put("Cookie", "mid=$mid; stoken=$stoken")
        }
        val resp = Http.getJson(
            "https://passport-api.mihoyo.com/account/auth/api/getCookieAccountInfoBySToken",
            headers,
        )
        if (resp.retcode() != 0) throw Http.ApiException(resp.retcode(), resp.message().ifBlank { "获取账号信息失败" })
        return resp.json.getJSONObject("data").optString("uid")
    }

    private fun getUserFullInfo(uid: String): Pair<String, String> {
        return try {
            val headers = mapOf(
                "User-Agent" to AppInfo.UA,
                "Accept" to "application/json",
                "Referer" to "https://bbs.mihoyo.com/",
                "x-rpc-app_version" to AppInfo.MIYOUSHE_APP_VERSION,
                "x-rpc-client_type" to "5",
                "x-rpc-device_id" to deviceId,
                "Cookie" to "account_id=$uid; ltuid=$uid",
            )
            val resp = Http.getJson("https://bbs-api.mihoyo.com/user/wapi/getUserFullInfo?uid=$uid&gids=2", headers)
            if (resp.retcode() != 0) return "" to ""
            val info = resp.json.optJSONObject("data")?.optJSONObject("user_info")
            info?.optString("nickname").orEmpty() to info?.optString("avatar_url").orEmpty()
        } catch (_: Exception) {
            "" to ""
        }
    }

    /**
     * 解析用户粘贴的 Cookie（支持 mid/stoken、ltmid/ltoken、account_id/cookie_token 等常见键）。
     * @return Pair(mid, stoken)；缺少必要字段返回 null。
     */
    fun parseCookie(raw: String): Pair<String, String>? {
        val map = HashMap<String, String>()
        raw.split(';', '\n', '&').forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val k = part.substring(0, idx).trim().lowercase()
                val v = part.substring(idx + 1).trim()
                if (k.isNotEmpty() && v.isNotEmpty()) map[k] = v
            }
        }
        val mid = map["mid"] ?: map["ltmid_v2"] ?: map["ltmid"] ?: map["account_id"] ?: map["ltuid"] ?: map["ltuid_v2"]
        val stoken = map["stoken"] ?: map["ltoken_v2"] ?: map["ltoken"] ?: map["cookie_token_v2"] ?: map["cookie_token"]
        if (mid.isNullOrBlank() || stoken.isNullOrBlank()) return null
        return mid to stoken
    }

    companion object {
        private const val RSA_PUBLIC_KEY =
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDDvekdPMHN3AYhm/vktJT+YJr7cI5DcsNKqdsx5DZX0gDuWFuIjzdwButrIYPNmRJ1G8ybDIF7oDW2eEpm5sMbL9zs9ExXCdvqrn51qELbqj0XxtMTIpaCHFSI50PfPpTFV9Xt/hmyVwokoOXFlAEgCn+QCgGs52bFoYMtyi+xEQIDAQAB"

        /** 旧接口 -3501、新接口 -106，以及服务端文案里的过期提示，都视为二维码过期。 */
        internal fun isQrExpired(code: Int, message: String): Boolean {
            if (code == -3501 || code == -106) return true
            val m = message.trim()
            return (m.contains("二维码") && (m.contains("过期") || m.contains("失效") || m.contains("无效"))) ||
                m.contains("QRCode expired", ignoreCase = true)
        }
    }
}