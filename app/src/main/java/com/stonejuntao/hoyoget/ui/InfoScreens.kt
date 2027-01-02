package com.stonejuntao.hoyoget.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stonejuntao.hoyoget.R
import com.stonejuntao.hoyoget.core.AppInfo

/** 首次启动的协议同意页（对应原版 t.java / x1.java）。 */
@Composable
fun ConsentScreen(vm: AppViewModel) {
    val activity = LocalContext.current as? android.app.Activity
    ConsentContent(onAgree = { vm.consent() }, onExit = { activity?.finish() })
}

@Composable
fun ConsentContent(onAgree: () -> Unit, onExit: () -> Unit) {
    var doc by remember { mutableStateOf<String?>(null) }
    Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color.Transparent) {
        if (doc != null) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                Text(
                    if (doc == "privacy") "HoYoGet 隐私政策" else "HoYoGet 用户协议",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                Text(if (doc == "privacy") PRIVACY_TEXT else AGREEMENT_TEXT, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                GlassPrimaryButton(onClick = { doc = null }, modifier = Modifier.fillMaxWidth()) { Text("我知道了") }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                contentAlignment = Alignment.Center,
            ) {
            GlassPanel(modifier = Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(34.dp), strong = true) {
           Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "欢迎使用 HoYoGet！",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "欢迎使用 HoYoGet！\n在使用 HoYoGet 之前，你需要认真阅读并同意我们的用户协议和隐私政策。",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Row {
                    TextButton(onClick = { doc = "agreement" }) { Text("《用户协议》") }
                    TextButton(onClick = { doc = "privacy" }) { Text("《隐私政策》") }
                }
                Spacer(Modifier.height(24.dp))
                GlassPrimaryButton(
                    onClick = onAgree,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("同意并继续") }
                Spacer(Modifier.height(8.dp))
                GlassOutlinedButton(
                    onClick = onExit,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("不同意并退出") }
            }
            }
            }
        }
    }
}

@Composable
fun AgreementScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text("HoYoGet 用户协议", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(AGREEMENT_TEXT, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))
        Text("HoYoGet 隐私政策", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(PRIVACY_TEXT, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))
    }
}

const val AGREEMENT_TEXT = """欢迎使用 HoYoGet（下称“本应用”）。

1. 本应用是一款第三方工具，用于帮助用户快捷获取米哈游旗下游戏的抽卡分析链接，方便用户在抽卡分析工具中查看自己的抽卡记录。

2. 本应用与米哈游、米游社、HoYoverse 及其关联公司没有任何关系，未获得其授权、认可或赞助。游戏中出现的名称、图标等权利归其各自权利人所有。

3. 用户在使用本应用登录米游社账号或获取抽卡链接时，应遵守相关平台的服务条款。因用户自身原因（包括但不限于账号违规、使用非官方客户端等）导致的账号风险，由用户自行承担。

4. 本应用按“现状”提供，不保证服务不中断或完全无误。因网络、官方接口调整、系统限制等原因导致获取失败时，请尝试更新版本或更换获取方式。

5. 本应用为开源免费软件，禁止任何形式的商业倒卖。原版 HoYoGet 的官网、在线更新、公告与文档服务已停止，重写版保留相同功能入口并以本地内容兜底。

6. 继续使用本应用即表示你已阅读并同意本协议。"""

const val PRIVACY_TEXT = """HoYoGet 隐私政策

1. 本应用为第三方应用，不收集任何用户信息，数据均保存于本地。

2. 登录信息（米游社 stoken / mid、昵称、头像地址、游戏角色列表）仅保存在你的设备本地存储中，用于获取抽卡分析链接与多用户管理，不会上传到除米哈游官方接口以外的任何服务器。

3. 账号密码登录时，账号与密码仅在本地进行 RSA 加密后直接提交给米哈游官方接口，本应用不会保存你的密码。

4. 本应用会访问网络以请求米哈游官方接口（登录、角色列表、genAuthKey、设备指纹）以及原版的更新 / 公告接口（原站已停止服务）。

5. ADB 获取方式需要 Shizuku 或 Root 权限来读取系统日志（logcat），仅用于匹配抽卡分析链接，不会读取或上传其它日志内容。

6. 云游戏获取方式使用系统 WebView 打开官方云游戏页面，并在本地拦截包含抽卡链接的请求。

7. 你可以在“设置 - 清除数据”中清除本地保存的全部数据，或导出 Cookies 以便在兼容的软件之间互通登录。请妥善保管你的 Cookies，不要泄露给他人。

8. 若你继续使用本应用，即表示你同意本隐私政策。"""

@Composable
fun AboutScreen(vm: AppViewModel) {
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    var donateSheet by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        // 液态玻璃应用徽标（渐变圆 + 高光玻璃外环）
        Box(
            modifier = Modifier
                .size(88.dp)
                .glassSurface(androidx.compose.foundation.shape.CircleShape, strong = true),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(androidx.compose.ui.graphics.Color(0xFF8B7BFF), androidx.compose.ui.graphics.Color(0xFF5FD8FF)),
                        ),
                        androidx.compose.foundation.shape.CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "H",
                    color = androidx.compose.ui.graphics.Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("HoYoGet", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            AppInfo.VERSION_NAME,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))

        HoyoCard {
            Text(
                "开发者  |  ${AppInfo.DEVELOPER_NAME}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "此应用为第三方应用，不收集任何用户信息，数据均保存于本地",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "利用有限的课余时间，我们制作出了 HoYoGet。尽管它还不够完美，但我们始终在努力改进！\n如果你喜欢 HoYoGet，可以通过赞助支持我们。你的赞助将用于维持服务器的运行！",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            SettingItem("GitHub 仓库（液态玻璃重写版）", AppInfo.GITHUB_REPO) { openUrl(context, AppInfo.GITHUB_URL, vm) }
            SettingItem("GitHub Releases（一键下载）", "最新版安装包与更新日志") {
                openUrl(context, AppInfo.LATEST_RELEASE_URL, vm)
            }
            SettingItem("赞赏码", "微信赞赏 · 请我喝杯奶茶") { donateSheet = true }
            SettingItem("清除本地数据", "清除所有本地保存的设置与账号数据") { confirmClear = true }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "© 2024-2026 ${AppInfo.DEVELOPER_NAME}\n桂ICP备2026024865号-2A",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "清除本地数据",
            text = "确认要清除本地数据并重置到初始状态吗？注意，清除后将无法恢复！",
            confirmText = "清除",
            onConfirm = {
                confirmClear = false
                vm.clearAppData()
            },
            onDismiss = { confirmClear = false },
        )
    }

    if (donateSheet) {
        DonateQrDialog(onDismiss = { donateSheet = false })
    }
}