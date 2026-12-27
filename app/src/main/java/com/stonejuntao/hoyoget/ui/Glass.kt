package com.stonejuntao.hoyoget.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.sin

/* -------------------------------------------------------------------------------------------------
 *  Liquid Glass 视觉体系（iOS 26 风格）
 *  - AuroraBackground：极光渐变背景（深色「极夜流光」/ 浅色「晨雾虹光」，随系统切换）
 *  - glassSurface：半透明渐变 + 高光描边 + 顶部反光弧的玻璃材质
 *  - LiquidSwitch：可动液态玻璃圆环开关（切换时玻璃球拉伸滑行 + 旋转光环）
 *  - LiquidTabBar：悬浮胶囊玻璃底栏，选中指示器以弹簧滑动 + 流光扫过
 *  - AlertDialog：同签名替换 Material AlertDialog 的液态玻璃弹窗
 * ----------------------------------------------------------------------------------------------- */

/** 液态玻璃背景：用多层径向渐变模拟极光光晕（无需实际模糊，低版本设备也能流畅渲染）。 */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier) {
    val hoyo = LocalHoyoColors.current
    val dark = hoyo.dark
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        fun blob(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alpha),
                        color.copy(alpha = alpha * 0.42f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )
        }

        if (dark) {
            drawRect(
                Brush.linearGradient(
                    listOf(Color(0xFF1A1450), Color(0xFF0C0B2A), Color(0xFF050817)),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.8f, h),
                )
            )
            blob(w * 0.04f, h * 0.02f, w * 1.05f, Color(0xFF8B7BFF), 0.80f)
            blob(w * 1.02f, h * 0.15f, w * 0.95f, Color(0xFF19D6FF), 0.55f)
            blob(w * 0.96f, h * 0.50f, w * 0.90f, Color(0xFFFF4FD8), 0.42f)
            blob(w * 0.02f, h * 0.66f, w * 0.85f, Color(0xFFFFBE5C), 0.28f)
            blob(w * 0.55f, h * 0.98f, w * 0.95f, blendColors(accent, Color(0xFF4D7DFF), 0.5f), 0.48f)
        } else {
            drawRect(
                Brush.linearGradient(
                    listOf(Color(0xFFF3F6FF), Color(0xFFE8F0FF), Color(0xFFFCEFFF)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                )
            )
            blob(w * 0.02f, h * 0.02f, w * 1.05f, Color(0xFF8FAEFF), 0.88f)
            blob(w * 1.02f, h * 0.13f, w * 0.95f, Color(0xFFFFB3E3), 0.90f)
            blob(w * 0.96f, h * 0.48f, w * 0.95f, Color(0xFF7CF7D2), 0.72f)
            blob(w * 0.0f, h * 0.64f, w * 0.9f, Color(0xFFFFD888), 0.76f)
            blob(w * 0.55f, h * 0.95f, w * 0.95f, Color(0xFF86CCFF), 0.72f)
            blob(w * 0.45f, h * 0.30f, w * 0.65f, Color.White, 0.45f)
        }
    }
}

