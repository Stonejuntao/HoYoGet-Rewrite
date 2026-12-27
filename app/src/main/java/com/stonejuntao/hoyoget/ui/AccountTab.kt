package com.stonejuntao.hoyoget.ui

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.stonejuntao.hoyoget.core.GameRole
import com.stonejuntao.hoyoget.core.UserAccount
import com.stonejuntao.hoyoget.net.PassportApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class LoginKind { SMS, PASSWORD, QR, COOKIE }

@Composable
fun AccountTab(vm: AppViewModel) {
    val scroll = rememberScrollState()
    var showLoginChoice by remember { mutableStateOf(false) }
    var loginKind by remember { mutableStateOf<LoginKind?>(null) }
    var showUserManage by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var copiedUid by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!vm.loggedIn) {
            HoyoCard {
                val dark = LocalHoyoColors.current.dark
                val accent = MaterialTheme.colorScheme.primary
                // 米游社账号小胶囊
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (dark) 0.10f else 0.55f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = if (dark) 0.20f else 0.9f), CircleShape)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .background(if (dark) Color(0xFF8DE9FF) else accent, CircleShape),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "米游社账号",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "账号登录获取",
                    fontSize = 30.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "登录米游社后，即可获取原神与绝区零的抽卡分析链接。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroPill("原神", accent = true)
                    HeroPill("绝区零", accent = true)
                    HeroPill("仅限这两款游戏")
                }
                Spacer(Modifier.height(20.dp))
                GlassPrimaryButton(
                    onClick = { showLoginChoice = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("登录米游社")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
        } else {
            val user = vm.currentUser
            HoyoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarCircle(user?.nickname ?: "米", size = 52)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            user?.nickname?.ifBlank { "米游社用户" } ?: "米游社用户",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "米游社 UID：${user?.uid?.ifBlank { "未知" } ?: "未知"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTonalButton(
                        onClick = { showLoginChoice = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("添加新用户") }
                    GlassOutlinedButton(
                        onClick = { showUserManage = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("用户管理") }
                    GlassOutlinedButton(
                        onClick = { showLogoutConfirm = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("退出") }
                }
            }
        }

        if (vm.loggedIn) {
            HoyoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "游戏账号",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (vm.rolesLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    TextButton(onClick = { vm.refreshRoles(silent = false) }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("刷新数据")
                    }
                }
                Spacer(Modifier.height(4.dp))
                when {
                    vm.rolesLoading && vm.roles.isEmpty() -> {
                        CenteredHint("正在获取游戏账号数据……")
                    }
                    vm.roles.isEmpty() -> {
                        Text(
                            "没有查询到符合条件的游戏账号\n账号登录获取仅适用于原神和绝区零",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        )
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            vm.roles.forEach { role ->
                                RoleRow(
                                    role = role,
                                    busy = vm.loading,
                                    onCopyUid = {
                                        vm.copyToClipboard("UID", role.uid)
                                        copiedUid = role.uid
                                        vm.showToast("已复制 UID")
                                    },
                                    onGetLink = { vm.getLink(role) },
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            "此应用为第三方应用，不收集任何用户信息\n数据均保存于本地",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
    }

    if (showLoginChoice) {
        LoginChoiceDialog(
            onSelect = { kind ->
                showLoginChoice = false
                loginKind = kind
            },
            onDismiss = { showLoginChoice = false },
        )
    }
    loginKind?.let { kind ->
        when (kind) {
            LoginKind.SMS -> SmsLoginDialog(vm) { loginKind = null }
            LoginKind.PASSWORD -> PasswordLoginDialog(vm) { loginKind = null }
            LoginKind.QR -> QrLoginDialog(vm) { loginKind = null }
            LoginKind.COOKIE -> CookieLoginDialog(vm) { loginKind = null }
        }
    }
    if (showUserManage) {
        UserManageDialog(vm, onDismiss = { showUserManage = false })
    }
    if (showLogoutConfirm) {
        ConfirmDialog(
            title = "退出登录",
            text = "确定要退出当前米游社账号吗？",
            confirmText = "退出",
            onConfirm = {
                showLogoutConfirm = false
                vm.logout()
            },
            onDismiss = { showLogoutConfirm = false },
        )
    }
}

@Composable
private fun AvatarCircle(text: String, size: Int = 40) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.take(1).ifBlank { "米" },
            color = MaterialTheme.colorScheme.onPrimary,
            style = if (size >= 48) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun RoleRow(role: GameRole, busy: Boolean, onCopyUid: () -> Unit, onGetLink: () -> Unit) {
    val badge = when (role.gameBiz) {
        "hk4e_cn" -> "原神"
        "nap_cn" -> "绝区零"
        else -> "游戏"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                badge.take(2),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "${role.nickname}  Lv.${role.level}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${role.gameName} · ${role.regionName} · UID ${role.uid}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            GlassPrimaryButton(onClick = onGetLink, enabled = !busy) { Text("获取链接") }
            TextButton(onClick = onCopyUid) { Text("复制UID", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
private fun HeroPill(text: String, accent: Boolean = false) {
    val dark = LocalHoyoColors.current.dark
    val primary = MaterialTheme.colorScheme.primary
    val shape = CircleShape
    val fill: Brush = if (accent) {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = if (dark) 0.34f else 0.22f),
                Color(0xFF5FD8FF).copy(alpha = if (dark) 0.20f else 0.30f),
            )
        )
    } else {
        SolidColor(Color.White.copy(alpha = if (dark) 0.08f else 0.55f))
    }
    Box(
        modifier = Modifier
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, Color.White.copy(alpha = if (dark) 0.24f else 0.9f), shape)
            .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        Text(
            text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun LoginOptionRow(
    title: String,
    subtitle: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val dark = LocalHoyoColors.current.dark
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(22.dp)
    val fill: Brush = if (highlighted) {
        Brush.linearGradient(
            listOf(
                accent.copy(alpha = if (dark) 0.30f else 0.20f),
                Color(0xFF5FD8FF).copy(alpha = if (dark) 0.14f else 0.24f),
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.10f else 0.55f),
                Color.White.copy(alpha = if (dark) 0.035f else 0.30f),
            )
        )
    }
    val rim = if (highlighted) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.55f),
                accent.copy(alpha = 0.60f),
                Color(0xFF5FD8FF).copy(alpha = 0.55f),
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.16f else 0.85f),
                Color.White.copy(alpha = if (dark) 0.06f else 0.45f),
            )
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, rim, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (dark) 0.14f else 0.72f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = if (dark) 0.26f else 0.95f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(9.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.95f),
                                Color(0xFF5FD8FF).copy(alpha = 0.95f),
                            )
                        ),
                        CircleShape,
                    ),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (highlighted) {
                    Spacer(Modifier.width(7.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(Color(0xFFE7E2FF), Color(0xFFB9ECFF))),
                                CircleShape,
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text("推荐", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF12142E))
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun LoginChoiceDialog(onSelect: (LoginKind) -> Unit, onDismiss: () -> Unit) {
    // 液态玻璃 Bottom Sheet（与概念稿一致）
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(RoundedCornerShape(40.dp), strong = true, solidBase = true)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 2.dp)
                        .size(width = 38.dp, height = 5.dp)
                        .background(Color.White.copy(alpha = 0.42f), CircleShape),
                )
                Column(Modifier.padding(horizontal = 8.dp)) {
                    Text(
                        "选择登录方式",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "登录米游社账号，获取原神 / 绝区零抽卡分析链接",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(2.dp))
                LoginOptionRow("扫码登录", "使用米游社 App 扫一扫", highlighted = true) { onSelect(LoginKind.QR) }
                LoginOptionRow("短信验证码登录", "手机号 + 验证码快速登录") { onSelect(LoginKind.SMS) }
                LoginOptionRow("账号密码登录", "使用米游社账号与密码") { onSelect(LoginKind.PASSWORD) }
                LoginOptionRow("Cookies 登录", "粘贴已有 Cookie 获取") { onSelect(LoginKind.COOKIE) }
                Spacer(Modifier.height(2.dp))
                GlassOutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("取消") }
            }
        }
    }
}

