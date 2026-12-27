package com.stonejuntao.hoyoget.ui

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.stonejuntao.hoyoget.adb.GachaLinkParser
import com.stonejuntao.hoyoget.core.CloudGame

/**
 * 云游戏获取（对照原版 fv.java / or2.java）：
 * 在 WebView 里打开云·原神 / 云·星穹铁道（或自定义 URL），
 * 通过 shouldInterceptRequest 拦截包含抽卡链接的请求 → 复制到剪贴板 → 弹窗提示。
 */
@Composable
fun CloudTab(vm: AppViewModel) {
    val context = LocalContext.current
    val handler = remember { Handler(Looper.getMainLooper()) }
    var currentUrl by remember { mutableStateOf<String?>(null) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showKernelDialog by remember { mutableStateOf(false) }
    var showCannotGet by remember { mutableStateOf(false) }
    var showBlackScreen by remember { mutableStateOf(false) }
    var lastCaptured by remember { mutableStateOf<String?>(null) }
    var lastResult by remember { mutableStateOf<String?>(null) }

    fun onLinkFound(url: String) {
        handler.post {
            if (url == lastCaptured) return@post
            lastCaptured = url
            lastResult = url
            vm.copyToClipboard("HoYoGet", url)
            vm.prefs.getUrlCount = vm.prefs.getUrlCount + 1
            vm.dialog = VmDialog.LinkResult(url)
        }
    }

    val url = currentUrl
    if (url == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HoyoCard {
                Text("云游戏获取", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "进入云游戏后，打开抽卡历史记录页面，即可获取到链接。\n不需要 Root 或 Shizuku。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HoyoCard {
                Text("选择云游戏", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassPrimaryButton(
                        onClick = {
                            lastCaptured = null
                            lastResult = null
                            currentUrl = CloudGame.GENSHIN.defaultUrl
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("云·原神") }
                    GlassPrimaryButton(
                        onClick = {
                            lastCaptured = null
                            lastResult = null
                            currentUrl = CloudGame.STAR_RAIL.defaultUrl
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("云·星穹铁道") }
                }
                Spacer(Modifier.height(8.dp))
                GlassOutlinedButton(
                    onClick = { showUrlDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("使用自定义页面 / 输入 URL") }
            }
            HoyoCard {
                Text("操作步骤", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "1.进入抽卡界面，打开历史记录\n" +
                        "原神：抽卡页面左下方点击「历史记录」按钮\n" +
                        "崩铁：抽卡页面左下方点击「查看详情」按钮\n" +
                        "2.程序会自动获取到链接，并复制到剪贴板\n" +
                        "3.如果打开页面后没有提示，可以尝试多翻几页历史记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            HoyoCard(modifier = Modifier.padding(8.dp)) {
                Text(
                    "进入云游戏后，打开抽卡历史记录页面，即可获取到链接",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "1.进入抽卡界面，打开历史记录（原神：「历史记录」；崩铁：「查看详情」）\n" +
                        "2.程序会自动获取到链接，并复制到剪贴板\n" +
                        "3.没有提示就多翻几页历史记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassOutlinedButton(
                        onClick = { showExitConfirm = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("退出云游戏获取", style = MaterialTheme.typography.labelMedium) }
                    GlassTonalButton(
                        onClick = { currentUrl = null; lastCaptured = null },
                        modifier = Modifier.weight(1f),
                    ) { Text("切换页面", style = MaterialTheme.typography.labelMedium) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassOutlinedButton(
                        onClick = { showUrlDialog = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("输入 URL", style = MaterialTheme.typography.labelMedium) }
                    GlassOutlinedButton(
                        onClick = { showKernelDialog = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("切换 Webview 内核", style = MaterialTheme.typography.labelMedium) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { showCannotGet = true }) { Text("无法获取到链接？", style = MaterialTheme.typography.labelMedium) }
                    TextButton(onClick = { showBlackScreen = true }) { Text("云游戏黑屏/断连/不可用？", style = MaterialTheme.typography.labelMedium) }
                }
            }
            CloudWebView(
                modifier = Modifier.fillMaxWidth().weight(1f),
                url = url,
                onLinkFound = { onLinkFound(it) },
            )
        }
    }

    if (showUrlDialog) {
        TextInputDialog(
            title = "输入 URL",
            label = "页面地址",
            initial = url ?: "",
            placeholder = "https://ys.mihoyo.com/cloud/#/",
            onConfirm = { input ->
                showUrlDialog = false
                val u = input.trim()
                if (u.startsWith("http://") || u.startsWith("https://")) {
                    lastCaptured = null
                    lastResult = null
                    currentUrl = u
                } else {
                    vm.showToast("请输入以 http:// 或 https:// 开头的地址")
                }
            },
            onDismiss = { showUrlDialog = false },
        )
    }
    if (showExitConfirm) {
        ConfirmDialog(
            title = "退出云游戏获取",
            text = "退出后，若要再次进入游戏，需要重新排队\n确定要退出吗？",
            confirmText = "退出",
            onConfirm = {
                showExitConfirm = false
                currentUrl = null
                lastCaptured = null
            },
            onDismiss = { showExitConfirm = false },
        )
    }
    if (showKernelDialog) {
        val ua = remember { runCatching { WebSettings.getDefaultUserAgent(context) }.getOrNull() ?: "系统 WebView" }
        InfoDialog(
            title = "切换 Webview 内核",
            content = "当前内核：系统 WebView\n$ua\n\n" +
                "原版在线下载兼容内核的服务已停止，重写版默认使用系统 WebView 内核。" +
                "如果云游戏黑屏、断连或无法加载，请尝试在应用商店更新「Android System WebView」。",
            onDismiss = { showKernelDialog = false },
        )
    }
    if (showCannotGet) {
        InfoDialog(
            title = "无法获取到链接？",
            content = "1. 进入云游戏后请先进入抽卡界面。\n" +
                "2. 打开历史记录页面（原神：左下方「历史记录」；崩铁：左下方「查看详情」）。\n" +
                "3. 如果没有提示，请多翻几页历史记录（加载下一页时会再次请求记录接口）。\n" +
                "4. 若仍无法获取，可能是云游戏页面结构变化，可尝试「使用自定义页面 / 输入 URL」打开对应云游戏页面。",
            onDismiss = { showCannotGet = false },
        )
    }
    if (showBlackScreen) {
        InfoDialog(
            title = "云游戏黑屏/断连/不可用？",
            content = "1. 云游戏需要稳定的网络连接，请检查网络后刷新页面。\n" +
                "2. 排队时间过长、云游戏服务器繁忙时可能出现黑屏或断连，请退出后重新进入排队。\n" +
                "3. 部分设备系统 WebView 版本过旧会导致页面无法正常渲染，请更新「Android System WebView」。\n" +
                "4. 云游戏服务本身可能调整或维护，若官方网页无法打开，则本功能也无法使用。",
            onDismiss = { showBlackScreen = false },
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun CloudWebView(modifier: Modifier, url: String, onLinkFound: (String) -> Unit) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): WebResourceResponse? {
                        val u = request?.url?.toString()
                        if (u != null) {
                            val found = GachaLinkParser.findUrlInText(u)
                            if (found != null) onLinkFound(found)
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val u = request?.url?.toString()
                        if (u != null) {
                            val found = GachaLinkParser.findUrlInText(u)
                            if (found != null) {
                                onLinkFound(found)
                                return true
                            }
                        }
                        return false
                    }
                }
                tag = url
                loadUrl(url)
            }
        },
        update = { webView ->
            if (webView.tag != url) {
                webView.tag = url
                webView.loadUrl(url)
            }
        },
        onRelease = { webView ->
            runCatching {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.destroy()
            }
        },
    )
}