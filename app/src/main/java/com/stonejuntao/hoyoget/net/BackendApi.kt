package com.stonejuntao.hoyoget.net

import com.stonejuntao.hoyoget.core.Announcement
import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.core.UpdateInfo
import com.stonejuntao.hoyoget.core.WxTarget
import org.json.JSONArray
import org.json.JSONObject
import java.util.zip.CRC32

/**
 * 原版在线服务（更新检查 / 公告 / 跳转目标配置）。
 * 接口地址与原版一致；原站已停止服务时这些请求会失败，界面按原版的「暂无公告与消息」
 * 或「检查更新失败」状态处理。
 */
object BackendApi {

    private const val BASE = "https://www.hoyoget.com"
    private val headers = mapOf("User-Agent" to AppInfo.UA)

    private val githubHeaders = mapOf(
        "User-Agent" to "HoYoGet-Rewrite/${AppInfo.VERSION_NAME}",
        "Accept" to "application/vnd.github+json",
    )

    /**
     * 检查更新：优先读取重写版 GitHub Releases 的最新 Release（tag vX.Y.Z + apk 资产）；
     * GitHub 不可用（限流 / 无 Release / 无网络）时回退到原版升级接口。
     */
    fun checkUpdate(): UpdateInfo {
        runCatching { checkGithubUpdate() }.getOrNull()?.let { return it }
        // api.github.com 未登录时限流 60 次/小时/IP，被限流时改读 releases.atom（无限流）
        runCatching { checkGithubUpdateByAtom() }.getOrNull()?.let { return it }
        return checkOriginalUpdate()
    }

    /** 从 releases.atom 里取最新 tag（形如 v2.5.4）。 */
    internal fun parseAtomTag(xml: String): String {
        val m = Regex("releases/tag/([^\"<\\s]+)").find(xml)
        return m?.groupValues?.get(1)?.trim().orEmpty()
    }

    /**
     * GitHub API 限流 / 不可用时的兜底：读 `releases.atom`（Atom 订阅，无限流）拿最新 tag，
     * 按发布资产命名约定拼出 APK 下载地址；拿不到正文说明，用简短提示替代。
     */
    internal fun checkGithubUpdateByAtom(): UpdateInfo {
        val xml = Http.getText("${AppInfo.GITHUB_URL}/releases.atom")
        val tag = parseAtomTag(xml)
        if (tag.isBlank()) throw Http.ApiException(-1, "releases.atom 解析失败")
        val versionName = tag.removePrefix("v").removePrefix("V")
        val code = parseVersionCode(versionName)
        if (code <= 0) throw Http.ApiException(-1, "GitHub 版本号解析失败：$tag")
        return UpdateInfo(
            versionName = versionName,
            versionCode = code,
            content = "有新版本可用（$versionName）。点击「一键下载」即可直接安装，升级不会清空本地数据。",
            downloadUrl = "${AppInfo.GITHUB_URL}/releases/download/$tag/HoYoGet-$versionName-liquidglass-release.apk",
        )
    }

