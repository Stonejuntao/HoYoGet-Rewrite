package com.stonejuntao.hoyoget.ui

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stonejuntao.hoyoget.core.AppInfo
import com.stonejuntao.hoyoget.core.UpdateInfo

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

/** 赞助提示弹窗。 */
@Composable
fun DonateDialog(vm: AppViewModel, count: Int) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = { vm.dialog = null },
        title = { Text("赞助 HoYoGet") },
        text = {
            Text(
                "HoYoGet 已经为你获取 $count 次链接啦！\n" +
                    "HoYoGet 是免费的开源第三方应用，如果你觉得好用，欢迎赞助支持我们。"
            )
        },
        confirmButton = {
            TextButton(onClick = {
                vm.dialog = null
                openUrl(context, "https://www.hoyoget.com/donate/", vm)
            }) { Text("赞助我们") }
        },
        dismissButton = { TextButton(onClick = { vm.dialog = null }) { Text("以后再说") } },
    )
}

/** 发现新版本弹窗。 */
@Composable
fun UpdateDialog(vm: AppViewModel, info: UpdateInfo) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = { vm.dialog = null },
        title = { Text("发现新版本") },
        text = {
            Column {
                Text(
                    "版本：${info.versionName}" + if (info.size.isNotBlank()) "（${info.size}）" else "",
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(info.content.ifBlank { "请前往 GitHub Releases 下载新版本。" })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                vm.dialog = null
                openUrl(context, info.downloadUrl.ifBlank { AppInfo.OFFICIAL_SITE }, vm)
            }) { Text("前往下载") }
        },
        dismissButton = { TextButton(onClick = { vm.dialog = null }) { Text("稍后再说") } },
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