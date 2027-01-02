package com.stonejuntao.hoyoget

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.stonejuntao.hoyoget.core.ApkDownloader
import com.stonejuntao.hoyoget.core.MarkdownText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/** 一键下载：确认请求真的进了系统 DownloadManager（Robolectric 影子系统服务）。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ApkDownloaderTest {

    private val app: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun enqueueGoesToSystemDownloadManager() {
        val id = ApkDownloader.enqueue(
            app,
            "https://github.com/Stonejuntao/HoYoGet-Rewrite/releases/latest/download/HoYoGet-2.5.3-liquidglass-release.apk",
            "2.5.3",
        )
        assertNotNull("一键下载应成功入队", id)
        val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val shadow = Shadows.shadowOf(dm)
        assertEquals(1, shadow.requestCount)
        assertTrue((id ?: 0L) >= 0L)
    }

    @Test
    fun blankUrlIsRejectedWithoutSideEffect() {
        assertNull(ApkDownloader.enqueue(app, "", "2.5.3"))
        assertNull(ApkDownloader.enqueue(app, "   ", "2.5.3"))
    }

    @Test
    fun failureNoticeIsRenderedAsPlainText() {
        val md = "# 标题\n\n- **一键下载** 完成后自动安装"
        val plain = MarkdownText.toPlain(md)
        assertTrue(plain.contains("一键下载 完成后自动安装"))
    }
}
