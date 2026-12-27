package com.stonejuntao.hoyoget.adb

import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Shizuku / Stellar 用户服务：运行在 ADB shell（uid 2000）特权进程中执行命令。
 * 注意：Shizuku 通过反射直接实例化本类并当作 IBinder 使用，因此必须是 IShellService.Stub 的子类。
 */
class ShellUserService : IShellService.Stub() {

    override fun exec(command: String): String = runCatching {
        val p = ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start()
        val out = BufferedReader(InputStreamReader(p.inputStream, Charsets.UTF_8), 8192).use { it.readText() }
        p.waitFor()
        out
    }.getOrElse { "ERR: ${it.message}" }

    override fun destroy() {
        System.exit(0)
    }
}
