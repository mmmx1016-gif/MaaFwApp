package com.aliothmoon.maafw.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * 澎湃 OS4 的「柔光玻璃」底层：浅色渐变的底 + 三团缓慢漂移的低饱和光斑
 *
 * 只画底色，不承载内容；卡片是半透的（[HYPER_GLASS_ALPHA]），压在它上面才有玻璃的通透感
 */
@Composable
fun HyperGlassBackdrop(modifier: Modifier = Modifier) {
    val dark = isSystemInDarkTheme()
    val transition = rememberInfiniteTransition(label = "hyper-backdrop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe",
    )

    val top = if (dark) Color(0xFF0C1017) else Color(0xFFF8FAFF)
    val bottom = if (dark) Color(0xFF11151D) else Color(0xFFEDF2FA)
    // 环境色：冷蓝为主、紫与青做副光；暗色下压暗保持可读
    val orbA = if (dark) Color(0xFF3E6BAF) else Color(0xFFBBD7FF)
    val orbB = if (dark) Color(0xFF574A8F) else Color(0xFFD6C9FF)
    val orbC = if (dark) Color(0xFF1F6D6A) else Color(0xFFBFEFEA)

    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(top, bottom)))
        val w = size.width
        val h = size.height
        val orbR = w * 0.72f * breathe
        fun orb(cx: Float, cy: Float, color: Color, alpha: Float, radius: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )
        }
        orb(
            cx = w * (0.15f + 0.10f * sin(phase * 6.28f)),
            cy = h * (0.12f + 0.06f * cos(phase * 6.28f)),
            color = orbA,
            alpha = if (dark) 0.55f else 0.80f,
            radius = orbR,
        )
        orb(
            cx = w * (0.92f - 0.12f * cos(phase * 6.28f)),
            cy = h * (0.42f + 0.10f * sin(phase * 6.28f)),
            color = orbB,
            alpha = if (dark) 0.40f else 0.62f,
            radius = orbR * 0.86f,
        )
        orb(
            cx = w * (0.30f + 0.16f * cos(phase * 6.28f + 1.6f)),
            cy = h * (0.88f + 0.05f * sin(phase * 6.28f + 1.6f)),
            color = orbC,
            alpha = if (dark) 0.35f else 0.55f,
            radius = orbR * 0.78f,
        )
    }
}

/**
 * 澎湃柔光舞台：铺底 + 托住内容 + 顶层跟手光效
 *
 * 光效挂在祖先的 [PointerEventPass.Initial]，手指还没落到具体控件时就先记下位置，
 * 绘制层本身不挂 pointerInput，不会抢子组件的点击（「点按有光、拖拽有光」）
 */
@Composable
fun HyperGlassStage(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    var pointer by remember { mutableStateOf<Offset?>(null) }
    var hasGlow by remember { mutableStateOf(false) }
    val glow = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val glowAlpha = remember { Animatable(0f) }
    val density = LocalDensity.current
    val reach = with(density) { 220.dp.toPx() }

    LaunchedEffect(pointer) {
        val target = pointer
        if (target == null) return@LaunchedEffect
        if (hasGlow) glow.animateTo(target, tween(220, easing = FastOutSlowInEasing)) else { glow.snapTo(target); hasGlow = true }
        glowAlpha.animateTo(1f, tween(160))
        delay(520)
        glowAlpha.animateTo(0f, tween(760, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (!enabled) Modifier else Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.lastOrNull() ?: continue
                            pointer = change.position
                        }
                    }
                },
            ),
    ) {
        if (enabled) HyperGlassBackdrop()
        content()
        if (enabled) {
            Canvas(Modifier.fillMaxSize()) {
                val a = glowAlpha.value
                if (a <= 0.01f) return@Canvas
                val center = glow.value
                val r = reach * (0.86f + 0.14f * a)
                // 外圈是带环境色偏移的柔光，内圈略亮一点模拟玻璃高光
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x33BFD8FF).copy(alpha = 0.34f * a),
                            Color(0x33FFFFFF).copy(alpha = 0.16f * a),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = r,
                    ),
                    radius = r,
                    center = center,
                    blendMode = BlendMode.Plus,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x66FFFFFF).copy(alpha = 0.30f * a), Color.Transparent),
                        center = center,
                        radius = r * 0.42f,
                    ),
                    radius = r * 0.42f,
                    center = center,
                    blendMode = BlendMode.Plus,
                )
            }
        }
    }
}