/** 液态玻璃材质：渐变填充 + 内高光 + 顶部反光 + 高光描边 + 彩色投影。 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(30.dp),
    strong: Boolean = false,
    solidBase: Boolean = false,
): Modifier {
    val hoyo = LocalHoyoColors.current
    val dark = hoyo.dark
    val accent = MaterialTheme.colorScheme.primary
    val f = hoyo.glassScale * (if (strong) 1.25f else 1f)

    val top = if (dark) Color.White.copy(alpha = (0.17f * f).coerceAtMost(0.42f))
    else Color.White.copy(alpha = (0.62f * f).coerceAtMost(0.88f))
    val mid = if (dark) Color.White.copy(alpha = (0.05f * f).coerceAtMost(0.16f))
    else Color.White.copy(alpha = (0.28f * f).coerceAtMost(0.62f))
    val bottom = if (dark) blendColors(Color.White, accent, 0.35f).copy(alpha = (0.10f * f).coerceAtMost(0.24f))
    else Color.White.copy(alpha = (0.40f * f).coerceAtMost(0.74f))

    val rim = Brush.linearGradient(
        colors = if (dark) listOf(
            Color.White.copy(alpha = 0.58f),
            Color.White.copy(alpha = 0.10f),
            Color.White.copy(alpha = 0.32f),
        ) else listOf(
            Color.White.copy(alpha = 0.98f),
            Color(0xFF9AA8E8).copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.85f),
        ),
        start = Offset(0f, 0f),
        end = Offset(820f, 520f),
    )
    val highlight = if (dark) 0.26f else 0.60f

    return this
        .shadow(
            elevation = if (dark) 16.dp else 14.dp,
            shape = shape,
            clip = false,
            ambientColor = if (dark) Color.Black.copy(alpha = 0.55f) else Color(0xFF4E5CAA).copy(alpha = 0.40f),
            spotColor = if (dark) accent.copy(alpha = 0.35f) else Color(0xFF4E5CAA).copy(alpha = 0.35f),
        )
        .clip(shape)
        .then(
            // Dialog 独立窗口没有极光背景，用不透明底衬保证玻璃质感与文字可读性
            if (solidBase) Modifier.background(
                if (dark) Color(0xFF15173A).copy(alpha = 0.90f)
                else Color(0xFFF4F6FF).copy(alpha = 0.88f),
                shape,
            ) else Modifier
        )
        .background(
            Brush.linearGradient(
                listOf(top, mid, bottom),
                start = Offset(0f, 0f),
                end = Offset(900f, 700f),
            ),
            shape,
        )
        .drawBehind {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = highlight), Color.Transparent),
                    center = Offset(size.width * 0.14f, 0f),
                    radius = size.width * 1.05f,
                )
            )
        }
        .border(BorderStroke(1.dp, rim), shape)
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(30.dp),
    strong: Boolean = false,
    solidBase: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.glassSurface(shape, strong, solidBase), content = content)
}

/** 圆形玻璃图标按钮（顶栏设置 / 更多 / 返回）。 */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.92f else 1f,
        spring(dampingRatio = 0.5f, stiffness = 600f),
        label = "glassIconScale",
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .glassSurface(CircleShape, strong = true)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
    }
}

/** 玻璃主按钮（对应原版主操作按钮）：深色为珠光白玻璃，浅色为强调色渐变玻璃。 */
@Composable
fun GlassPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val dark = LocalHoyoColors.current.dark
    val accent = MaterialTheme.colorScheme.primary
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.97f else 1f,
        spring(dampingRatio = 0.5f, stiffness = 550f),
        label = "glassBtnScale",
    )
    val shape = CircleShape
    val grad = if (dark) {
        listOf(Color(0xFFF4F6FF), Color(0xFFDDD9FF), Color(0xFFBEE9FF), Color(0xFFECF8FF))
    } else {
        listOf(
            blendColors(accent, Color(0xFF5B78FF), 0.55f),
            blendColors(accent, Color(0xFF7A5CFF), 0.45f),
            Color(0xFF3FB7FF),
        )
    }
    val textColor = if (dark) Color(0xFF0E1238) else Color.White
    val rim = if (dark) {
        listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.35f), Color(0xFF9FD8FF).copy(alpha = 0.8f))
    } else {
        listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.45f))
    }

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (enabled) Modifier else Modifier.graphicsLayer { alpha = 0.42f })
            .clip(shape)
            .background(Brush.linearGradient(grad, start = Offset(0f, 0f), end = Offset(700f, 260f)), shape)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = if (dark) 0.55f else 0.42f), Color.Transparent),
                        center = Offset(size.width * 0.18f, 0f),
                        radius = size.width * 0.75f,
                    )
                )
            }
            .border(1.dp, Brush.linearGradient(rim, start = Offset(0f, 0f), end = Offset(700f, 260f)), shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides textColor,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                letterSpacing = 0.3.sp,
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 15.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/** 玻璃描边按钮（对应原版 OutlinedButton）。 */
@Composable
fun GlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val hoyo = LocalHoyoColors.current
    val dark = hoyo.dark
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.97f else 1f,
        spring(dampingRatio = 0.5f, stiffness = 550f),
        label = "glassOutBtnScale",
    )
    val shape = CircleShape
    val fill = if (dark) {
        listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.05f))
    } else {
        listOf(Color.White.copy(alpha = 0.66f), Color.White.copy(alpha = 0.34f))
    }
    val rim = if (dark) {
        listOf(Color.White.copy(alpha = 0.46f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.26f))
    } else {
        listOf(
            Color.White.copy(alpha = 0.98f),
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.85f),
        )
    }
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (enabled) Modifier else Modifier.graphicsLayer { alpha = 0.42f })
            .clip(shape)
            .background(Brush.linearGradient(fill, start = Offset(0f, 0f), end = Offset(500f, 200f)), shape)
            .border(1.dp, Brush.linearGradient(rim, start = Offset(0f, 0f), end = Offset(500f, 220f)), shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/** 强调色玻璃按钮（对应原版 FilledTonalButton）。 */
@Composable
fun GlassTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val dark = LocalHoyoColors.current.dark
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.97f else 1f,
        spring(dampingRatio = 0.5f, stiffness = 550f),
        label = "glassTonalScale",
    )
    val shape = CircleShape
    val fill = listOf(
        accent.copy(alpha = if (dark) 0.42f else 0.34f),
        blendColors(accent, Color(0xFF4FC3FF), 0.45f).copy(alpha = if (dark) 0.30f else 0.30f),
    )
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (enabled) Modifier else Modifier.graphicsLayer { alpha = 0.42f })
            .clip(shape)
            .background(Brush.linearGradient(fill, start = Offset(0f, 0f), end = Offset(520f, 220f)), shape)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = if (dark) 0.55f else 0.85f), accent.copy(alpha = 0.45f)),
                    start = Offset(0f, 0f),
                    end = Offset(520f, 220f),
                ),
                shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/**
 * 可动液态玻璃圆环开关：
 * 切换时玻璃球被拉长（表面张力感）滑向另一端，同时环绕旋转一圈高光圆环，落位后恢复圆形。
 */