@Composable
private fun SmsLoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var mobile by remember { mutableStateOf("") }
    var captcha by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var challenge by remember { mutableStateOf<PassportApi.AigisChallenge?>(null) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val validate = res.data?.getStringExtra(GeetestActivity.EXTRA_VALIDATE)
        val ch = challenge
        if (res.resultCode == Activity.RESULT_OK && validate != null && ch != null) {
            val aigis = vm.passport.aigisHeader(ch.sessionId, validate)
            scope.launch {
                sending = true
                val r = withContext(Dispatchers.IO) { vm.passport.sendSmsCaptcha(mobile, aigis) }
                sending = false
                when (r) {
                    is PassportApi.SmsResult.Sent -> {
                        vm.showToast("验证码已发送")
                        countdown = 60
                    }
                    is PassportApi.SmsResult.NeedAigis -> vm.showToast("人机验证未通过，请重试")
                    is PassportApi.SmsResult.Failed -> vm.showToast(r.message)
                }
            }
        } else {
            vm.showToast("已取消人机验证")
        }
    }

    fun sendCode() {
        if (sending) return
        if (mobile.length < 6) {
            vm.showToast("请输入正确的手机号")
            return
        }
        scope.launch {
            sending = true
            val r = withContext(Dispatchers.IO) { vm.passport.sendSmsCaptcha(mobile) }
            sending = false
            when (r) {
                is PassportApi.SmsResult.Sent -> {
                    vm.showToast("验证码已发送")
                    countdown = 60
                }
                is PassportApi.SmsResult.NeedAigis -> {
                    challenge = r.challenge
                    launcher.launch(
                        GeetestActivity.intent(context, r.challenge.gt, r.challenge.riskType, r.challenge.sessionId)
                    )
                }
                is PassportApi.SmsResult.Failed -> vm.showToast(r.message)
            }
        }
    }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            countdown -= 1
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("短信验证码登录") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(11) },
                    label = { Text("手机号（中国大陆 +86）") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = captcha,
                        onValueChange = { captcha = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text("验证码") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    GlassOutlinedButton(onClick = { sendCode() }, enabled = !sending && countdown == 0) {
                        Text(if (countdown > 0) "${countdown}s" else "获取验证码")
                    }
                }
                Text(
                    "验证码为米游社登录验证码；如提示需要人机验证，会打开极验验证页。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !sending && mobile.isNotBlank() && captcha.isNotBlank(),
                onClick = {
                    scope.launch {
                        sending = true
                        try {
                            val res = withContext(Dispatchers.IO) { vm.passport.loginBySms(mobile, captcha) }
                            sending = false
                            if (res.mid.isBlank()) {
                                // 理论上 token 与 mid 同时返回
                                val fixedMid = withContext(Dispatchers.IO) {
                                    runCatching { vm.passport.getUidByStoken(res.mid.ifBlank { "x" }, res.stoken) }.getOrNull()
                                }
                                if (fixedMid.isNullOrBlank()) {
                                    vm.showToast("登录失败：未获取到账号 mid")
                                    return@launch
                                }
                                onDismiss()
                                vm.loginWithStoken(fixedMid, res.stoken)
                            } else {
                                onDismiss()
                                vm.loginWithStoken(res.mid, res.stoken)
                            }
                        } catch (e: Exception) {
                            sending = false
                            vm.showToast(e.message ?: "验证码登录失败")
                        }
                    }
                },
            ) { Text("登录") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun PasswordLoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var account by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var challenge by remember { mutableStateOf<PassportApi.AigisChallenge?>(null) }
    var aigis by remember { mutableStateOf("") }
    var submitTrigger by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val validate = res.data?.getStringExtra(GeetestActivity.EXTRA_VALIDATE)
        val ch = challenge
        if (res.resultCode == Activity.RESULT_OK && validate != null && ch != null) {
            aigis = vm.passport.aigisHeader(ch.sessionId, validate)
            submitTrigger++
        } else {
            vm.showToast("已取消人机验证")
        }
    }

    fun submit(withAigis: String) {
        if (busy) return
        if (account.isBlank() || password.isBlank()) {
            vm.showToast("请输入账号和密码")
            return
        }
        scope.launch {
            busy = true
            try {
                val r = withContext(Dispatchers.IO) { vm.passport.loginByPassword(account, password, withAigis) }
                busy = false
                when (r) {
                    is PassportApi.PasswordResult.Success -> {
                        onDismiss()
                        vm.loginWithStoken(r.mid, r.stoken)
                    }
                    is PassportApi.PasswordResult.NeedAigis -> {
                        challenge = r.challenge
                        launcher.launch(
                            GeetestActivity.intent(context, r.challenge.gt, r.challenge.riskType, r.challenge.sessionId)
                        )
                    }
                    is PassportApi.PasswordResult.Failed -> vm.showToast(r.message)
                }
            } catch (e: Exception) {
                busy = false
                vm.showToast(e.message ?: "登录失败")
            }
        }
    }

    LaunchedEffect(submitTrigger) {
        if (submitTrigger > 0) submit(aigis)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("账号密码登录") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = account,
                    onValueChange = { account = it },
                    label = { Text("米游社账号（手机号 / 邮箱）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("密码") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "账号与密码会经 RSA 加密后提交给米游社官方接口，本应用不会保存密码。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = { submit(aigis) }, enabled = !busy) { Text("登录") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun QrLoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var ticket by remember { mutableStateOf<PassportApi.QrTicket?>(null) }
    var statusText by remember { mutableStateOf("正在获取二维码……") }
    var expired by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reloadKey) {
        ticket = null
        expired = false
        statusText = "正在获取二维码……"
        try {
            val t = withContext(Dispatchers.IO) { vm.passport.createQrLogin() }
            ticket = t
            statusText = "请使用米游社 App 扫码登录"
        } catch (e: Exception) {
            statusText = "获取二维码失败：${e.message ?: "网络异常"}"
        }
    }

    LaunchedEffect(ticket) {
        val t = ticket ?: return@LaunchedEffect
        while (isActive) {
            delay(1500)
            val s = withContext(Dispatchers.IO) { runCatching { vm.passport.queryQrStatus(t.ticket) }.getOrNull() }
            if (s == null) continue
            when (s.state) {
                PassportApi.QrState.INIT -> Unit
                PassportApi.QrState.SCANNED -> statusText = "已扫码，请在手机上确认登录"
                PassportApi.QrState.EXPIRED -> {
                    expired = true
                    statusText = "二维码已过期，点击刷新"
                    return@LaunchedEffect
                }
                PassportApi.QrState.CONFIRMED -> {
                    onDismiss()
                    vm.loginWithStoken(s.mid, s.stoken)
                    return@LaunchedEffect
                }
                PassportApi.QrState.ERROR -> statusText = s.message.ifBlank { "查询扫码状态失败" }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(shape = RoundedCornerShape(34.dp), strong = true, solidBase = true) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("扫码登录", style = MaterialTheme.typography.titleLarge)
                val bmp = remember(ticket?.url) {
                    ticket?.url?.let { runCatching { generateQr(it) }.getOrNull() }
                }
                if (bmp != null && !expired) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "登录二维码",
                        modifier = Modifier
                            .size(240.dp)
                            .background(Color.White, RoundedCornerShape(14.dp))
                            .padding(8.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("暂无二维码", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(statusText, style = MaterialTheme.typography.bodyMedium)
                Row {
                    if (expired) {
                        GlassPrimaryButton(onClick = { reloadKey++ }) { Text("刷新二维码") }
                    }
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }
            }
            }
        }
    }
}

private fun generateQr(text: String): Bitmap {
    val size = 512
    val hints = mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.MARGIN to 1,
    )
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    for (y in 0 until size) {
        for (x in 0 until size) {
            pixels[y * size + x] = if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE
        }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return bmp
}

@Composable
private fun CookieLoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cookies 登录") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "从浏览器或其它工具复制米游社 Cookies（需包含 stoken 与 mid / ltuid），粘贴到下方。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Cookies") },
                    placeholder = { Text("stoken=...; mid=...;") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = {
                    onDismiss()
                    vm.loginWithCookie(text)
                },
            ) { Text("登录") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun UserManageDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("用户管理") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "多用户管理：可切换、导出 Cookies 或删除已保存的米游社账号。\n导出的Cookies可以在兼容的软件上互通登录\n为了保证你的账号安全，请不要轻易将此Cookies泄露给他人",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                vm.userList.forEach { user ->
                    val isCurrent = user.mid == vm.currentMid
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AvatarCircle(user.nickname.ifBlank { "米" }, 36)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    user.nickname.ifBlank { "米游社用户" } + if (isCurrent) "（当前）" else "",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "UID ${user.uid.ifBlank { "未知" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            if (!isCurrent) {
                                TextButton(onClick = {
                                    onDismiss()
                                    vm.switchUser(user)
                                }) { Text("切换") }
                            }
                            TextButton(onClick = { vm.exportCookies(user) }) { Text("导出Cookies") }
                            TextButton(onClick = { vm.deleteUser(user) }) { Text("删除") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}