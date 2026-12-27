package com.stonejuntao.hoyoget

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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

/** 整应用冒烟测试：同意协议 → 主页 → 四个 Tab 依次渲染，不应崩溃。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainAppSmokeTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun consentThenAllTabsRender() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Prefs(app).clearAll()
        val vm = AppViewModel(app)
        compose.setContent { HoYoGetApp(vm) }

        // 首次启动 → 协议页
        compose.onNodeWithText("同意并继续").assertIsDisplayed().performClick()
        compose.waitForIdle()

        // 主页：标题 + 默认「账号登录获取」Tab
        compose.onNodeWithText("HoYoGet").assertExists()
        compose.onNodeWithText("登录米游社").assertExists()

        // ADB 获取 Tab
        compose.onNodeWithText("ADB获取").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("重新检查").assertExists()
        compose.onNodeWithText("开始获取").assertExists()

        // 云游戏获取 Tab
        compose.onNodeWithText("云游戏获取").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("云·原神").assertExists()
        compose.onNodeWithText("云·星穹铁道").assertExists()

        // 更多 Tab
        compose.onNodeWithText("更多").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("检查更新").assertExists()
        compose.onNodeWithText("设置").assertExists()
        compose.onNodeWithText("关于 HoYoGet").assertExists()
    }

    @Test
    fun openSettingsFromGearAndBack() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Prefs(app).clearAll()
        val vm = AppViewModel(app)
        compose.setContent { HoYoGetApp(vm) }
        compose.onNodeWithText("同意并继续").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("设置").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("全局").assertExists()
        compose.onNodeWithText("显示获取到的链接").assertExists()
        compose.onNodeWithText("外观").assertExists()
        compose.onNodeWithText("清除 WebView Cookies").assertExists()
    }
}
