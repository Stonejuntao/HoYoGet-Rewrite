package com.stonejuntao.hoyoget.core

/** 导出 Cookies 文本（逐字还原原版 o10.java 的拼接格式）。 */
object CookieExport {
    fun build(mid: String, stoken: String, uid: String): String =
        "stoken=$stoken;mid=$mid;stmid=$mid;stmid_v2=$mid;ltmid=$mid;ltmid_v2=$mid;" +
            "stuid=$uid;stuid_v2=$uid;ltuid=$uid;ltuid_v2=$uid;account_id=$uid;account_id_v2=$uid;"
}