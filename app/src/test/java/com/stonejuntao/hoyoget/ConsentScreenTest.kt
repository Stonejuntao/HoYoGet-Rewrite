package com.stonejuntao.hoyoget

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.stonejuntao.hoyoget.ui.ConsentContent
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compose UI 冒烟测试（Robolectric，无模拟器）：协议页渲染、点击回调、协议文档展开。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ConsentScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsWelcomeAndAgreeCallbackFires() {
        var agreed = false
        var exited = false
        compose.setContent {
            ConsentContent(onAgree = { agreed = true }, onExit = { exited = true })
        }
        compose.onNodeWithText("欢迎使用 HoYoGet！").assertIsDisplayed()
        compose.onNodeWithText("同意并继续").assertIsDisplayed().performClick()
        assertTrue(agreed)
        compose.onNodeWithText("不同意并退出").performClick()
        assertTrue(exited)
    }

    @Test
    fun agreementAndPrivacyDocsOpen() {
        compose.setContent {
            ConsentContent(onAgree = {}, onExit = {})
        }
        compose.onNodeWithText("《用户协议》").performClick()
        compose.onNodeWithText("HoYoGet 用户协议").assertExists()
        compose.onNodeWithText("我知道了").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("《隐私政策》").assertExists().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("HoYoGet 隐私政策").assertExists()
        compose.onNodeWithText("我知道了").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("欢迎使用 HoYoGet！").assertExists()
    }
}
