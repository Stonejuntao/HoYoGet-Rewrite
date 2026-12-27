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
import androidx.test.core.app.ApplicationProvider
import com.stonejuntao.hoyoget.core.Prefs
import com.stonejuntao.hoyoget.ui.AppViewModel
import com.stonejuntao.hoyoget.ui.HoYoGetApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/**
 * 深色（极夜流光）模式渲染截图：验证「跟随系统」在夜间模式下自动切到深色液态玻璃。
 * 输出目录：/home/user/hoyoget_work/shots/dark_*.png
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-night-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DarkScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val outDir: File = File("/home/user/hoyoget_work/shots").apply { mkdirs() }

    private fun saveView(name: String, view: View) {
        compose.waitForIdle()
        val w = view.width
        val h = view.height
        require(w > 0 && h > 0) { "view not laid out: $w x $h" }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).also { view.draw(it) }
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
                View.MeasureSpec.makeMeasureSpec(1560, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)
        }
        saveView(name, decor)
    }

    @Test
    fun captureDarkScreens() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Prefs(app).clearAll()
        val vm = AppViewModel(app)
        compose.setContent { HoYoGetApp(vm) }
        compose.onNodeWithText("同意并继续").performClick()
        compose.waitForIdle()
        save("dark_01_main")

        // 登录方式液态玻璃 Bottom Sheet
        compose.onNodeWithText("登录米游社").performClick()
        compose.waitForIdle()
        saveDialog("dark_02_login_sheet")
        compose.onNodeWithText("取消").performClick()
        compose.waitForIdle()

        // ADB Tab（含开关）
        compose.onNodeWithText("ADB获取").performClick()
        compose.waitForIdle()
        save("dark_03_adb")

        // 设置页
        compose.onNodeWithContentDescription("设置").performClick()
        compose.waitForIdle()
        save("dark_04_settings")
    }
}