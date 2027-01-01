package com.xune.guesssong.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 游戏动效基础层。
 *
 * 这里只放「游戏里反复用到、且没有现成组件」的动效原子：
 * 黑胶旋转、呼吸、实时波形、环形进度、扫光、数字滚动、漂浮粒子。
 *
 * 复用原则：页面只调这些原子，不各写一套，保证全站手感一致。
 */

/** 黑胶匀速旋转（0→360 循环）。[periodMs] 越小转得越快。 */
@Composable
fun rememberVinylRotation(periodMs: Int = 3200): State<Float> =
    rememberInfiniteTransition(label = "vinyl").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing)),
        label = "vinylAngle",
    )

/** 呼吸系数（[low] → 1 往返），用于光晕与心跳。 */
@Composable
fun rememberBreath(periodMs: Int = 1800, low: Float = 0.82f): State<Float> =
    rememberInfiniteTransition(label = "breath").animateFloat(
        initialValue = low,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(periodMs, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathValue",
    )

/** 相位（0→1 循环），波形与粒子的驱动源。 */
@Composable
fun rememberPhase(periodMs: Int = 1500): State<Float> =
    rememberInfiniteTransition(label = "phase").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing)),
        label = "phaseValue",
    )

/**
 * 实时波形条。
 *
 * 条高由相位与包络共同决定：中间最高、两端渐弱，相邻条相位错开形成「波在流动」。
 * [active] 为 false 时压成一条细线（暂停态），不是消失。
 */
@Composable
fun LiveWaveform(
    modifier: Modifier = Modifier,
    bars: Int = 32,
    active: Boolean = true,
    color: Color = Brand.Mint,
    peakColor: Color = Brand.MintBright,
    periodMs: Int = 1500,
) {
    val phase by rememberPhase(periodMs)
    Canvas(modifier) {
        if (bars <= 0) return@Canvas
        val gap = size.width / (bars * 2f)
        val barW = gap * 0.9f
        val midY = size.height / 2f
        for (i in 0 until bars) {
            val t = if (bars == 1) 0.5f else i / (bars - 1).toFloat()
            val envelope = 0.30f + 0.70f * (1f - abs(t - 0.5f) * 2f)
            val wave = if (active) {
                (sin(phase * 2f * PI + t * 5.2).toFloat() + 1f) / 2f
            } else {
                0.06f
            }
            val h = size.height * envelope * (0.16f + 0.84f * wave)
            val x = gap * (i * 2 + 1)
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(color.copy(alpha = 0.30f), peakColor, color.copy(alpha = 0.30f)),
                    startY = midY - h / 2f,
                    endY = midY + h / 2f,
                ),
                start = Offset(x, midY - h / 2f),
                end = Offset(x, midY + h / 2f),
                strokeWidth = barW,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * 环形进度（倒计时 / 缓冲）。
 *
 * 自绘是必要的：没有现成组件能做「带缺口 + 渐变 + 圆头」的进度环。
 */
@Composable
fun RingProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    stroke: Dp = 4.dp,
    color: Color = Brand.Mint,
    trackColor: Color = Color.White.copy(alpha = 0.12f),
) {
    Canvas(modifier) {
        val s = stroke.toPx()
        val r = (size.minDimension - s) / 2f
        if (r <= 0f) return@Canvas
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(trackColor, r, c, style = Stroke(s))
        val sweep = 360f * progress.coerceIn(0f, 1f)
        if (sweep <= 0.1f) return@Canvas
        drawArc(
            brush = Brush.sweepGradient(listOf(color, color.copy(alpha = 0.5f), color)),
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(s / 2f, s / 2f),
            size = Size(size.width - s, size.height - s),
            style = Stroke(s, cap = StrokeCap.Round),
        )
    }
}

/**
 * 扫光：一条高光斜带从左扫到右，用于「答对」瞬间的暖光。
 *
 * [trigger] 变化时重播；用 Animatable 而不是无限动画，避免一直闪。
 */
@Composable
fun SweepHighlight(
    trigger: Any?,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    val sweep = remember { Animatable(-1f) }
    LaunchedEffect(trigger) {
        sweep.snapTo(-1f)
        sweep.animateTo(2f, tween(720, easing = LinearEasing))
    }
    Canvas(modifier.fillMaxSize()) {
        val x = sweep.value * size.width
        drawRect(
            brush = Brush.linearGradient(
                listOf(Color.Transparent, color.copy(alpha = 0.30f), Color.Transparent),
                start = Offset(x - size.width * 0.28f, 0f),
                end = Offset(x + size.width * 0.28f, size.height),
            ),
        )
    }
}

/**
 * 数字滚动：值变化时从旧值平滑滚到新值，并在到位瞬间轻微放大。
 *
 * 用于分数、连击、统计数字——游戏里「数字在涨」的爽感来源。
 */
@Composable
fun RollingValue(
    value: Int,
    modifier: Modifier = Modifier,
    durationMs: Int = 420,
    content: @Composable (Int) -> Unit,
) {
    val anim = remember { Animatable(value.toFloat()) }
    LaunchedEffect(value) {
        anim.animateTo(value.toFloat(), tween(durationMs, easing = Motion.EaseEnter))
    }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(value) {
        scale.snapTo(1.08f)
        scale.animateTo(1f, Motion.glide())
    }
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    ) {
        content(anim.value.toInt())
    }
}

/**
 * 漂浮粒子：静态散布 + 缓慢浮动，做氛围不抢焦点。
 *
 * 用下标做伪随机而非 Random()，保证重组时位置不跳。
 */
@Composable
fun FloatingParticles(
    modifier: Modifier = Modifier,
    count: Int = 18,
    color: Color = Brand.MintBright,
) {
    val phase by rememberPhase(5200)
    Canvas(modifier.fillMaxSize()) {
        repeat(count) { i ->
            val fx = ((i * 37 + 13) % 100) / 100f
            val fy = ((i * 53 + 29) % 100) / 100f
            val drift = sin(phase * 2f * PI + i * 1.7).toFloat()
            val r = size.minDimension * (0.0022f + (i % 4) * 0.0009f)
            val alpha = (0.16f + 0.30f * ((i % 5) / 5f) + 0.12f * drift).coerceIn(0f, 0.62f)
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = r * (1f + 0.2f * drift),
                center = Offset(size.width * fx, size.height * fy + drift * size.height * 0.008f),
            )
        }
    }
}
