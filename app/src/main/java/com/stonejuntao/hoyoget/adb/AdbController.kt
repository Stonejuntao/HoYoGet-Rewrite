package com.stonejuntao.hoyoget.adb

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * ADB 执行方式封装（Shizuku / Root）。
 * 对照原版 br2.java：状态区分的 4 种 Shizuku 状态 + 3 种 Root 状态。
 *
 * Shizuku 13+ 已把 Shizuku.newProcess 设为私有，官方推荐通过 UserService 在
 * ADB shell（uid 2000）特权进程中执行命令（对照原版 ShizukuAdbService）。
 */
object AdbController {

    const val METHOD_SHIZUKU = 0
    const val METHOD_ROOT = 1

    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val STELLAR_PACKAGE = "roro.stellar.manager"

    enum class State { RUNNING, NOT_INSTALLED, NOT_RUNNING, NO_PERMISSION, READY }

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var remote: IShellService? = null

    @Volatile
    private var binding = false

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun isShizukuInstalled(context: Context): Boolean {
        val pm = context.packageManager
        return try {
            pm.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        } catch (_: Exception) {
            try {
                pm.getPackageInfo(STELLAR_PACKAGE, 0)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun managerPackage(context: Context): String? {
        val pm = context.packageManager
        return try {
            pm.getPackageInfo(STELLAR_PACKAGE, 0)
            STELLAR_PACKAGE
        } catch (_: Exception) {
            try {
                pm.getPackageInfo(SHIZUKU_PACKAGE, 0)
                SHIZUKU_PACKAGE
            } catch (_: Exception) {
                null
            }
        }
    }

    fun isShizukuAlive(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun shizukuVersion(): Int = try {
        Shizuku.getVersion()
    } catch (_: Throwable) {
        -1
    }

    fun hasShizukuPermission(): Boolean = try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun requestShizukuPermission(requestCode: Int) {
        try {
            Shizuku.requestPermission(requestCode)
        } catch (_: Throwable) {
        }
    }

    fun shizukuState(context: Context): State {
        if (!isShizukuInstalled(context) && !isShizukuAlive()) return State.NOT_INSTALLED
        if (!isShizukuAlive()) return State.NOT_RUNNING
        if (!hasShizukuPermission()) return State.NO_PERMISSION
        return State.READY
    }

    // ---------------- Shizuku 用户服务 ----------------

    /** 绑定 Shizuku 用户服务（幂等）。 */
    @Synchronized
    fun ensureShizukuBound(context: Context? = appContext) {
        if (remote != null || binding) return
        val ctx = context ?: return
        if (!isShizukuAlive() || !hasShizukuPermission()) return
        binding = true
        val args = Shizuku.UserServiceArgs(ComponentName(ctx, ShellUserService::class.java))
            .tag("hoyoget-shell")
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(false)
            .version(1)
        val conn = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                remote = try {
                    IShellService.Stub.asInterface(service)
                } catch (_: Throwable) {
                    null
                }
                binding = false
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                remote = null
                binding = false
            }
        }
        try {
            Shizuku.bindUserService(args, conn)
        } catch (_: Throwable) {
            binding = false
        }
    }

    fun waitShizukuBound(timeoutMs: Long): Boolean {
        var waited = 0L
        while (remote == null && waited < timeoutMs) {
            try {
                Thread.sleep(100)
            } catch (_: InterruptedException) {
                return false
            }
            waited += 100
        }
        return remote != null
    }

    fun isRemoteReady(): Boolean = remote != null

    fun execRemote(command: String): String? = try {
        remote?.exec(command)
    } catch (_: Throwable) {
        null
    }

    // ---------------- Root ----------------

    enum class RootState { READY, DENIED, UNAVAILABLE }

    fun rootState(): RootState {
        return try {
            val p = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
            // 关闭 stdin，避免 su 等待输入密码而一直挂起
            runCatching { p.outputStream.close() }
            val finished = p.waitFor(2500, java.util.concurrent.TimeUnit.MILLISECONDS)
            if (!finished) {
                runCatching { p.destroyForcibly() }
                return RootState.DENIED
            }
            val out = p.inputStream.bufferedReader().use { it.readText() }
            if (p.exitValue() == 0 && out.contains("uid=0")) RootState.READY else RootState.DENIED
        } catch (_: Exception) {
            RootState.UNAVAILABLE
        }
    }

    // ---------------- 执行 ----------------

    /** Root 身份的长驻进程（用于流式读取 logcat）。Shizuku 模式下用 [exec] 轮询。 */
    fun newRootProcess(cmd: String): Process =
        ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()

    /** 一次性执行命令并返回输出（Shizuku 走用户服务，Root 走 su -c）。 */
    fun exec(method: Int, cmd: String): String {
        if (method == METHOD_ROOT) {
            val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
            val out = BufferedReader(InputStreamReader(p.inputStream)).use { r ->
                val sb = StringBuilder()
                while (true) {
                    val line = r.readLine() ?: break
                    sb.append(line).append('\n')
                }
                sb.toString()
            }
            runCatching { p.waitFor() }
            return out
        }
        ensureShizukuBound()
        if (!waitShizukuBound(1500)) return ""
        return execRemote(cmd) ?: ""
    }
}