package com.stonejuntao.hoyoget

import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.net.BackendApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * api.github.com 未登录时限流 60 次/小时/IP，实测会被打满返回 403；
 * 这里验证 releases.atom 兜底能把最新 tag 解析出来。
 */
class GithubAtomFallbackTest {

    private val sample = """
        <?xml version="1.0" encoding="UTF-8"?>
        <feed xmlns="http://www.w3.org/2005/Atom">
          <entry>
            <id>tag:github.com,2008:Repository/1513546384/v2.5.4</id>
            <updated>2027-01-02T09:00:00Z</updated>
            <link rel="alternate" type="text/html" href="https://github.com/Stonejuntao/HoYoGet-Rewrite/releases/tag/v2.5.4"/>
            <title>HoYoGet 重写版 v2.5.4 · 检查更新兜底</title>
          </entry>
        </feed>
    """.trimIndent()

    @Test
    fun parsesLatestTagFromAtom() {
        assertEquals("v2.5.4", BackendApi.parseAtomTag(sample))
        assertEquals(2005004, BackendApi.parseVersionCode(BackendApi.parseAtomTag(sample).removePrefix("v")))
    }

    @Test
    fun blankOrBrokenAtomReturnsEmpty() {
        assertEquals("", BackendApi.parseAtomTag(""))
        assertEquals("", BackendApi.parseAtomTag("<feed><entry><title>x</title></entry></feed>"))
    }

    @Test
    fun assetUrlFollowsReleaseNamingConvention() {
        val url = "${AppInfo.GITHUB_URL}/releases/download/v2.5.4/HoYoGet-2.5.4-liquidglass-release.apk"
        assertTrue(url.startsWith("https://github.com/Stonejuntao/HoYoGet-Rewrite/releases/download/"))
        assertTrue(url.endsWith("HoYoGet-2.5.4-liquidglass-release.apk"))
    }
}
