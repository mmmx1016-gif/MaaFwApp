package com.aliothmoon.maafw.theme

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin

/**
 * 澎湃 OS4 的「柔光玻璃」底层：近白底色 + 两团极淡的冷光缓慢漂移
 *
 * 不做彩色渐变——柔光玻璃是白玻璃，颜色只做“环境色”级别的微差；卡片半透压在上面，
 * 透出来的是这点微光，而不是一片紫粉云雾
 */
@Composable
fun HyperGlassBackdrop(modifier: Modifier = Modifier) {
    val dark = isSystemInDarkTheme()
    val transition = rememberInfiniteTransition(label = "hyper-backdrop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(32000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(12000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe",
    )

    val top = if (dark) Color(0xFF0F1217) else Color(0xFFFCFDFE)
    val bottom = if (dark) Color(0xFF141821) else Color(0xFFF3F6FA)
    val orbA = if (dark) Color(0xFF2A3C57) else Color(0xFFDCE7F6)
    val orbB = if (dark) Color(0xFF1F3A3C) else Color(0xFFE7F1F0)

    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(top, bottom)))
        val w = size.width
        val h = size.height
        val orbR = w * 0.95f * breathe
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
            cx = w * (0.12f + 0.08f * sin(phase * 6.28f)),
            cy = h * (0.10f + 0.05f * cos(phase * 6.28f)),
            color = orbA,
            alpha = if (dark) 0.30f else 0.22f,
            radius = orbR,
        )
        orb(
            cx = w * (0.90f - 0.08f * cos(phase * 6.28f)),
            cy = h * (0.72f + 0.06f * sin(phase * 6.28f)),
            color = orbB,
            alpha = if (dark) 0.22f else 0.16f,
            radius = orbR * 0.9f,
        )
    }
}

/**
 * 澎湃柔光舞台：底色在内容之下，不接管任何指针事件
 *
 * 交互光效统一交给 MaaPressIndication（按下时在组件轮廓内铺一层极淡的内容色），
 * 不再做“光斑跟着手指跑”——那是聚光灯，不是柔光
 */
@Composable
fun HyperGlassStage(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (enabled) HyperGlassBackdrop()
        content()
    }
}