    /** 解析 GitHub Release 最新版本信息。 */
    internal fun checkGithubUpdate(): UpdateInfo {
        val resp = Http.getJson(
            "https://api.github.com/repos/${AppInfo.GITHUB_REPO}/releases/latest",
            githubHeaders,
        )
        val json = resp.json
        val tag = json.optString("tag_name").trim()
        val versionName = tag.removePrefix("v").removePrefix("V")
        val code = parseVersionCode(versionName)
        if (code <= 0) throw Http.ApiException(-1, "GitHub 版本号解析失败：$tag")

        var downloadUrl = json.optString("html_url").ifBlank { AppInfo.GITHUB_RELEASES_URL }
        var sizeText = ""
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val name = a.optString("name")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    downloadUrl = a.optString("browser_download_url").ifBlank { downloadUrl }
                    val bytes = a.optLong("size")
                    if (bytes > 0) sizeText = "%.2f MB".format(bytes / 1048576.0)
                    break
                }
            }
        }
        val body = json.optString("body").trim()
        return UpdateInfo(
            versionName = versionName.ifBlank { tag },
            versionCode = code,
            size = sizeText,
            content = body.ifBlank { json.optString("name") },
            downloadUrl = downloadUrl,
        )
    }

    /** 版本名 "2.5.0" → 版本号 2005000（与原版 2.4.2 → 2004002 的规则一致）。 */
    internal fun parseVersionCode(version: String): Int {
        val core = version.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val parts = core.split(".")
        val major = parts.getOrNull(0)?.toIntOrNull() ?: return 0
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return major * 1_000_000 + minor * 1_000 + patch
    }

    /** 原版更新接口（原站已停止服务时的兜底）。 */
    internal fun checkOriginalUpdate(): UpdateInfo {
        val text = Http.getText("$BASE/upgradeInfo/yuanshenget-appver.conf", headers).trim()
        val code = text.filter { it.isDigit() }.toIntOrNull()
            ?: throw Http.ApiException(-1, "更新信息解析失败")
        var content = ""
        if (code > AppInfo.VERSION_CODE) {
            content = runCatching {
                Http.getText("$BASE/upgradeInfo/yuanshenget-appupdatecomment.conf", headers)
            }.getOrDefault("")
        }
        return UpdateInfo(
            versionName = code.toString(),
            versionCode = code,
            content = content,
            downloadUrl = "$BASE/HoYoGet/",
        )
    }

    /** GET /api/HoYoGet/yuanshenget-appannounce?appver=&randomId=&shizukuver=&hash= */
    fun checkAnnouncements(randomId: String, shizukuVersion: Int): List<Announcement> {
        val crc = CRC32()
        crc.update(AppInfo.VERSION_NAME.toByteArray())
        val hash = String.format("%08x", crc.value)
        val url = "$BASE/api/HoYoGet/yuanshenget-appannounce?appver=${AppInfo.VERSION_CODE}" +
            "&randomId=$randomId&shizukuver=$shizukuVersion&hash=$hash"
        val resp = Http.getJson(url, headers)
        if (resp.retcode() != 0) throw Http.ApiException(resp.retcode(), resp.message())
        val data = resp.json.optJSONObject("data") ?: return emptyList()
        val out = ArrayList<Announcement>()
        for (key in listOf("local", "adb", "cloud")) {
            val arr = data.optJSONArray(key) ?: continue
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(parseAnnouncement(o, key))
            }
        }
        return out
    }

    private fun parseAnnouncement(o: JSONObject, typeKey: String): Announcement {
        val type = when (typeKey) {
            "adb" -> 1
            "cloud" -> 2
            else -> 0
        }
        return Announcement(
            id = o.optString("id").ifBlank { o.optString("key") },
            title = o.optString("title").ifBlank { o.optString("name") },
            content = o.optString("content").ifBlank { o.optString("text") },
            time = o.optString("time").ifBlank { o.optString("date") },
            type = type,
            important = o.optBoolean("important", false) || o.optBoolean("top", false),
        )
    }

    /** GET /services/wxapp.json → 跳转目标列表（小程序 / 微信）。 */
    fun fetchWxTargets(): List<WxTarget> {
        val text = Http.getText("$BASE/services/wxapp.json", headers)
        val root = try {
            JSONObject(text)
        } catch (_: Exception) {
            JSONObject().put("data", JSONArray(text))
        }
        val arr = when {
            root.has("data") && root.opt("data") is JSONArray -> root.getJSONArray("data")
            root.has("list") && root.opt("list") is JSONArray -> root.getJSONArray("list")
            root.has("apps") && root.opt("apps") is JSONArray -> root.getJSONArray("apps")
            else -> JSONArray()
        }
        val out = ArrayList<WxTarget>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                WxTarget(
                    id = o.optString("id").ifBlank { i.toString() },
                    name = o.optString("name").ifBlank { o.optString("title") },
                    type = if (o.optString("type") == "mini" || o.optString("type") == "miniprogram") 1 else 0,
                    appId = o.optString("appId").ifBlank { o.optString("app_id") },
                    path = o.optString("path"),
                    url = o.optString("url"),
                )
            )
        }
        return out
    }
}