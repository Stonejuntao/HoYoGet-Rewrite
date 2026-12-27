package com.stonejuntao.hoyoget.adb

/**
 * 从 logcat 文本 / WebView 请求 URL 中提取抽卡分析链接。
 * 正则逐字取自原版 nx.a（覆盖国服 / 国际服原神、崩铁、绝区零与库街区周边）。
 */
object GachaLinkParser {

    const val PATTERN =
        "(https://(?:(?:webstatic(?:-sea)?|hk4e-api(?:-os)?|api(?:-os)?-takumi|gs|public-operation-(?:hk4e|hkrpg|nap))" +
            "\\.(?:mihoyo|hoyoverse)\\.com\\S*gacha\\S*authkey\\S*|aki-gm-resources(?:-oversea)?\\.aki-game(?:\\.com|\\.net)\\S*gacha\\S*))"

    private val regex = Regex(PATTERN)

    /** 从单行日志里找链接；找不到返回 null。 */
    fun findUrl(line: String): String? {
        val m = regex.find(line) ?: return null
        return m.groupValues[1].trimEnd(',', ';', ')', '"', '\'', '}')
    }

    /** 从整段文本里找第一个链接。 */
    fun findUrlInText(text: String): String? {
        val m = regex.find(text) ?: return null
        return m.groupValues[1].trimEnd(',', ';', ')', '"', '\'', '}')
    }
}