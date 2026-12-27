package com.stonejuntao.hoyoget.adb

import kotlinx.coroutines.flow.MutableSharedFlow

/** ADB 抓取过程中服务 → 界面的事件。 */
sealed interface AdbEvent {
    data object Started : AdbEvent
    /** 日志流中已匹配到链接（继续抓取，等待用户点「停止获取」）。 */
    data class UrlDetected(val url: String) : AdbEvent
    /** 完成：已复制到剪贴板。 */
    data class UrlFound(val url: String) : AdbEvent
    /** 停止时没有捕获到任何链接。 */
    data object StoppedEmpty : AdbEvent
    data class Error(val message: String) : AdbEvent
    data object Stopped : AdbEvent
}

object AdbBus {
    val events = MutableSharedFlow<AdbEvent>(extraBufferCapacity = 32)
    fun emit(e: AdbEvent) {
        events.tryEmit(e)
    }
}