@Composable
fun LiquidSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dark = LocalHoyoColors.current.dark
    val accent = MaterialTheme.colorScheme.primary
    val p by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f),
        label = "liquidSwitchP",
    )
    val motion = sin(p * PI).toFloat().coerceIn(0f, 1f) // 0 → 1 → 0，过渡中最大
    val interaction = remember { MutableInteractionSource() }
    val toggleModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interaction,
            indication = null,
            onValueChange = onCheckedChange,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .then(if (enabled) Modifier else Modifier.graphicsLayer { alpha = 0.45f })
            .size(width = 58.dp, height = 34.dp)
            .clip(CircleShape)
            .then(toggleModifier)
            .drawBehind {
                val ww = size.width
                val hh = size.height
                val cy = hh / 2f
                val r = hh / 2f
                val cyan = Color(0xFF4FC3FF)

                // 轨道：开启时为强调色流光渐变，关闭时为半透明玻璃
                val track = if (checked || p > 0.5f) {
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = 0.92f),
                            blendColors(accent, cyan, 0.55f).copy(alpha = 0.92f),
                            cyan.copy(alpha = 0.92f),
                        )
                    )
                } else {
                    Brush.horizontalGradient(
                        if (dark) listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.09f))
                        else listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.50f))
                    )
                }
                drawRoundRect(brush = track, cornerRadius = CornerRadius(r, r))
                drawRoundRect(
                    color = Color.White.copy(alpha = if (dark) 0.34f else 0.92f),
                    style = Stroke(width = 1.dp.toPx()),
                    cornerRadius = CornerRadius(r, r),
                )
                // 开启后的玻璃内高光
                if (p > 0.01f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.30f * p), Color.Transparent),
                            startY = 0f,
                            endY = hh * 0.6f,
                        ),
                        cornerRadius = CornerRadius(r, r),
                    )
                }

                val thumbR = 13.dp.toPx()
                val cx = r + p * (ww - 2f * r)
                val stretchX = 1f + 0.26f * motion
                val stretchY = 1f - 0.10f * motion

                // 旋转液态玻璃圆环：切换过程中绕玻璃球转一圈的流光环
                if (motion > 0.02f) {
                    rotate(degrees = p * 320f - 40f, pivot = Offset(cx, cy)) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.95f * motion),
                                    Color(0xFFBFE9FF).copy(alpha = 0.95f * motion),
                                    Color.Transparent,
                                ),
                                center = Offset(cx, cy),
                            ),
                            radius = thumbR + 5.5.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.4.dp.toPx()),
                        )
                    }
                    // 外扩晕光
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.40f * motion), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = thumbR * 2.1f,
                        ),
                        radius = thumbR * 2.1f,
                        center = Offset(cx, cy),
                    )
                }

                // 玻璃球（切换时被拉长为椭球）
                scale(scaleX = stretchX, scaleY = stretchY, pivot = Offset(cx, cy)) {
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White, Color(0xFFF0F2FF), Color(0xFFD7DEFF), Color(0xFFC6D2FF)),
                            start = Offset(cx - thumbR, cy - thumbR),
                            end = Offset(cx + thumbR, cy + thumbR),
                        ),
                        radius = thumbR,
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.98f), Color.Transparent),
                            center = Offset(cx - thumbR * 0.34f, cy - thumbR * 0.40f),
                            radius = thumbR * 0.75f,
                        ),
                        radius = thumbR * 0.75f,
                        center = Offset(cx - thumbR * 0.34f, cy - thumbR * 0.40f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.90f),
                        radius = thumbR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                // 开启时玻璃球中心的小光点（强调色）
                if (p > 0.55f) {
                    val a = ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    drawCircle(
                        color = accent.copy(alpha = a * 0.85f),
                        radius = 2.6.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                }
            }
    )
}

