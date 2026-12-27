package com.stonejuntao.hoyoget.core

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID

/**
 * 本地设置与账号凭证存储。
 * 对应原版 DataStore 的 main / theme / privacy 三组 key（名称保持一致，便于对照）。
 */
class Prefs(context: Context) {

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("hoyoget_prefs", Context.MODE_PRIVATE)

    // ---------------- 账号 ----------------
    var mid: String
        get() = sp.getString("mid", "x") ?: "x"
        set(v) = sp.edit().putString("mid", v).apply()

    var stoken: String
        get() = sp.getString("stoken", "x") ?: "x"
        set(v) = sp.edit().putString("stoken", v).apply()

    var randomId: String
        get() = sp.getString("randomID", null) ?: UUID.randomUUID().toString().also { sp.edit().putString("randomID", it).apply() }
        set(v) = sp.edit().putString("randomID", v).apply()

    var userList: String
        get() = sp.getString("userList", "[]") ?: "[]"
        set(v) = sp.edit().putString("userList", v).apply()

    var gameAccountList: String
        get() = sp.getString("gameAccountList", "[]") ?: "[]"
        set(v) = sp.edit().putString("gameAccountList", v).apply()

    var getUrlCount: Int
        get() = sp.getInt("getUrlCount", 0)
        set(v) = sp.edit().putInt("getUrlCount", v).apply()

    // ---------------- 全局设置 ----------------
    /** 显示获取到的链接（弹窗中展示结果，便于手动复制）。 */
    var showUrl: Boolean
        get() = sp.getBoolean("showUrlSwitchState", false)
        set(v) = sp.edit().putBoolean("showUrlSwitchState", v).apply()

    /** 显示跳转按钮（获取成功后弹窗里显示跳转到微信/小程序的按钮）。 */
    var jumpToWx: Boolean
        get() = sp.getBoolean("jumpToWxSwitchState", true)
        set(v) = sp.edit().putBoolean("jumpToWxSwitchState", v).apply()

    /** 获取成功后是否显示赞助提示。 */
    var showDonateTip: Boolean
        get() = sp.getBoolean("showDonateTip", true)
        set(v) = sp.edit().putBoolean("showDonateTip", v).apply()

    /** 开始页面：0 账号登录获取，1 ADB 获取，2 云游戏获取。 */
    var defaultPage: Int
        get() = sp.getInt("defaultPage", 0)
        set(v) = sp.edit().putInt("defaultPage", v).apply()

    var wxAppConfig: String
        get() = sp.getString("wxAppConfig", "[]") ?: "[]"
        set(v) = sp.edit().putString("wxAppConfig", v).apply()

    var selectedWxTargetId: String
        get() = sp.getString("selectedWxTargetId", "") ?: ""
        set(v) = sp.edit().putString("selectedWxTargetId", v).apply()

    // ---------------- 设备与 ADB ----------------
    var fp: String
        get() = sp.getString("fp", "") ?: ""
        set(v) = sp.edit().putString("fp", v).apply()

    var fpSeedId: String
        get() = sp.getString("fpSeedId", "") ?: ""
        set(v) = sp.edit().putString("fpSeedId", v).apply()

    var fpSeedTime: Long
        get() = sp.getLong("fpSeedTime", 0L)
        set(v) = sp.edit().putLong("fpSeedTime", v).apply()

    var adbExecMode: Int
        get() = sp.getInt("adbExecMode", 0)
        set(v) = sp.edit().putInt("adbExecMode", v).apply()

    /** 0 = Shizuku，1 = Root。 */
    var adbExecMethod: Int
        get() = sp.getInt("adbExecMethod", 0)
        set(v) = sp.edit().putInt("adbExecMethod", v).apply()

    var androidId: String
        get() = sp.getString("androidId", "") ?: ""
        set(v) = sp.edit().putString("androidId", v).apply()

