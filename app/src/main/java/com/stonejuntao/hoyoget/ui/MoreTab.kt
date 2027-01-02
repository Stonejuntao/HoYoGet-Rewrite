package com.stonejuntao.hoyoget.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stonejuntao.hoyoget.core.Announcement
import com.stonejuntao.hoyoget.core.AppInfo

/** 更多：帮助与设置入口（对照原版 yr2 分享列表 + bv.java 更多菜单）。 */
@Composable
fun MoreTab(vm: AppViewModel, onOpen: (Screen) -> Unit) {
    val context = LocalContext.current
    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HoyoCard {
            Text("帮助", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SettingItem("分享", "把 HoYoGet 分享给朋友") {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "HoYoGet，一个快捷获取米家游戏抽卡分析链接的工具！官网地址：https://www.hoyoget.com/")
                }
                runCatching { context.startActivity(Intent.createChooser(share, "分享 HoYoGet")) }
                    .onFailure { vm.showToast("无法打开分享面板") }
            }
            SettingItem("使用文档", "https://www.hoyoget.com/docs/site/") {
                openUrl(context, "https://www.hoyoget.com/docs/site/", vm)
            }
            SettingItem("疑难解答", "https://www.hoyoget.com/docs/site/troubleshooting/") {
                openUrl(context, "https://www.hoyoget.com/docs/site/troubleshooting/", vm)
            }
            SettingItem("反馈与建议", "https://www.hoyoget.com/feedback/") {
                openUrl(context, "https://www.hoyoget.com/feedback/index.html?randomId=${vm.prefs.randomId}", vm)
            }
        }

        HoyoCard {
            Text("关于与更新", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SettingItem("公告与消息", vm.bannerText ?: "查看公告与消息") { onOpen(Screen.Messages) }
            SettingItem("检查更新", "当前版本 ${AppInfo.VERSION_NAME}") { vm.checkUpdate() }
            SettingItem("设置", "全局、ADB、外观与数据") { onOpen(Screen.Settings) }
            SettingItem("关于 HoYoGet", "版本 ${AppInfo.VERSION_NAME}") { onOpen(Screen.About) }
        }

        Text(
            "© 2024-2026 ${AppInfo.DEVELOPER_NAME}\n此应用为第三方应用，不收集任何用户信息，数据均保存于本地",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
    }

    infoDialog?.let { (title, content) ->
        InfoDialog(title, content, onDismiss = { infoDialog = null })
    }
}

@Composable
fun MessagesScreen(vm: AppViewModel) {
    var selected by remember { mutableStateOf<Announcement?>(null) }
    LaunchedEffect(Unit) { vm.loadAnnouncements() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (vm.announcements.isEmpty()) {
            CenteredHint(if (vm.announcementsLoaded) "暂无公告与消息" else "正在获取公告与消息……")
        } else {
            vm.announcements.forEach { item ->
                HoyoCard(modifier = Modifier) {
                    Column(modifier = Modifier.fillMaxWidth().padding(0.dp)) {
                        Text(
                            item.title.ifBlank { "公告" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (item.time.isNotBlank()) {
                            Text(
                                item.time,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            item.content.take(120),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
    selected?.let { item ->
        InfoDialog(
            title = item.title.ifBlank { "公告" },
            content = (if (item.time.isNotBlank()) "${item.time}\n\n" else "") + item.content,
            onDismiss = { selected = null },
        )
    }
}

fun openUrl(context: Context, url: String, vm: AppViewModel) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        vm.showToast("无法打开链接：没有可用的浏览器")
    }
}