class LiquidTabSpec(
    val title: String,
    val subtitle: String,
    val icon: @Composable (Color) -> Unit,
)

/**
 * 悬浮胶囊玻璃 Tab 栏：选中指示器是一块可滑动的液态玻璃透镜，
 * 切换时以弹簧滑向目标 Tab 并伴随一道高光扫过。
 */
@Composable
fun LiquidTabBar(
    items: List<LiquidTabSpec>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hoyo = LocalHoyoColors.current
    val dark = hoyo.dark
    val density = LocalDensity.current
    val bounds = remember { mutableStateMapOf<Int, Pair<Dp, Dp>>() }
    val sheen = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        sheen.snapTo(0f)
        sheen.animateTo(1f, tween(640, easing = FastOutSlowInEasing))
    }
    val shape = RoundedCornerShape(38.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp)
            .glassSurface(shape, strong = true)
            .padding(6.dp),
    ) {
        val target = bounds[selected]
        if (target != null) {
            val x by animateDpAsState(
                targetValue = target.first,
                animationSpec = spring(dampingRatio = 0.64f, stiffness = 340f),
                label = "tabX",
            )
            val w by animateDpAsState(
                targetValue = target.second,
                animationSpec = spring(dampingRatio = 0.64f, stiffness = 340f),
                label = "tabW",
            )
            Box(
                modifier = Modifier
                    .offset(x = x)
                    .width(w)
                    .fillMaxHeight()
                    .glassSurface(RoundedCornerShape(32.dp), strong = true)
                    .drawBehind {
                        val sx = -size.width + 2.3f * size.width * sheen.value
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (dark) 0.34f else 0.75f),
                                    Color.Transparent,
                                ),
                                start = Offset(sx, 0f),
                                end = Offset(sx + size.width * 0.7f, size.height),
                            ),
                            size = Size(size.width, size.height),
                        )
                    },
            )
        }

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val active = index == selected
                val tint = if (active) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = if (dark) 0.62f else 0.58f)
                val interaction = remember(index) { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(30.dp))
                        .onGloballyPositioned { coords ->
                            val xDp = with(density) { coords.positionInParent().x.toDp() }
                            val wDp = with(density) { coords.size.width.toDp() }
                            bounds[index] = xDp to wDp
                        }
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    item.icon(tint)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.title,
                        color = tint,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        letterSpacing = 0.sp,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                    )
                    if (item.subtitle.isNotEmpty()) {
                        Text(
                            text = item.subtitle,
                            color = tint.copy(alpha = tint.alpha * 0.78f),
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            letterSpacing = 0.sp,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** 三个圆点的「更多」图标（material-icons-core 没有 MoreHoriz）。 */
@Composable
fun DotsIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Row(
        modifier = modifier.size(size),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) {
            Box(
                Modifier
                    .padding(horizontal = 1.2.dp)
                    .size(3.4.dp)
                    .background(color, CircleShape)
            )
        }
    }
}

/* -------------------------------------------------------------------------------------------------
 *  液态玻璃弹窗（同名同签名替换 material3 AlertDialog，所有既有弹窗自动换肤）
 * ----------------------------------------------------------------------------------------------- */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        val shape = RoundedCornerShape(34.dp)
        val dark = LocalHoyoColors.current.dark
        Box(
            modifier = modifier
                .fillMaxWidth()
                .glassSurface(shape, strong = true, solidBase = true),
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                ) {
                    if (icon != null) {
                        Box(Modifier.padding(bottom = 10.dp)) { icon() }
                    }
                    if (title != null) {
                        ProvideTextStyle(
                            MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.2.sp,
                            )
                        ) { title() }
                    }
                    if (text != null) {
                        Spacer(Modifier.height(12.dp))
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                            CompositionLocalProvider(
                                LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                            ) { text() }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (dismissButton != null) {
                            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                                dismissButton()
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
                            confirmButton()
                        }
                    }
                }
            }
        }
    }
}