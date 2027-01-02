package com.stonejuntao.hoyoget.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stonejuntao.hoyoget.R
import com.stonejuntao.hoyoget.core.ApkDownloader
import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.core.MarkdownText
import com.stonejuntao.hoyoget.core.UpdateInfo
import kotlinx.coroutines.delay

/** 获取成功弹窗（对照原版 yj.java）。 */
@Composable
fun LinkResultDialog(vm: AppViewModel, url: String) {
    val context = LocalContext.current
    val prefs = vm.prefs
    val showUrl = prefs.showUrl
    val jump = prefs.jumpToWx
    AlertDialog(
        onDismissRequest = { vm.finishLinkDialog() },
        title = { Text("获取成功") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("已获取到抽卡分析链接并复制到剪贴板\n可前往抽卡分析小程序粘贴使用")
                if (showUrl) {
                    Spacer(Modifier.height(8.dp))
                    SelectionContainer {
                        Text(
                            url,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (jump) {
                    Spacer(Modifier.height(10.dp))
                    GlassOutlinedButton(
                        onClick = {
                            vm.copyToClipboard("HoYoGet", url)
                            val pkg = vm.wxTargets.firstOrNull { it.id == prefs.selectedWxTargetId }?.appId.orEmpty()
                            val launched = try {
                                val intent = if (pkg.isNotBlank()) {
                                    context.packageManager.getLaunchIntentForPackage("com.tencent.mm")?.setPackage("com.tencent.mm")
                                } else {
                                    context.packageManager.getLaunchIntentForPackage("com.tencent.mm")
                                }
                                if (intent != null) {
                                    context.startActivity(intent)
                                    true
                                } else false
                            } catch (_: Exception) {
                                false
                            }
                            vm.showToast(if (launched) "已复制链接，请粘贴到抽卡分析小程序" else "已复制链接，请打开微信小程序粘贴")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("前往抽卡分析") }
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.finishLinkDialog() }) { Text("确定") } },
        dismissButton = {
            TextButton(onClick = {
                vm.copyToClipboard("HoYoGet", url)
                vm.showToast("已复制到剪贴板")
            }) { Text("复制链接") }
        },
    )
}

/** 赞赏码弹窗：微信扫码赞赏（原版 donate 页面已 404，改为应用内直接展示赞赏码）。 */
@Composable
fun DonateQrDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("赞赏码") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "如果 HoYoGet 帮到了你，欢迎请我喝杯奶茶 ☕\n长按图片保存，或用微信「扫一扫」识别",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Image(
                    painter = painterResource(R.drawable.pay_qr),
                    contentDescription = "微信赞赏码",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}

/** 赞助提示弹窗（获取若干次后出现），直接展示赞赏码。 */
@Composable
fun DonateDialog(vm: AppViewModel, count: Int) {
    AlertDialog(
        onDismissRequest = { vm.dialog = null },
        title = { Text("赞赏 HoYoGet") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "HoYoGet 已经为你获取 $count 次链接啦！\n" +
                        "HoYoGet 是免费的开源第三方应用，如果你觉得好用，欢迎扫码赞赏支持。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Image(
                    painter = painterResource(R.drawable.pay_qr),
                    contentDescription = "微信赞赏码",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
            }
        },
        confirmButton = { TextButton(onClick = { vm.dialog = null }) { Text("关闭") } },
        dismissButton = { TextButton(onClick = { vm.dialog = null }) { Text("以后再说") } },
    )
}

/** 发现新版本弹窗：更新说明去 Markdown 标记 + 一键下载（应用内进度 + 下载完直接拉起安装）。 */
@Composable
fun UpdateDialog(vm: AppViewModel, info: UpdateInfo) {
    val context = LocalContext.current
    var downloadId by remember { mutableStateOf<Long?>(null) }
    var progress by remember { mutableStateOf(0f) }
    // 0 待下载 / 1 下载中 / 2 已下载 / 3 下载失败
    var state by remember { mutableStateOf(0) }
    val segments = remember(info.content) {
        MarkdownText.toSegments(info.content.ifBlank { "点击「一键下载」获取新版安装包。" })
    }
    val targetUrl = info.downloadUrl.ifBlank { AppInfo.LATEST_RELEASE_URL }

    fun install(uri: Uri) {
        val ok = runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        }.isSuccess
        vm.showToast(if (ok) "下载完成，请在安装界面确认安装" else "下载完成，可在通知栏点击安装")
    }

    LaunchedEffect(downloadId) {
        val id = downloadId ?: return@LaunchedEffect
        while (true) {
            val st = ApkDownloader.query(context, id)
            if (st == null) {
                state = 3
                break
            }
            progress = st.progress
            if (st.success) {
                progress = 1f
                state = 2
                break
            }
            if (st.failed) {
                state = 3
                break
            }
            delay(400)
        }
        if (state == 2) ApkDownloader.contentUri(context, id)?.let { install(it) }
    }

    AlertDialog(
        onDismissRequest = { if (state != 1) vm.dialog = null },
        title = { Text("发现新版本") },
        text = {
            Column {
                Text(
                    "版本：${info.versionName}" + if (info.size.isNotBlank()) "（${info.size}）" else "",
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    segments.forEachIndexed { index, seg ->
                        if (index > 0) {
                            Spacer(Modifier.height(if (seg.kind == MarkdownText.Kind.HEADING) 10.dp else 4.dp))
                        }
                        when (seg.kind) {
                            MarkdownText.Kind.HEADING -> Text(
                                seg.text,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            MarkdownText.Kind.BULLET -> Text(
                                "· ${seg.text}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            MarkdownText.Kind.TEXT -> Text(
                                seg.text,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                if (state == 1 || state == 2) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (state == 2) "下载完成" else "正在下载 ${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state == 3) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "自动下载失败，可点下方「浏览器下载」改用浏览器获取。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "在浏览器中打开 GitHub Release 页面",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { openUrl(context, targetUrl, vm) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when (state) {
                    0, 3 -> {
                        val id = ApkDownloader.enqueue(context, info.downloadUrl, info.versionName)
                        if (id == null) {
                            vm.showToast("无法启动下载，已改用浏览器")
                            openUrl(context, targetUrl, vm)
                        } else {
                            downloadId = id
                            state = 1
                            progress = 0f
                            vm.showToast("已开始下载新版本")
                        }
                    }
                    1 -> vm.showToast("正在下载，请稍候")
                    2 -> ApkDownloader.contentUri(context, downloadId ?: -1L)?.let { install(it) }
                }
            }) {
                Text(
                    when (state) {
                        1 -> "下载中…"
                        2 -> "安装"
                        3 -> "重试下载"
                        else -> "一键下载"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = {
                vm.dialog = null
                if (state == 0 || state == 3) openUrl(context, targetUrl, vm)
            }) { Text("浏览器下载") }
        },
    )
}

@Composable
fun GlobalDialogs(vm: AppViewModel) {
    when (val d = vm.dialog) {
        is VmDialog.LinkResult -> LinkResultDialog(vm, d.url)
        is VmDialog.Donate -> DonateDialog(vm, d.count)
        is VmDialog.Update -> UpdateDialog(vm, d.info)
        is VmDialog.Message -> InfoDialog(d.title, d.content, onDismiss = { vm.dialog = null })
        null -> Unit
    }
}