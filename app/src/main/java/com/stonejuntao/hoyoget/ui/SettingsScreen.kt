package com.stonejuntao.hoyoget.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stonejuntao.hoyoget.core.AppInfo
import java.io.File

@Composable
fun SettingsScreen(vm: AppViewModel, onOpen: (Screen) -> Unit) {
    val prefs = vm.prefs
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }

    fun update(block: () -> Unit) {
        block()
        vm.bumpSettings()
        tick++
    }

    val showUrl = remember(tick) { prefs.showUrl }
    val jumpToWx = remember(tick) { prefs.jumpToWx }
    val showDonateTip = remember(tick) { prefs.showDonateTip }
    val defaultPage = remember(tick) { prefs.defaultPage }
    val selectedWx = remember(tick) { prefs.selectedWxTargetId }
    val compat = remember(tick) { prefs.adbExecMode == 1 }
    val themeMode = remember(tick) { prefs.theme }
    val accentMode = remember(tick) { prefs.accentMode }
    val accentColor = remember(tick) { prefs.accentColor }
    val rgbSpeed = remember(tick) { prefs.rgbSpeed }
    val cardAlphaNormal = remember(tick) { prefs.cardAlphaNormal }
    val cardAlphaBg = remember(tick) { prefs.cardAlphaBg }
    val bgPath = remember(tick) { prefs.bgImagePath }
    val bgColor = remember(tick) { prefs.bgImageColor }
    val wxTargets = vm.wxTargets

    var choiceDialog by remember { mutableStateOf<String?>(null) }
    var colorPicker by remember { mutableStateOf(false) }
    var confirmClearCookies by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val file = File(context.filesDir, "bg_img_${System.currentTimeMillis()}.img")
                context.contentResolver.openInputStream(uri)!!.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                val color = extractDominantColor(file)
                val old = prefs.bgImagePath
                prefs.bgImagePath = file.absolutePath
                if (color != 0L) prefs.bgImageColor = color else prefs.bgImageColor = prefs.accentColor
                if (old.isNotEmpty() && old != file.absolutePath) runCatching { File(old).delete() }
                update { }
                vm.showToast("已设置背景图片")
            } catch (e: Exception) {
                vm.showToast("设置背景图片失败：${e.message ?: "未知错误"}")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---------------- 全局 ----------------
        HoyoCard {
            SectionTitle("全局")
            SwitchItem(
                title = "显示获取到的链接",
                subtitle = "获取成功后，在弹窗中显示结果，无法自动复制到剪贴板的用户可开启，便于手动复制。",
                checked = showUrl,
                onCheckedChange = { v -> update { prefs.showUrl = v } },
            )
            SwitchItem(
                title = "显示跳转按钮",
                subtitle = "获取成功后，在弹窗中显示跳转到抽卡分析工具（微信 / 小程序）的按钮。",
                checked = jumpToWx,
                onCheckedChange = { v -> update { prefs.jumpToWx = v } },
            )
            SettingItem(
                title = "设置跳转目标",
                subtitle = if (selectedWx.isBlank()) "微信 / 小程序（目前仅支持部分小程序）"
                else (wxTargets.firstOrNull { it.id == selectedWx }?.name ?: "已选择：$selectedWx"),
                onClick = { choiceDialog = "wx" },
            )
            SettingItem(
                title = "默认页面",
                subtitle = listOf("账号登录获取", "ADB 获取", "云游戏获取").getOrElse(defaultPage) { "账号登录获取" },
                onClick = { choiceDialog = "page" },
            )
            SwitchItem(
                title = "显示赞助提示",
                subtitle = "获取成功后在弹窗中显示赞助提示。",
                checked = showDonateTip,
                onCheckedChange = { v -> update { prefs.showDonateTip = v } },
            )
        }

        // ---------------- ADB ----------------
        HoyoCard {
            SectionTitle("ADB")
            SwitchItem(
                title = "兼容模式",
                subtitle = "不持续读取日志流，改为循环读取当前日志缓冲（logcat -d），适配部分设备。",
                checked = compat,
                onCheckedChange = { v -> update { prefs.adbExecMode = if (v) 1 else 0 } },
            )
        }

        // ---------------- 云游戏 ----------------
        HoyoCard {
            SectionTitle("云游戏")
            SettingItem(
                title = "WebView 内核",
                subtitle = "系统 WebView（原版在线兼容内核服务已停止）",
                onClick = { choiceDialog = "kernel" },
            )
        }

        // ---------------- 外观 ----------------
        HoyoCard {
            SectionTitle("外观")
            SettingItem(
                title = "外观模式",
                subtitle = listOf("跟随系统", "白昼", "极夜").getOrElse(themeMode) { "极夜" },
                onClick = { choiceDialog = "theme" },
            )
            SettingItem(
                title = "强调色模式",
                subtitle = listOf("跟随外观", "预设颜色", "RGB 炫彩", "跟随系统主题", "跟随背景图片").getOrElse(accentMode) { "跟随系统主题" },
                onClick = { choiceDialog = "accent" },
            )
            if (accentMode == 1) {
                Text("预设颜色", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(6.dp))
                PresetColorGrid(selected = accentColor) { color ->
                    update { prefs.accentColor = color }
                }
                TextButton(onClick = { colorPicker = true }) { Text("颜色选择器（自定义颜色）") }
            }
            if (accentMode == 2) {
                Text("RGB 速率：${"%.1f".format(rgbSpeed)}", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = rgbSpeed,
                    onValueChange = { v -> update { prefs.rgbSpeed = v } },
                    valueRange = 0.2f..5f,
                )
            }
            if (accentMode == 4) {
                Text(
                    "当前背景图片主题色：${if (bgColor != 0L) "#%06X".format(bgColor and 0xFFFFFF) else "未取色（使用预设紫）"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "卡片透明度（普通）：${"%.2f".format(cardAlphaNormal)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = cardAlphaNormal,
                onValueChange = { v -> update { prefs.cardAlphaNormal = v } },
                valueRange = 0f..1f,
            )
            if (bgPath.isNotEmpty()) {
                Text(
                    "卡片透明度（背景图）：${"%.2f".format(cardAlphaBg)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = cardAlphaBg,
                    onValueChange = { v -> update { prefs.cardAlphaBg = v } },
                    valueRange = 0.1f..1f,
                )
            }
            SettingItem(
                title = "使用背景图片",
                subtitle = if (bgPath.isNotEmpty()) "已设置背景图片（点击更换）" else "选择一张图片作为应用背景",
                onClick = { imagePicker.launch("image/*") },
            )
            if (bgPath.isNotEmpty()) {
                SettingItem(
                    title = "移除背景图片",
                    subtitle = "恢复默认纯色背景",
                    onClick = {
                        val old = prefs.bgImagePath
                        update {
                            prefs.bgImagePath = ""
                            prefs.bgImageColor = 0L
                        }
                        runCatching { File(old).delete() }
                    },
                )
            }
            SettingItem(
                title = "重置外观设置",
                subtitle = "恢复默认跟随系统外观、跟随系统主题强调色",
                onClick = {
                    update { prefs.resetThemeToDefault() }
                    vm.showToast("已重置外观设置")
                },
            )
        }

        // ---------------- 协议与关于 ----------------
        HoyoCard {
            SectionTitle("协议与关于")
            SettingItem("用户协议与隐私政策", "查看用户协议与隐私政策") { onOpen(Screen.Agreement) }
            SettingItem("关于 HoYoGet", "版本 ${AppInfo.VERSION_NAME}（${AppInfo.VERSION_CODE}）") { onOpen(Screen.About) }
        }

        // ---------------- 清除数据 ----------------
        HoyoCard {
            SectionTitle("清除数据")
            SettingItem("清除 WebView Cookies", "清除云游戏页面保存的 Cookies") { confirmClearCookies = true }
            SettingItem("清除本地数据 / 重置应用", "清除后将无法恢复") { confirmReset = true }
        }
        Spacer(Modifier.height(12.dp))
    }

    when (choiceDialog) {
        "page" -> ChoiceDialog(
            title = "默认页面",
            options = listOf("账号登录获取", "ADB 获取", "云游戏获取"),
            selectedIndex = defaultPage,
            onSelect = { idx ->
                update { prefs.defaultPage = idx }
                choiceDialog = null
            },
            onDismiss = { choiceDialog = null },
        )
        "theme" -> ChoiceDialog(
            title = "外观模式",
            options = listOf("跟随系统", "白昼", "极夜"),
            selectedIndex = themeMode,
            onSelect = { idx ->
                update { prefs.theme = idx }
                choiceDialog = null
            },
            onDismiss = { choiceDialog = null },
        )
        "accent" -> ChoiceDialog(
            title = "强调色模式",
            options = listOf("跟随外观", "预设颜色", "RGB 炫彩", "跟随系统主题", "跟随背景图片"),
            selectedIndex = accentMode,
            onSelect = { idx ->
                update { prefs.accentMode = idx }
                choiceDialog = null
            },
            onDismiss = { choiceDialog = null },
        )
        "wx" -> {
            val options = if (wxTargets.isEmpty()) listOf("暂无可用跳转目标（默认微信）") else wxTargets.map { it.name.ifBlank { it.id } }
            val selectedIdx = wxTargets.indexOfFirst { it.id == selectedWx }
            ChoiceDialog(
                title = "设置跳转目标",
                options = options,
                selectedIndex = selectedIdx,
                onSelect = { idx ->
                    if (wxTargets.isNotEmpty()) update { prefs.selectedWxTargetId = wxTargets[idx].id }
                    choiceDialog = null
                },
                onDismiss = { choiceDialog = null },
            )
        }
        "kernel" -> InfoDialog(
            title = "WebView 内核",
            content = "当前使用系统 WebView 内核。\n\n原版此项会从服务器下载兼容内核（约 500MB）用于解决部分设备云游戏黑屏问题；" +
                "由于原版服务已停止，重写版不再提供在线内核下载，默认使用系统 WebView。" +
                "如遇到云游戏页面异常，请更新系统「Android System WebView」。",
            onDismiss = { choiceDialog = null },
        )
    }

    if (colorPicker) {
        ColorPickerDialog(
            initial = accentColor,
            onConfirm = { color ->
                colorPicker = false
                update {
                    prefs.accentMode = 1
                    prefs.accentColor = color
                }
            },
            onDismiss = { colorPicker = false },
        )
    }
    if (confirmClearCookies) {
        ConfirmDialog(
            title = "清除 WebView Cookies",
            text = "确定要清除云游戏 WebView 保存的 Cookies 吗？清除后可能需要重新登录云游戏。",
            onConfirm = {
                confirmClearCookies = false
                vm.clearWebViewCookies()
            },
            onDismiss = { confirmClearCookies = false },
        )
    }
    if (confirmReset) {
        ConfirmDialog(
            title = "清除本地数据",
            text = "确认要清除本地数据并重置到初始状态吗？注意，清除后将无法恢复！",
            confirmText = "清除",
            onConfirm = {
                confirmReset = false
                vm.clearAppData()
            },
            onDismiss = { confirmReset = false },
        )
    }
    infoDialog?.let { (t, c) -> InfoDialog(t, c, onDismiss = { infoDialog = null }) }
}

