package com.stonejuntao.hoyoget.ui

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    data object About : Screen
    data object Agreement : Screen
    data object Messages : Screen
}

@Composable
fun HoYoGetApp(vm: AppViewModel) {
    val prefs = vm.prefs
    val tick = vm.settingsTick
    val context = LocalContext.current

    LaunchedEffect(vm.toastMessage) {
        val msg = vm.toastMessage
        if (msg != null) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            vm.clearToast()
        }
    }

    HoYoGetTheme(prefs, tick) {
        // 背景由主题里的 AuroraBackground 提供；此处只负责叠加自定义背景图、内容与弹窗
        Box(modifier = Modifier.fillMaxSize()) {
            val bgPath = remember(tick) { prefs.bgImagePath }
            if (bgPath.isNotEmpty()) {
                AppBackground(bgPath)
            }
            if (!vm.consented) {
                ConsentScreen(vm)
            } else {
                AppContent(vm)
            }
            GlobalDialogs(vm)
            if (vm.loading) LoadingOverlay(true, vm.loadingText)
        }
    }
}

@Composable
private fun AppBackground(path: String) {
    val bitmap = remember(path) {
        runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }
    if (bitmap == null) return
    val dark = LocalHoyoColors.current.dark
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = if (dark) 0.45f else 0.35f)),
    )
}

@Composable
private fun AppContent(vm: AppViewModel) {
    var stack by remember { mutableStateOf(listOf<Screen>(Screen.Home)) }
    BackHandler(enabled = stack.size > 1) { stack = stack.dropLast(1) }
    val screen = stack.last()
    Surface(color = Color.Transparent, modifier = Modifier.fillMaxSize()) {
        if (screen == Screen.Home) {
            HomeScaffold(vm) { stack = stack + it }
        } else {
            SubScreen(screen, vm, onBack = { stack = stack.dropLast(1) }, onOpen = { stack = stack + it })
        }
    }
}

@Composable
private fun SubScreen(screen: Screen, vm: AppViewModel, onBack: () -> Unit, onOpen: (Screen) -> Unit) {
    val title = when (screen) {
        Screen.Settings -> "设置"
        Screen.About -> "关于 HoYoGet"
        Screen.Agreement -> "用户协议与隐私政策"
        Screen.Messages -> "公告与消息"
        else -> ""
    }
    Column(modifier = Modifier.fillMaxSize()) {
        // 玻璃返回按钮 + 大标题
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(onClick = onBack, contentDescription = "返回") {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                title,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when (screen) {
            Screen.Settings -> SettingsScreen(vm) { stackScreen -> onOpen(stackScreen) }
            Screen.About -> AboutScreen(vm)
            Screen.Agreement -> AgreementScreen()
            Screen.Messages -> MessagesScreen(vm)
            else -> Unit
        }
    }
}

@Composable
private fun HomeScaffold(vm: AppViewModel, onOpen: (Screen) -> Unit) {
    var tab by remember { mutableIntStateOf(vm.prefs.defaultPage.coerceIn(0, 2)) }
    // 与原版一致：主标题下方带来源副标题（原版 TabLayout 两行标题）
    val tabs = listOf(
        LiquidTabSpec("账号登录获取", "原神 | 绝区零") { tint ->
            Icon(Icons.Default.Person, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        },
        LiquidTabSpec("ADB获取", "全部米游") { tint ->
            Icon(Icons.Default.Build, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        },
        LiquidTabSpec("云游戏获取", "原神 | 崩铁") { tint ->
            Icon(Icons.Default.Star, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        },
        LiquidTabSpec("更多", "") { tint ->
            DotsIcon(color = tint)
        },
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部栏：渐变光点 + 品牌文字 + 两个圆形玻璃图标按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .background(
                            Brush.linearGradient(listOf(Color(0xFFB6A6FF), Color(0xFF5FD8FF))),
                            CircleShape,
                        ),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "HoYoGet",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                GlassIconButton(onClick = { onOpen(Screen.Settings) }, contentDescription = "设置") {
                    Icon(Icons.Default.Settings, contentDescription = "设置", modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                GlassIconButton(onClick = { tab = 3 }, contentDescription = "更多") {
                    Icon(Icons.Default.MoreVert, contentDescription = "更多", modifier = Modifier.size(20.dp))
                }
            }
            // 底部留出悬浮胶囊 Tab 栏的高度
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 94.dp),
            ) {
                when (tab) {
                    0 -> AccountTab(vm)
                    1 -> AdbTab(vm)
                    2 -> CloudTab(vm)
                    else -> MoreTab(vm, onOpen)
                }
            }
        }
        LiquidTabBar(
            items = tabs,
            selected = tab,
            onSelect = {
                tab = it
                vm.bumpSettings()
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
        )
    }
}