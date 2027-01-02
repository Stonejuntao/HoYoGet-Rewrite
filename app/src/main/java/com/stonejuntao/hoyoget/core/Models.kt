package com.stonejuntao.hoyoget.core

import org.json.JSONArray
import org.json.JSONObject

/** 米游社登录用户（stoken 凭证）。 */
data class UserAccount(
    val mid: String,
    val stoken: String,
    val nickname: String = "",
    val avatar: String = "",
    val uid: String = "",
    val cookieToken: String = "",
) {
    fun toJson(): JSONObject = JSONObject()
        .put("mid", mid)
        .put("stoken", stoken)
        .put("nickname", nickname)
        .put("avatar", avatar)
        .put("uid", uid)
        .put("cookieToken", cookieToken)

    companion object {
        fun fromJson(o: JSONObject): UserAccount = UserAccount(
            mid = o.optString("mid"),
            stoken = o.optString("stoken"),
            nickname = o.optString("nickname"),
            avatar = o.optString("avatar"),
            uid = o.optString("uid"),
            cookieToken = o.optString("cookieToken"),
        )

        fun listFromJson(raw: String): List<UserAccount> = try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { fromJson(it) } }
                .filter { it.mid.isNotEmpty() && it.stoken.isNotEmpty() }
        } catch (_: Exception) {
            emptyList()
        }

        fun listToJson(list: List<UserAccount>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }
    }
}

/** 绑定到米游社账号的游戏角色（账号登录获取仅保留原神 / 绝区零）。 */
data class GameRole(
    val gameBiz: String,
    val uid: String,
    val nickname: String,
    val level: Int,
    val region: String,
    val regionName: String,
    val mid: String = "",
) {
    val gameName: String
        get() = when (gameBiz) {
            "hk4e_cn" -> "原神"
            "nap_cn" -> "绝区零"
            "hkrpg_cn" -> "崩坏：星穹铁道"
            else -> "未知游戏"
        }

    fun toJson(): JSONObject = JSONObject()
        .put("gameBiz", gameBiz)
        .put("uid", uid)
        .put("nickname", nickname)
        .put("level", level)
        .put("region", region)
        .put("regionName", regionName)
        .put("mid", mid)

    companion object {
        fun fromJson(o: JSONObject): GameRole = GameRole(
            gameBiz = o.optString("gameBiz"),
            uid = o.optString("uid"),
            nickname = o.optString("nickname"),
            level = o.optInt("level"),
            region = o.optString("region"),
            regionName = o.optString("regionName"),
            mid = o.optString("mid"),
        )

        fun listFromJson(raw: String): List<GameRole> = try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { fromJson(it) } }
                .filter { it.uid.isNotEmpty() && it.gameBiz.isNotEmpty() }
        } catch (_: Exception) {
            emptyList()
        }

        fun listToJson(list: List<GameRole>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }
    }
}

/** 公告 / 消息。 */
data class Announcement(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val time: String = "",
    val type: Int = 0,
    val important: Boolean = false,
)

/** 更新信息（对应原版 yuanshenget-appver.conf）。 */
data class UpdateInfo(
    val versionName: String = "",
    val versionCode: Int = 0,
    val size: String = "",
    val md5: String = "",
    val content: String = "",
    val downloadUrl: String = "",
    val mandatory: Boolean = false,
) {
    fun hasUpdate(currentCode: Int): Boolean = versionCode > currentCode
}

/** 获取成功后的快捷跳转目标（微信 / 小程序）。 */
data class WxTarget(
    val id: String = "",
    val name: String = "",
    val type: Int = 0, // 0 = 微信, 1 = 小程序
    val appId: String = "",
    val path: String = "",
    val url: String = "",
)

/** 云游戏入口。 */
enum class CloudGame(val label: String, val defaultUrl: String) {
    GENSHIN("云·原神", "https://ys.mihoyo.com/cloud/#/"),
    STAR_RAIL("云·星穹铁道", "https://sr.mihoyo.com/cloud/#/"),
}

object AppInfo {
    const val VERSION_NAME = "2.5.3"
    const val VERSION_CODE = 2005003
    const val PRIVACY_VERSION = 1
    /** 关于页展示的开发者署名。 */
    const val DEVELOPER_NAME = "小伙伴"
    const val USER_AGREEMENT_URL = "https://www.hoyoget.com/HoYoGet/agreement"
    const val PRIVACY_POLICY_URL = "https://www.hoyoget.com/HoYoGet/privacy"
    const val OFFICIAL_SITE = "https://www.hoyoget.com/HoYoGet/"
    /** 重写版仓库（液态玻璃 UI 版）。 */
    const val GITHUB_REPO = "Stonejuntao/HoYoGet-Rewrite"
    const val GITHUB_URL = "https://github.com/Stonejuntao/HoYoGet-Rewrite"
    const val GITHUB_RELEASES_URL = "https://github.com/Stonejuntao/HoYoGet-Rewrite/releases"
    /** 原版官网已停止维护（docs / donate 均 404），文档与反馈统一指向重写版仓库。 */
    const val DOCS_URL = "https://github.com/Stonejuntao/HoYoGet-Rewrite#readme"
    const val ISSUES_URL = "https://github.com/Stonejuntao/HoYoGet-Rewrite/issues"
    const val NEW_ISSUE_URL = "https://github.com/Stonejuntao/HoYoGet-Rewrite/issues/new"
    const val LATEST_RELEASE_URL = "https://github.com/Stonejuntao/HoYoGet-Rewrite/releases/latest"
    const val SHIZUKU_GITHUB = "https://github.com/RikkaApps/Shizuku"
    const val SHIZUKU_WEBSITE = "https://shizuku.rikka.app/zh-hans/"

    /** 原版 DS 盐值所对应的客户端版本（2.4.2 使用 2.116.0）。 */
    const val MIYOUSHE_APP_VERSION = "2.116.0"
    const val ACCOUNT_SDK_VERSION = "2.42.0"
    /** 新版 Passport App 扫码（2.90.1）专用版本号与 UA，不再使用已下线的 ddxf5dufpuyo。 */
    const val QR_APP_VERSION = "2.90.1"
    const val QR_UA = "Mozilla/5.0 miHoYoBBS/2.90.1 Capture/2.2.0"
    const val SYS_VERSION = "16.1"
    const val UA = "Mozilla/5.0 miHoYoBBS/2.116.0 HoYoGet/2.4.2"
    const val APP_ID_BBS = "bll8iq97cem8"
    /** 新版 Passport App 扫码与米游社 App 同属 bll8iq97cem8；旧的 ddxf5dufpuyo 已被官方下线。 */
    const val APP_ID_QR = "bll8iq97cem8"
}