@Composable
private fun PresetColorGrid(selected: Long, onSelect: (Long) -> Unit) {
    val rows = PRESET_ACCENTS.chunked(8)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (name, value) ->
                    val isSelected = selected == value
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(Color(value.toInt()), CircleShape)
                            .then(
                                if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                else Modifier
                            )
                            .clickable { onSelect(value) },
                    )
                }
                repeat(8 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ColorPickerDialog(initial: Long, onConfirm: (Long) -> Unit, onDismiss: () -> Unit) {
    val initColor = Color(initial.toInt())
    var r by remember { mutableFloatStateOf(initColor.red * 255f) }
    var g by remember { mutableFloatStateOf(initColor.green * 255f) }
    var b by remember { mutableFloatStateOf(initColor.blue * 255f) }
    val color = Color(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("颜色选择器") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(color, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "#%02X%02X%02X".format(r.toInt(), g.toInt(), b.toInt()),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text("R：${r.toInt()}", style = MaterialTheme.typography.bodySmall)
                Slider(value = r, onValueChange = { r = it }, valueRange = 0f..255f)
                Text("G：${g.toInt()}", style = MaterialTheme.typography.bodySmall)
                Slider(value = g, onValueChange = { g = it }, valueRange = 0f..255f)
                Text("B：${b.toInt()}", style = MaterialTheme.typography.bodySmall)
                Slider(value = b, onValueChange = { b = it }, valueRange = 0f..255f)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val c = color
                val argb = android.graphics.Color.argb(255, (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt())
                onConfirm(argb.toLong() and 0xFFFFFFFFL)
            }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

/** 从图片提取主题色（偏重高饱和像素，并保证作为强调色时足够明亮）。 */
fun extractDominantColor(file: File): Long {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 96 || bounds.outHeight / sample > 96) sample *= 2
        val bmp = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return 0L
        var r = 0.0
        var g = 0.0
        var b = 0.0
        var w = 0.0
        val hsv = FloatArray(3)
        for (y in 0 until bmp.height) {
            for (x in 0 until bmp.width) {
                val p = bmp.getPixel(x, y)
                android.graphics.Color.colorToHSV(p, hsv)
                val weight = 0.15 + hsv[1] * hsv[1]
                r += android.graphics.Color.red(p) * weight
                g += android.graphics.Color.green(p) * weight
                b += android.graphics.Color.blue(p) * weight
                w += weight
            }
        }
        if (w <= 0.0) return 0L
        var color = android.graphics.Color.rgb((r / w).toInt().coerceIn(0, 255), (g / w).toInt().coerceIn(0, 255), (b / w).toInt().coerceIn(0, 255))
        android.graphics.Color.colorToHSV(color, hsv)
        hsv[1] = hsv[1].coerceAtLeast(0.35f)
        hsv[2] = hsv[2].coerceAtLeast(0.6f)
        color = android.graphics.Color.HSVToColor(hsv)
        (color.toLong() and 0xFFFFFFFFL)
    } catch (_: Exception) {
        0L
    }
}