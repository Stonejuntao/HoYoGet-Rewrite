package com.stonejuntao.hoyoget.net

import com.stonejuntao.hoyoget.core.GameRole

/**
 * 由 genAuthKey 得到的 authkey 拼出抽卡记录页链接（逐字还原原版 e91.a()）。
 * 原版只支持 hk4e_cn（原神）与 nap_cn（绝区零）国服，其它 game_biz 返回 null。
 */
object GachaUrl {

    /** authkey 里的 + / = 需要 URL 编码，与浏览器地址栏一致。 */
    fun encodeAuthKey(authkey: String): String =
        authkey.replace("+", "%2B").replace("/", "%2F").replace("=", "%3D")

    fun build(role: GameRole, authkey: String): String? {
        val key = encodeAuthKey(authkey)
        return when (role.gameBiz) {
            "hk4e_cn" ->
                "https://public-operation-hk4e.mihoyo.com/gacha_info/api/getGachaLog" +
                    "?win_mode=fullscreen&no_joypad_close=1&authkey_ver=1&sign_type=2&auth_appid=webview_gacha" +
                    "&init_type=301&lang=zh-cn&device_type=mobile&plat_type=android&region=cn_gf01&authkey=$key" +
                    "&game_biz=hk4e_cn&gacha_type=301&page=1&size=5&end_id=0"
            "nap_cn" ->
                "https://public-operation-nap.mihoyo.com/common/gacha_record/api/getGachaLog" +
                    "?authkey_ver=1&sign_type=2&auth_appid=webview_gacha&win_mode=fullscreen&font_thickness_mode=1" +
                    "&init_log_gacha_type=2001&init_log_gacha_base_type=2&ui_layout=&button_mode=default" +
                    "&plat_type=android&is_gacha=1&no_joypad_close=1&authkey=$key&lang=zh-cn&region=prod_gf_cn" +
                    "&game_biz=nap_cn&page=1&size=5&gacha_type=2001&real_gacha_type=2&end_id="
            else -> null
        }
    }
}