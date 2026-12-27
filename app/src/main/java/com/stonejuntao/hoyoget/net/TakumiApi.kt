package com.stonejuntao.hoyoget.net

import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.core.GameRole
import org.json.JSONObject

/**
 * 米游社绑定角色与 genAuthKey 接口（对照原版 za1.e() / za1.a()）。
 * 仅保留国服原神（hk4e_cn）与绝区零（nap_cn）角色，与原版一致。
 */
object TakumiApi {

    fun roles(mid: String, stoken: String): List<GameRole> {
        val headers = mapOf(
            "x-rpc-client_type" to "2",
            "x-rpc-verify_key" to AppInfo.APP_ID_BBS,
            "User-Agent" to AppInfo.UA,
            "x-rpc-app_version" to AppInfo.MIYOUSHE_APP_VERSION,
            "DS" to Ds.sign(2),
            "Cookie" to "stoken=$stoken;mid=$mid;",
        )
        val resp = Http.getJson(
            "https://api-takumi.miyoushe.com/binding/api/getUserGameRolesByStoken",
            headers,
        )
        if (resp.retcode() != 0) throw Http.ApiException(resp.retcode(), resp.message().ifBlank { "获取游戏角色失败" })
        val data = resp.json.optJSONObject("data") ?: throw Http.ApiException(-1, "角色列表为空")
        val list = data.optJSONArray("list") ?: return emptyList()
        val out = ArrayList<GameRole>()
        for (i in 0 until list.length()) {
            val o = list.getJSONObject(i)
            val biz = o.optString("game_biz")
            if (biz != "hk4e_cn" && biz != "nap_cn") continue
            out.add(
                GameRole(
                    gameBiz = biz,
                    uid = o.optString("game_uid"),
                    nickname = o.optString("nickname"),
                    level = o.optInt("level"),
                    region = o.optString("region"),
                    regionName = o.optString("region_name"),
                    mid = mid,
                )
            )
        }
        return out
    }

    /**
     * 调用 genAuthKey 获取 authkey。
     * 请求体：{auth_appid: webview_gacha, game_biz, game_uid, region}
     */
    fun genAuthKey(mid: String, stoken: String, role: GameRole): String {
        val body = JSONObject()
            .put("auth_appid", "webview_gacha")
            .put("game_biz", role.gameBiz)
            .put("game_uid", role.uid)
            .put("region", role.region)
        val headers = mapOf(
            "User-Agent" to AppInfo.UA,
            "Cookie" to "mid=$mid; stoken=$stoken",
            "DS" to Ds.sign(5),
            "x-rpc-app_version" to AppInfo.MIYOUSHE_APP_VERSION,
            "x-rpc-client_type" to "5",
        )
        val resp = Http.postJson("https://api-takumi.mihoyo.com/binding/api/genAuthKey", body, headers)
        val code = resp.retcode()
        if (code != 0) {
            val msg = when (code) {
                -100 -> "登录状态失效，请重新登录"
                -101 -> "账号存在风险，请稍后再试"
                -110 -> "米游社账号未绑定该游戏角色"
                else -> resp.message().ifBlank { "获取 authkey 失败($code)" }
            }
            throw Http.ApiException(code, msg)
        }
        val data = resp.json.optJSONObject("data")
        val key = data?.optString("authkey").orEmpty()
        if (key.isBlank()) throw Http.ApiException(-1, "返回的 authkey 为空")
        return key
    }
}