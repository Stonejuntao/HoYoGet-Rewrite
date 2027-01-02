package com.stonejuntao.hoyoget

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.stonejuntao.hoyoget.core.Prefs
import com.stonejuntao.hoyoget.ui.AppViewModel
import com.stonejuntao.hoyoget.ui.ConsentContent
import com.stonejuntao.hoyoget.ui.DonateDialog
import com.stonejuntao.hoyoget.ui.HoYoGetApp
import com.stonejuntao.hoyoget.ui.HoYoGetTheme
import com.stonejuntao.hoyoget.ui.LinkResultDialog
import com.stonejuntao.hoyoget.ui.UpdateDialog
import com.stonejuntao.hoyoget.core.UpdateInfo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/**
 * 用 Robolectric 原生图形管线把各页面真实渲染出来并保存 PNG（不依赖真机/模拟器）。
 * 输出目录：/home/user/hoyoget_work/shots/
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val outDir: File = File("/home/user/hoyoget_work/shots").apply { mkdirs() }

    private fun saveView(name: String, view: View) {
        compose.waitForIdle()
        val w = view.width
        val h = view.height
        require(w > 0 && h > 0) { "view not laid out: $w x $h" }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        view.draw(canvas)
        File(outDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun save(name: String) = saveView(name, compose.activity.window.decorView)

    private fun saveDialog(name: String) {
        compose.waitForIdle()
        val dialog = ShadowDialog.getLatestDialog()
        val decor = dialog.window!!.decorView
        if (decor.width == 0 || decor.height == 0) {
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.AT_MOST)
            )
            decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)
        }
        saveView(name, decor)
    }

    @Test
    fun captureAllMainScreens() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Prefs(app).clearAll()
        val vm = AppViewModel(app)
        compose.setContent { HoYoGetApp(vm) }

        // 1. 首次启动协议页
        save("01_consent")
        compose.onNodeWithText("同意并继续").performClick()
        compose.waitForIdle()
        save("02_account_login")

        // 2. ADB 获取
        compose.onNodeWithText("ADB获取").performClick()
        compose.waitForIdle()
        save("03_adb")

        // 3. 云游戏获取
        compose.onNodeWithText("云游戏获取").performClick()
        compose.waitForIdle()
        save("04_cloud")

        // 4. 更多
        compose.onNodeWithText("更多").performClick()
        compose.waitForIdle()
        save("05_more")

        // 5. 设置页
        compose.onNodeWithContentDescription("设置").performClick()
        compose.waitForIdle()
        save("06_settings_top")

        // 6. 关于页：在设置页底部滚动到“关于 HoYoGet”并打开
        compose.onNodeWithText("关于 HoYoGet").performScrollTo().performClick()
        compose.waitForIdle()
        save("07_about")
    }

    @Test
    fun captureLinkDialog() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Prefs(app).clearAll()
        val vm = AppViewModel(app)
        compose.setContent {
            HoYoGetTheme(vm.prefs, 0) {
                LinkResultDialog(vm, "https://public-operation-hk4e.mihoyo.com/gacha_info/api/getGachaLog?authkey=DEMO&region=cn_gf01&lang=zh-cn")
            }
        }
        saveDialog("08_dialog_link_result")
    }

    @Test
    fun captureDonateDialog() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Prefs(app).clearAll()
        val vm = AppViewModel(app)
        compose.setContent {
            HoYoGetTheme(vm.prefs, 0) {
                DonateDialog(vm, 12)
            }
        }
        saveDialog("09_dialog_donate")
    }

    @Test
    fun captureUpdateDialog() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Prefs(app).clearAll()
        val vm = AppViewModel(app)
        val info = UpdateInfo(
            versionName = "2.5.3",
            versionCode = 2005003,
            size = "1.53 MB",
            content = """
                # HoYoGet 重写版 v2.5.3 · 更新体验优化

                本次把失效的官网入口全部换成仓库地址，并给更新弹窗加了**一键下载**。

                ## 更新内容

                - **一键下载**：弹窗内直接下载安装包，带进度条，下载完自动拉起安装
                - **说明去标记**：不再显示 `#`、`**` 这类 Markdown 符号
                - **失效链接修复**：文档 / 疑难解答 / 反馈改指 GitHub

                ## 验证

                单元测试全部通过；模拟器安装运行正常。
            """.trimIndent(),
            downloadUrl = "https://github.com/Stonejuntao/HoYoGet-Rewrite/releases/latest",
        )
        compose.setContent {
            HoYoGetTheme(vm.prefs, 0) { UpdateDialog(vm, info) }
        }
        saveDialog("11_dialog_update")
    }

    @Test
    fun captureConsentStandalone() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = Prefs(app)
        compose.setContent {
            HoYoGetTheme(prefs, 0) { ConsentContent(onAgree = {}, onExit = {}) }
        }
        save("10_consent_standalone")
    }
}