    var ignoreAppver: Int
        get() = sp.getInt("ignoreAppver", AppInfo.VERSION_CODE)
        set(v) = sp.edit().putInt("ignoreAppver", v).apply()

    var ignoreShizukuver: Int
        get() = sp.getInt("ignoreShizukuver", 0)
        set(v) = sp.edit().putInt("ignoreShizukuver", v).apply()

    var ignoreMsgList: String
        get() = sp.getString("ignoreMsgList", "[]") ?: "[]"
        set(v) = sp.edit().putString("ignoreMsgList", v).apply()

    // ---------------- 外观 ----------------
    /** 0 跟随系统，1 白昼，2 极夜。 */
    var theme: Int
        get() = sp.getInt("theme", 0)
        set(v) = sp.edit().putInt("theme", v).apply()

    /** 强调色模式：0 跟随外观，1 预设颜色，2 RGB炫彩，3 跟随系统主题，4 跟随背景图片。 */
    var accentMode: Int
        get() = sp.getInt("accentColorMode", 3)
        set(v) = sp.edit().putInt("accentColorMode", v).apply()

    var accentColor: Long
        get() = sp.getLong("accentColorL", DEFAULT_ACCENT)
        set(v) = sp.edit().putLong("accentColorL", v).apply()

    var rgbSpeed: Float
        get() = sp.getFloat("rgbSpeed", 1f)
        set(v) = sp.edit().putFloat("rgbSpeed", v).apply()

    var cardAlphaNormal: Float
        get() = sp.getFloat("cardAlphaForNormal", 0.2f)
        set(v) = sp.edit().putFloat("cardAlphaForNormal", v).apply()

    var cardAlphaBg: Float
        get() = sp.getFloat("cardAlphaForBgimg", 0.55f)
        set(v) = sp.edit().putFloat("cardAlphaForBgimg", v).apply()

    /** 背景图片绝对路径（空 = 无背景图）。 */
    var bgImagePath: String
        get() = sp.getString("bgImgPath", "") ?: ""
        set(v) = sp.edit().putString("bgImgPath", v).apply()

    var bgImageDark: Boolean
        get() = sp.getBoolean("bgImgDark", true)
        set(v) = sp.edit().putBoolean("bgImgDark", v).apply()

    /** 由背景图片取出的主题色（0 = 未取色）。 */
    var bgImageColor: Long
        get() = sp.getLong("bgImgColor", 0L)
        set(v) = sp.edit().putLong("bgImgColor", v).apply()

    // ---------------- 隐私协议 ----------------
    /** 已同意的协议版本；-1 表示尚未同意。 */
    var privacyVersion: Int
        get() = sp.getInt("privacyVersion", -1)
        set(v) = sp.edit().putInt("privacyVersion", v).apply()

    var privacyUpdateTime: Long
        get() = sp.getLong("privacyUpdateTime", 0L)
        set(v) = sp.edit().putLong("privacyUpdateTime", v).apply()

    var updateNoticeVersion: String
        get() = sp.getString("updateNoticeVersion", "") ?: ""
        set(v) = sp.edit().putString("updateNoticeVersion", v).apply()

    var announcementReadIds: String
        get() = sp.getString("announcementReadIds", "[]") ?: "[]"
        set(v) = sp.edit().putString("announcementReadIds", v).apply()

    // ---------------- 工具 ----------------
    fun clearAll() {
        sp.edit().clear().apply()
    }

    fun resetThemeToDefault() {
        sp.edit()
            .putInt("theme", 0)
            .putInt("accentColorMode", 3)
            .remove("accentColorL")
            .remove("rgbSpeed")
            .remove("cardAlphaForNormal")
            .remove("cardAlphaForBgimg")
            .remove("bgImgPath")
            .remove("bgImgDark")
            .remove("bgImgColor")
            .apply()
    }

    companion object {
        const val DEFAULT_ACCENT = 0xFF6650A4L
        const val PREF_NAME = "hoyoget_prefs"
    }
}