package com.stonejuntao.hoyoget.net

import android.content.Context
import android.util.Base64
import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.core.Prefs
import org.json.JSONObject
import java.security.KeyFactory
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher

/**
 * 米游社 passport 登录接口（对照原版 i70 / za / m71）。
 *
 * 注意：账号 SDK 接口（loginByPassword / loginByMobileCaptcha / createLoginCaptcha /
 * createQRLogin / queryQRLoginStatus / getCookieAccountInfoBySToken）原版不发 DS，
 * 只用 x-rpc-app_id + 设备头 + 版本头；DS 只用于 api-takumi 的绑定接口。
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

    // ---------------- 公共请求头（严格对齐原版） ----------------

    /** 扫码登录的 9 个 header（原版 va.java）。 */
    private fun qrHeaders(): Map<String, String> = mapOf(
        "User-Agent" to AppInfo.UA,
        "Accept" to "application/json",
        "Content-Type" to "application/json",
        "x-rpc-app_id" to AppInfo.APP_ID_QR,
        "x-rpc-client_type" to "3",
        "x-rpc-device_id" to deviceId,
        "x-rpc-device_fp" to deviceFp,
        "x-rpc-device_name" to DeviceFp.deviceName(),
        "x-rpc-device_model" to DeviceFp.deviceModel(),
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
        val resp = Http.postJson(
            "https://passport-api.mihoyo.com/account/ma-cn-passport/app/createQRLogin",
            JSONObject(),
            qrHeaders(),
        )
        if (resp.retcode() != 0) throw Http.ApiException(resp.retcode(), resp.message().ifBlank { "获取二维码失败" })
        val data = resp.json.getJSONObject("data")
        return QrTicket(data.getString("url"), data.optString("ticket"))
    }

    fun queryQrStatus(ticket: String): QrStatus {
        val resp = Http.postJson(
            "https://passport-api.mihoyo.com/account/ma-cn-passport/app/queryQRLoginStatus",
            JSONObject().put("ticket", ticket),
            qrHeaders(),
        )
        val code = resp.retcode()
        if (code == -3501) return QrStatus(QrState.EXPIRED)
        if (code != 0) return QrStatus(QrState.ERROR, message = resp.message())
        val data = resp.json.getJSONObject("data")
        return when (val status = data.optString("status")) {
            "Init", "Created" -> QrStatus(QrState.INIT)
            "Scanned" -> QrStatus(QrState.SCANNED)
            "Confirmed" -> {
                val token = data.getJSONArray("tokens").getJSONObject(0).getString("token")
                val info = data.optJSONObject("user_info")
                QrStatus(
                    state = QrState.CONFIRMED,
                    stoken = token,
                    mid = info?.optString("mid").orEmpty(),
                )
            }
            else -> QrStatus(QrState.INIT, message = status)
        }
    }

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
        val body = JSONObject()
            .put("area_code", rsa("+86"))
            .put("mobile", rsa(mobile))
            .put("action_type", "login_by_mobile_captcha")
            .put("captcha", rsa(captcha))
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
     * stoken → 米游社 uid（ltuid），并取昵称 / 头像。
     * 对照原版 i70.J()：getCookieAccountInfoBySToken + getUserFullInfo?uid=&gids=2。
     */
    fun fetchProfile(mid: String, stoken: String): AccountProfile {
        val uid = getUidByStoken(mid, stoken)
        val (nickname, avatar) = getUserFullInfo(uid)
        return AccountProfile(uid, nickname, avatar)
    }

    fun getUidByStoken(mid: String, stoken: String): String {
        val headers = mapOf(
            "User-Agent" to AppInfo.UA,
            "Accept" to "application/json",
            "x-rpc-app_id" to AppInfo.APP_ID_BBS,
            "x-rpc-app_version" to AppInfo.MIYOUSHE_APP_VERSION,
            "x-rpc-client_type" to "2",
            "x-rpc-device_id" to deviceId,
            "x-rpc-game_biz" to "bbs_cn",
            "x-rpc-sdk_version" to AppInfo.ACCOUNT_SDK_VERSION,
            "x-rpc-account_version" to AppInfo.ACCOUNT_SDK_VERSION,
            "Cookie" to "mid=$mid; stoken=$stoken",
        )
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
    }
}