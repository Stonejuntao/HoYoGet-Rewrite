package com.stonejuntao.hoyoget.adb

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.stonejuntao.hoyoget.MainActivity
import com.stonejuntao.hoyoget.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * ADB 获取前台服务（对照原版 u20.java(Shizuku) / wt.java(Root) / i.java(兼容模式)）：
 *  1. `setprop log.tag I; setprop persist.log.tag I`
 *  2. 清空 logcat main 缓冲（logcat -b main -c）
 *  3. 持续读取 `logcat -b main`，用正则匹配抽卡链接并记录最新一条
 *  4. 用户点「停止获取」（或日志流结束）时，若已记录链接 → 写剪贴板 + 通知 + 通过 [AdbBus] 通知界面
 *  兼容模式（Prefs.adbExecMode=1）不持续读流，改为循环 `logcat -b main -d` 轮询（原版 i.java）。
 */
class AdbCaptureService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    @Volatile
    private var currentProcess: Process? = null
    @Volatile
    private var foundUrl: String? = null
    @Volatile
    private var finished = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        AdbController.init(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val method = intent.getIntExtra(EXTRA_METHOD, AdbController.METHOD_SHIZUKU)
                val compat = intent.getBooleanExtra(EXTRA_COMPAT, false)
                startCapture(method, compat)
            }
            ACTION_STOP -> finishCapture()
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(text: String, found: Boolean = false): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(CHANNEL_ID, "ADB 获取", NotificationManager.IMPORTANCE_LOW)
                ch.description = "HoYoGet ADB 获取前台服务通知"
                nm.createNotificationChannel(ch)
            }
        }
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (found) "HoYoGet 已获取到链接" else "HoYoGet ADB 正在运行")
            .setContentText(text)
            .setOngoing(!found)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (!found) {
            val stop = PendingIntent.getService(
                this, 1,
                Intent(this, AdbCaptureService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "停止获取", stop)
        }
        return builder.build()
    }

    private fun startCapture(method: Int, compat: Boolean) {
        if (job?.isActive == true) return
        foundUrl = null
        finished = false
        val notification = buildNotification("使用此通知维持前台服务运行")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        AdbBus.emit(AdbEvent.Started)
        job = scope.launch {
            try {
                if (method == AdbController.METHOD_SHIZUKU) {
                    AdbController.ensureShizukuBound(applicationContext)
                    if (!AdbController.waitShizukuBound(5000)) {
                        AdbBus.emit(AdbEvent.Error("无法连接 Shizuku 服务，请确认已授权并启动服务"))
                        stopForegroundCompat()
                        stopSelf()
                        return@launch
                    }
                }
                runCatching { AdbController.exec(method, "setprop log.tag I; setprop persist.log.tag I") }
                runCatching { AdbController.exec(method, "logcat -b main -c") }
                if (!compat && method == AdbController.METHOD_ROOT) {
                    // Root 普通模式：流式读取 logcat（原版 wt.java）
                    val p = AdbController.newRootProcess("logcat -b main")
                    currentProcess = p
                    BufferedReader(InputStreamReader(p.inputStream)).use { reader ->
                        while (isActive) {
                            val line = reader.readLine() ?: break
                            val url = GachaLinkParser.findUrl(line)
                            if (url != null && url != foundUrl) {
                                foundUrl = url
                                AdbBus.emit(AdbEvent.UrlDetected(url))
                            }
                        }
                    }
                    // 日志流意外结束（进程被杀等）：与点「停止获取」同样处理
                    if (isActive) finishInternal()
                } else {
                    // Shizuku（用户服务）或兼容模式：循环 dump 当前日志缓冲
                    while (isActive) {
                        val text = AdbController.exec(method, "logcat -b main -d -t 4000")
                        val url = GachaLinkParser.findUrlInText(text)
                        if (url != null && url != foundUrl) {
                            foundUrl = url
                            AdbBus.emit(AdbEvent.UrlDetected(url))
                        }
                        delay(if (compat) 800L else 400L)
                    }
                }
            } catch (e: Throwable) {
                if (isActive) {
                    AdbBus.emit(AdbEvent.Error(e.message ?: "ADB 获取异常"))
                    stopForegroundCompat()
                    stopSelf()
                }
            }
        }
    }

    /** 用户点停止（通知栏按钮或界面按钮）。 */
    private fun finishCapture() {
        if (finished) return
        finished = true
        job?.cancel()
        runCatching { currentProcess?.destroy() }
        finishInternal()
    }

    private fun finishInternal() {
        val url = foundUrl
        stopForegroundCompat()
        if (url != null) {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("HoYoGet", url))
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(NOTIF_ID, buildNotification("已获取到链接并复制到剪贴板", found = true))
            AdbBus.emit(AdbEvent.UrlFound(url))
        } else {
            AdbBus.emit(AdbEvent.StoppedEmpty)
        }
        stopSelf()
    }

    private fun stopForegroundCompat() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Throwable) {
        }
    }

    override fun onDestroy() {
        job?.cancel()
        runCatching { currentProcess?.destroy() }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "hoyoget_adb_capture"
        const val NOTIF_ID = 1001
        const val ACTION_START = "com.stonejuntao.hoyoget.action.ADB_START"
        const val ACTION_STOP = "com.stonejuntao.hoyoget.action.ADB_STOP"
        const val EXTRA_METHOD = "method"
        const val EXTRA_COMPAT = "compat"

        fun start(context: Context, method: Int, compat: Boolean) {
            val i = Intent(context, AdbCaptureService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_METHOD, method)
                .putExtra(EXTRA_COMPAT, compat)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(i) else context.startService(i)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, AdbCaptureService::class.java).setAction(ACTION_STOP))
        }
    }
}