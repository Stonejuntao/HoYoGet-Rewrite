package com.stonejuntao.hoyoget

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.stonejuntao.hoyoget.adb.AdbCaptureService
import com.stonejuntao.hoyoget.ui.GeetestActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 清单契约测试：曾因 GeetestActivity 未在 AndroidManifest 声明，
 * release 包 R8 重命名后 startActivity 会抛 ActivityNotFoundException。
 * 这里用 Robolectric 合并后的清单实际解析 Intent + 启动 Activity 来防回归。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ManifestContractTest {

    private val app: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun geetestActivityIsDeclaredAndResolvable() {
        val intent = GeetestActivity.intent(app, "captcha-id", "riskType", "session-id")
        val resolved = app.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        assertNotNull("GeetestActivity 必须在 AndroidManifest 中声明", resolved)
        assertEquals(GeetestActivity::class.java.name, resolved!!.activityInfo.name)
        assertFalse("GeetestActivity 不应导出", resolved.activityInfo.exported)
        assertEquals("captcha-id", intent.getStringExtra(GeetestActivity.EXTRA_CAPTCHA_ID))
        assertEquals("riskType", intent.getStringExtra(GeetestActivity.EXTRA_RISK_TYPE))
        assertEquals("session-id", intent.getStringExtra(GeetestActivity.EXTRA_SESSION_ID))
    }

    @Test
    fun geetestActivityCanBeStarted() {
        val controller = Robolectric.buildActivity(
            GeetestActivity::class.java,
            GeetestActivity.intent(app, "cid", "risk", "sid")
        ).setup()
        assertEquals("cid", controller.get().intent.getStringExtra(GeetestActivity.EXTRA_CAPTCHA_ID))
        controller.pause().stop().destroy()
    }

    @Test
    fun requiredComponentsAreDeclared() {
        val pm = app.packageManager
        // 启动 Activity
        val launch = pm.getLaunchIntentForPackage(app.packageName)
        assertNotNull(launch)
        assertEquals(MainActivity::class.java.name, launch!!.component?.className)

        // ADB 前台服务
        val service = pm.getServiceInfo(android.content.ComponentName(app, AdbCaptureService::class.java), 0)
        assertNotNull(service)
        assertFalse(service.exported)

        // ShizukuProvider
        val providers = pm.getPackageInfo(app.packageName, PackageManager.GET_PROVIDERS).providers.orEmpty()
        assertTrue(providers.any { it.name == "rikka.shizuku.ShizukuProvider" })

        // 关键权限
        val perms = pm.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()
        assertTrue(perms.contains("android.permission.INTERNET"))
        assertTrue(perms.contains("android.permission.FOREGROUND_SERVICE"))
        assertTrue(perms.contains("android.permission.FOREGROUND_SERVICE_DATA_SYNC"))
        assertTrue(perms.contains("moe.shizuku.manager.permission.API_V23"))
    }

    @Test
    fun exportedComponentsAreMinimal() {
        // 只应导出启动 Activity；其余组件（ADB 服务、极验页）都不导出
        val activities = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_ACTIVITIES).activities.orEmpty()
        // Robolectric 会在合并清单里注入一个 androidx.activity.ComponentActivity 导出占位项，排除之
        val exported = activities.filter { it.exported }.map { it.name }
            .filter { it != "androidx.activity.ComponentActivity" }
        assertEquals(listOf(MainActivity::class.java.name), exported)
    }
}