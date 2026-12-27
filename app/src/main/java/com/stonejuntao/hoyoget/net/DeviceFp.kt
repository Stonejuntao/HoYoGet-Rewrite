package com.stonejuntao.hoyoget.net

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.core.Prefs
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * 设备指纹注册（对应原版 i70.C / i70.D）：
 *   POST https://public-data-api.mihoyo.com/device-fp/api/getFp
 * 请求体包含 device_id / seed_id / seed_time / platform / device_fp / app_name /
 * ext_fields（设备环境 JSON）/ bbs_device_id（UUID.nameUUIDFromBytes(device_id)）。
 * 注册失败时原版回退为随机 16 进制串。
 */
object DeviceFp {

    fun deviceId(context: Context, prefs: Prefs): String {
        var id = prefs.androidId
        if (id.isBlank()) {
            id = runCatching {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            }.getOrNull().orEmpty()
            if (id.isBlank()) id = UUID.randomUUID().toString()
            prefs.androidId = id
        }
        return id
    }

    fun deviceName(): String = "${Build.MANUFACTURER} ${Build.MODEL}".trim()

    fun deviceModel(): String = Build.MODEL ?: "Unknown"

    fun ensure(context: Context, prefs: Prefs): String {
        val cached = prefs.fp
        if (cached.length >= 8) return cached

        val deviceId = deviceId(context, prefs)
        var seedId = prefs.fpSeedId
        if (seedId.isBlank()) {
            seedId = UUID.randomUUID().toString()
            prefs.fpSeedId = seedId
        }
        var seedTime = prefs.fpSeedTime
        if (seedTime <= 0L) {
            seedTime = System.currentTimeMillis()
            prefs.fpSeedTime = seedTime
        }
        val seedFp = Ds.randomDigits(10)

        val body = JSONObject()
            .put("device_id", deviceId)
            .put("seed_id", seedId)
            .put("seed_time", seedTime.toString())
            .put("platform", "2")
            .put("device_fp", seedFp)
            .put("app_name", "bbs_cn")
            .put("ext_fields", extFields(context))
            .put("bbs_device_id", UUID.nameUUIDFromBytes(deviceId.toByteArray()).toString())

        val headers = mapOf(
            "User-Agent" to AppInfo.UA,
            "Accept" to "application/json",
            "Content-Type" to "application/json; charset=utf-8",
        )
        val result = runCatching {
            Http.postJson("https://public-data-api.mihoyo.com/device-fp/api/getFp", body, headers)
        }.getOrNull()
        val fp = result?.json?.optJSONObject("data")?.optString("device_fp").orEmpty()
        val finalFp = if (fp.isNotBlank()) fp else if (result?.retcode() == 0) seedFp else randomHex(16)
        prefs.fp = finalFp
        return finalFp
    }

    private fun randomHex(len: Int): String {
        val chars = "0123456789abcdef"
        return buildString { repeat(len) { append(chars[(Math.random() * 16).toInt()]) } }
    }

    /** 对应原版 i70.D() 的 ext_fields。 */
    fun extFields(context: Context): String {
        val dm = DisplayMetrics()
        runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(dm)
        }
        var appInstallDiff = -99L
        var appUpdateDiff = -99L
        runCatching {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            val now = System.currentTimeMillis()
            appInstallDiff = (now - pi.firstInstallTime) / 1000
            appUpdateDiff = (now - pi.lastUpdateTime) / 1000
        }
        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val ramStat = runCatching { StatFs("/proc/meminfo") }.getOrNull()
        val isRoot = if (Build.TAGS?.contains("test-keys") == true ||
            listOf("/system/xbin/su", "/system/bin/su", "/system/app/Superuser.apk").any { File(it).exists() }
        ) 1 else 0

        val ext = JSONObject()
            .put("proxyStatus", 0)
            .put("isRoot", isRoot)
            .put("aaid", "error_1008003")
            .put("oaid", "error_1008003")
            .put("vaid", "error_1008003")
            .put("accelerometer", 0)
            .put("gyroscope", 0)
            .put("magnetometer", 0)
            .put("appInstallTimeDiff", appInstallDiff)
            .put("appUpdateTimeDiff", appUpdateDiff)
            .put("appMemory", Runtime.getRuntime().maxMemory().toString())
            .put("batteryStatus", 100)
            .put("chargeStatus", 1)
            .put("hasKeyboard", 0)
            .put("isAirMode", 0)
            .put("isMockLocation", 0)
            .put("networkType", "wifi")
            .put("ringMode", 2)
            .put("simState", 5)
            .put("emulatorStatus", if (Build.FINGERPRINT.contains("generic") || Build.MODEL.contains("sdk")) 1 else 0)
            .put("debugStatus", if (Build.TYPE == "user") 0 else 1)
            .put("board", Build.BOARD ?: "unknown")
            .put("brand", Build.BRAND ?: "unknown")
            .put("buildTags", Build.TAGS ?: "unknown")
            .put("buildTime", Build.TIME)
            .put("buildType", Build.TYPE ?: "user")
            .put("buildUser", Build.USER ?: "unknown")
            .put("cpuType", Build.SUPPORTED_ABIS.joinToString(","))
            .put("deviceInfo", Build.DEVICE ?: "unknown")
            .put("deviceName", Build.DEVICE ?: "unknown")
            .put("deviceType", Build.TYPE ?: "user")
            .put("devId", "REL")
            .put("display", Build.DISPLAY ?: "unknown")
            .put("hardware", Build.HARDWARE ?: "unknown")
            .put("hostname", "localhost")
            .put("manufacturer", Build.MANUFACTURER ?: "unknown")
            .put("model", Build.MODEL ?: "unknown")
            .put("osVersion", Build.VERSION.RELEASE ?: "15")
            .put("packageName", context.packageName)
            .put("packageVersion", AppInfo.VERSION_NAME)
            .put("productName", Build.PRODUCT ?: "unknown")
            .put("ramCapacity", Runtime.getRuntime().totalMemory())
            .put("ramRemain", Runtime.getRuntime().freeMemory())
            .put("romCapacity", stat?.totalBytes ?: 0L)
            .put("romRemain", stat?.availableBytes ?: 0L)
            .put("sdCapacity", 0L)
            .put("sdRemain", 0L)
            .put("screenSize", "${dm.widthPixels}x${dm.heightPixels}")
            .put("sdkVersion", Build.VERSION.SDK_INT.toString())
            .put("isTablet", if ((context.resources.configuration.smallestScreenWidthDp >= 600)) 1 else 0)
            .put("ui_mode", "normal")
        return ext.toString()
    }
}