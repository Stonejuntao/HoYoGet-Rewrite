package com.stonejuntao.hoyoget.ui

import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stonejuntao.hoyoget.adb.AdbController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

@Composable
fun AdbTab(vm: AppViewModel) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var method by remember { mutableIntStateOf(vm.prefs.adbExecMethod) }
    var shizukuState by remember { mutableStateOf(AdbController.shizukuState(context)) }
    var rootState by remember { mutableStateOf<AdbController.RootState?>(null) }
    var shizukuVersion by remember { mutableIntStateOf(-1) }
    var checkTick by remember { mutableIntStateOf(0) }
    var compat by remember { mutableStateOf(vm.prefs.adbExecMode == 1) }
    var showNoLinkHelp by remember { mutableStateOf(false) }
    var showWhyShizuku by remember { mutableStateOf(false) }

    LaunchedEffect(checkTick, method) {
        shizukuState = withContext(Dispatchers.IO) { AdbController.shizukuState(context) }
        shizukuVersion = withContext(Dispatchers.IO) { AdbController.shizukuVersion() }
        rootState = withContext(Dispatchers.IO) { AdbController.rootState() }
    }

    DisposableEffect(Unit) {
        val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
            mainHandler.post {
                checkTick++
                vm.showToast(if (grantResult == PackageManager.PERMISSION_GRANTED) "Shizuku 授权成功" else "Shizuku 授权被拒绝")
            }
        }
        val binderReceived = Shizuku.OnBinderReceivedListener { mainHandler.post { checkTick++ } }
        val binderDead = Shizuku.OnBinderDeadListener { mainHandler.post { checkTick++ } }
        try {
            Shizuku.addRequestPermissionResultListener(permissionListener)
            Shizuku.addBinderReceivedListener(binderReceived)
            Shizuku.addBinderDeadListener(binderDead)
        } catch (_: Throwable) {
        }
        onDispose {
            try {
                Shizuku.removeRequestPermissionResultListener(permissionListener)
                Shizuku.removeBinderReceivedListener(binderReceived)
                Shizuku.removeBinderDeadListener(binderDead)
            } catch (_: Throwable) {
            }
        }
    }

    val ready = if (method == AdbController.METHOD_SHIZUKU) {
        shizukuState == AdbController.State.READY
    } else {
        rootState == AdbController.RootState.READY
    }

    val statusTitle = if (vm.adbRunning) {
        vm.adbStatus.ifBlank { "正在运行" }
    } else {
        if (method == AdbController.METHOD_SHIZUKU) {
            when (shizukuState) {
                AdbController.State.READY -> "Shizuku 已就绪"
                AdbController.State.NO_PERMISSION -> "Shizuku 未授权"
                AdbController.State.NOT_RUNNING -> "Shizuku 未启动"
                AdbController.State.NOT_INSTALLED -> "Shizuku 未安装"
                AdbController.State.RUNNING -> "正在运行"
            }
        } else {
            when (rootState) {
                AdbController.RootState.READY -> "Root 已就绪"
                AdbController.RootState.DENIED -> "Root 未授权"
                AdbController.RootState.UNAVAILABLE -> "无法使用 Root"
                null -> "正在检查 Root 状态……"
            }
        }
    }

    val statusDetail = when {
        vm.adbRunning && vm.adbStatus.contains("已检测到") ->
            "已捕获到抽卡链接，点击「停止获取」即可完成并复制到剪贴板"
        vm.adbRunning ->
            "到游戏中打开抽卡历史记录页面，再回到 HoYoGet 中点击「停止获取」，即可获取到链接"
        ready ->
            "可以开始获取了\n到游戏中打开抽卡历史记录页面，再回到 HoYoGet 中点击「停止获取」，即可获取到链接"
        method == AdbController.METHOD_SHIZUKU && shizukuState == AdbController.State.NOT_INSTALLED ->
            "请先安装 Shizuku 并启动服务，然后回到此页面点击「重新检查」"
        method == AdbController.METHOD_SHIZUKU && shizukuState == AdbController.State.NOT_RUNNING ->
            "请打开 Shizuku 并启动服务（无线调试 / Root 启动），然后点击「重新检查」"
        method == AdbController.METHOD_SHIZUKU && shizukuState == AdbController.State.NO_PERMISSION ->
            "请点击「前往授权」并允许 HoYoGet 使用 Shizuku"
        method == AdbController.METHOD_ROOT && rootState == AdbController.RootState.DENIED ->
            "请在 Root 管理器中允许 HoYoGet 获取 Root 权限"
        method == AdbController.METHOD_ROOT && rootState == AdbController.RootState.UNAVAILABLE ->
            "当前设备未检测到可用的 Root（su）"
        method == AdbController.METHOD_ROOT && rootState == null ->
            "正在检测 Root 权限……"
        else -> ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 获取方式
        HoyoCard {
            Text("获取方式", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            RadioRow(
                text = "Shizuku（推荐）",
                selected = method == AdbController.METHOD_SHIZUKU,
                onClick = {
                    method = AdbController.METHOD_SHIZUKU
                    vm.prefs.adbExecMethod = AdbController.METHOD_SHIZUKU
                    vm.bumpSettings()
                },
            )
            RadioRow(
                text = "Root",
                selected = method == AdbController.METHOD_ROOT,
                onClick = {
                    method = AdbController.METHOD_ROOT
                    vm.prefs.adbExecMethod = AdbController.METHOD_ROOT
                    vm.bumpSettings()
                },
            )
            SwitchItem(
                title = "兼容模式",
                subtitle = "不持续读取日志流，改为循环读取当前日志缓冲，适配部分设备",
                checked = compat,
                onCheckedChange = { checked ->
                    compat = checked
                    vm.prefs.adbExecMode = if (checked) 1 else 0
                    vm.bumpSettings()
                },
            )
            if (method == AdbController.METHOD_SHIZUKU && shizukuVersion > 0 && shizukuVersion != RECOMMENDED_SHIZUKU_VERSION) {
                Text(
                    "目前推荐的 Shizuku 版本为 $RECOMMENDED_SHIZUKU_VERSION，当前版本为 $shizukuVersion，如遇问题可尝试更换版本。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 状态与操作
        HoyoCard {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    statusTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
            }
            if (statusDetail.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    statusDetail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GlassOutlinedButton(onClick = { checkTick++ }, modifier = Modifier.weight(1f)) { Text("重新检查") }
                if (method == AdbController.METHOD_SHIZUKU && shizukuState != AdbController.State.READY) {
                    GlassOutlinedButton(onClick = {
                        if (shizukuState == AdbController.State.NO_PERMISSION) {
                            AdbController.requestShizukuPermission(REQ_SHIZUKU_PERMISSION)
                        } else {
                            openShizuku(context, vm)
                        }
                    }, modifier = Modifier.weight(1f)) { Text("前往授权") }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (vm.adbRunning) {
                GlassPrimaryButton(
                    onClick = { vm.stopAdb() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("停止获取") }
            } else {
                GlassPrimaryButton(
                    onClick = {
                        checkTick++
                        vm.startAdb()
                    },
                    enabled = ready,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("开始获取") }
            }
            Spacer(Modifier.height(8.dp))
            GlassOutlinedButton(
                onClick = {
                    val next = if (method == AdbController.METHOD_SHIZUKU) AdbController.METHOD_ROOT else AdbController.METHOD_SHIZUKU
                    method = next
                    vm.prefs.adbExecMethod = next
                    vm.bumpSettings()
                    checkTick++
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("切换模式") }
        }

        // 帮助
        HoyoCard {
            Text("帮助", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = { showNoLinkHelp = !showNoLinkHelp }) { Text("无法获取到链接？") }
            if (showNoLinkHelp) {
                Text(
                    "1. 请确认已开始获取后再进入游戏，并打开抽卡历史记录页面（原神：「抽卡」界面左下角「历史记录」；崩铁：「抽卡」界面左下角「查看详情」；绝区零同理）。\n" +
                        "2. 打开历史记录后回到 HoYoGet 点击「停止获取」即可。\n" +
                        "3. 若长时间没有检测到链接，请点击「重新检查」确认 Shizuku 服务正常，或尝试开启「兼容模式」。\n" +
                        "4. 部分系统限制读取日志，可尝试切换为 Root 模式。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { showWhyShizuku = !showWhyShizuku }) { Text("为什么需要 Shizuku") }
            if (showWhyShizuku) {
                Text(
                    "HoYoGet 需要读取系统日志（logcat）来捕获游戏打开抽卡历史记录时产生的抽卡分析链接。" +
                        "Android 高版本限制普通应用读取其它应用的日志，Shizuku 可以让 HoYoGet 以 ADB shell 身份读取 logcat，" +
                        "无需连接电脑。也可以在已 Root 的设备上使用 Root 模式。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun openShizuku(context: Context, vm: AppViewModel) {
    val pm = context.packageManager
    val pkg = try {
        pm.getPackageInfo(AdbController.SHIZUKU_PACKAGE, 0)
        AdbController.SHIZUKU_PACKAGE
    } catch (_: Exception) {
        try {
            pm.getPackageInfo(AdbController.STELLAR_PACKAGE, 0)
            AdbController.STELLAR_PACKAGE
        } catch (_: Exception) {
            ""
        }
    }
    if (pkg.isEmpty()) {
        vm.showToast("未安装 Shizuku，请先安装并启动服务")
        return
    }
    val intent = pm.getLaunchIntentForPackage(pkg)
    if (intent == null) {
        vm.showToast("无法打开 Shizuku")
    } else {
        context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private const val REQ_SHIZUKU_PERMISSION = 10001
private const val RECOMMENDED_SHIZUKU_VERSION = 13