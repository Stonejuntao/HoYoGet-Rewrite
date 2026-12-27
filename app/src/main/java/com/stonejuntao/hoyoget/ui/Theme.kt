package com.stonejuntao.hoyoget.ui

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.stonejuntao.hoyoget.core.Prefs

/** 16 个预设强调色（与原版设置页一致）。 */
val PRESET_ACCENTS: List<Pair<String, Long>> = listOf(
    "默认紫" to 0xFF6650A4L,
    "米游社蓝" to 0xFF51A7E0L,
    "柠檬黄" to 0xFFFCB333L,
    "草绿" to 0xFF63BA47L,
    "森绿" to 0xFF228B22L,
    "橄榄绿" to 0xFF7F8000L,
    "青绿" to 0xFF15B29FL,
    "宝蓝" to 0xFF057AFEL,
    "靛青" to 0xFF6064EAL,
    "蜜橙" to 0xFFF7811DL,
    "珊瑚橙" to 0xFFFF7F50L,
    "巧克力" to 0xFFD3691FL,
    "粉红" to 0xFFF7509EL,
    "赤褐" to 0xFFA42B2AL,
    "朱红" to 0xFFE1383FL,
    "石墨灰" to 0xFF989898L,
)

data class HoyoColors(
    val dark: Boolean,
    val accent: Color,
    val cardColor: Color,
    val hasBgImage: Boolean,
    /** 液态玻璃透明度倍率（由外观设置里的「卡片透明度」滑块决定）。 */
    val glassScale: Float = 1f,
)

val LocalHoyoColors = staticCompositionLocalOf {
    HoyoColors(dark = true, accent = Color(0xFF9A82DB), cardColor = Color(0xFF2B2930), hasBgImage = false)
}

fun blendColors(fg: Color, bg: Color, alpha: Float): Color {
    val a = alpha.coerceIn(0f, 1f)
    return Color(
        red = fg.red * a + bg.red * (1 - a),
        green = fg.green * a + bg.green * (1 - a),
        blue = fg.blue * a + bg.blue * (1 - a),
        alpha = 1f,
    )
}

@Composable
fun HoYoGetTheme(prefs: Prefs, tick: Int, content: @Composable () -> Unit) {
    // tick 参与读取，设置变化时触发重组
    val themeMode = remember(tick) { prefs.theme }
    val accentMode = remember(tick) { prefs.accentMode }
    val presetColor = remember(tick) { prefs.accentColor }
    val rgbSpeed = remember(tick) { prefs.rgbSpeed }
    val cardAlphaNormal = remember(tick) { prefs.cardAlphaNormal }
    val cardAlphaBg = remember(tick) { prefs.cardAlphaBg }
    val bgPath = remember(tick) { prefs.bgImagePath }
    val bgColor = remember(tick) { prefs.bgImageColor }

    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current

    val accent: Color = when (accentMode) {
        1 -> Color(presetColor)
        2 -> {
            val transition = rememberInfiniteTransition(label = "rgb")
            val duration = (6000 / rgbSpeed.coerceIn(0.1f, 10f)).toInt().coerceAtLeast(200)
            val hue by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(duration, easing = LinearEasing), RepeatMode.Restart),
                label = "hue",
            )
            Color.hsv(hue, 0.62f, 0.95f)
        }
        3 -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dyn = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                dyn.primary
            } else {
                if (dark) Color(0xFF9A82DB) else Color(0xFF6650A4)
            }
        }
        4 -> if (bgColor != 0L) Color(bgColor) else Color(presetColor)
        else -> if (dark) Color(0xFF9A82DB) else Color(0xFF6650A4)
    }

    val scheme: ColorScheme = if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = if (accent.luminanceCompat() > 0.55f) Color.Black else Color.White,
            primaryContainer = blendColors(accent, Color(0xFF141218), 0.35f),
            onPrimaryContainer = Color.White,
            secondary = accent,
            surface = Color(0xFF0E1024),
            background = Color(0xFF070818),
            onSurface = Color(0xFFF2F4FF),
            onSurfaceVariant = Color(0xFFB9BFDF),
            outline = Color.White.copy(alpha = 0.42f),
            surfaceContainerHigh = Color(0xFF1B1D3A),
            surfaceVariant = Color(0xFF23264A),
            surfaceContainer = Color(0xFF191B34),
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = if (accent.luminanceCompat() > 0.55f) Color.Black else Color.White,
            primaryContainer = blendColors(accent, Color.White, 0.18f),
            onPrimaryContainer = Color(0xFF1C1B1F),
            secondary = accent,
            surface = Color(0xFFF8F9FF),
            background = Color(0xFFEEF2FF),
            onSurface = Color(0xFF11142E),
            onSurfaceVariant = Color(0xFF4E557F),
            outline = Color(0xFF7C85B4),
            surfaceContainerHigh = Color(0xFFE9EDFF),
            surfaceVariant = Color(0xFFE2E7FD),
            surfaceContainer = Color(0xFFEDF0FF),
        )
    }

    val hasBg = bgPath.isNotEmpty()
    val cardColor = if (hasBg) {
        blendColors(scheme.surfaceContainerHigh, scheme.background, cardAlphaBg.coerceIn(0.3f, 1f))
    } else {
        blendColors(
            scheme.surfaceContainerHigh,
            scheme.background,
            0.65f + cardAlphaNormal.coerceIn(0f, 1f) * 0.3f
        )
    }

    // 卡片透明度滑块 → 玻璃材质透明度倍率（0.72 更实、1.24 更透亮）
    val alphaSlider = if (hasBg) cardAlphaBg else cardAlphaNormal
    val glassScale = 0.68f + alphaSlider.coerceIn(0f, 1f) * 0.62f

    CompositionLocalProvider(LocalHoyoColors provides HoyoColors(dark, accent, cardColor, hasBg, glassScale)) {
        MaterialTheme(colorScheme = scheme) {
            // 液态玻璃：整个应用铺极光渐变背景（自定义背景图会覆盖其上），内容透明叠放
            androidx.compose.foundation.layout.Box(
                modifier = androidx.compose.ui.Modifier
                    .fillMaxSize()
                    .background(scheme.background),
            ) {
                AuroraBackground()
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                ) {
                    content()
                }
            }
        }
    }
}

private fun Color.luminanceCompat(): Float {
    fun channel(c: Float) = if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}