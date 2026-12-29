package com.xune.guesssong.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** 黑胶唱片（正面）：沟槽 + 金色标贴 + 旋转标记；用于首页品牌区与答题舞台 */
@Composable
fun VinylDisc(angleDeg: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val c = center
        // 盘体
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF23232F), Color(0xFF14141B), Color(0xFF0A0A0F)),
                center = Offset(c.x - r * 0.2f, c.y - r * 0.25f),
                radius = r * 1.5f,
            ),
            radius = r,
            center = c,
        )
        // 沟槽
        var rr = r * 0.94f
        var i = 0
        while (rr > r * 0.40f) {
            drawCircle(
                color = Color.White.copy(alpha = if (i % 2 == 0) 0.055f else 0.03f),
                radius = rr,
                center = c,
                style = Stroke(width = (r * 0.008f).coerceAtLeast(1f)),
            )
            rr -= r * 0.036f
            i++
        }
        // 外缘
        drawCircle(color = Color.White.copy(alpha = 0.16f), radius = r, center = c, style = Stroke(width = 1.4.dp.toPx()))
        // 标贴
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Stage.GoldHi, Stage.Gold, Color(0xFFB78528)),
                center = Offset(c.x - r * 0.08f, c.y - r * 0.1f),
                radius = r * 0.42f,
            ),
            radius = r * 0.33f,
            center = c,
        )
        drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = r * 0.33f, center = c, style = Stroke(width = r * 0.045f))
        // 旋转高光点
        val a = Math.toRadians(angleDeg.toDouble())
        drawCircle(
            color = Color.White.copy(alpha = 0.16f),
            radius = r * 0.022f,
            center = Offset(c.x + cos(a).toFloat() * r * 0.62f, c.y + sin(a).toFloat() * r * 0.62f),
        )
        // 中心孔
        drawCircle(color = Stage.GoldInk.copy(alpha = 0.85f), radius = r * 0.035f, center = c)
        // ♪ 标贴字
        drawIntoCanvas { canvas ->
            val paint = Paint().apply {
                color = Stage.GoldInk.toArgb()
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                textSize = r * 0.42f
            }
            val ty = c.y - (paint.descent() + paint.ascent()) / 2f
            canvas.nativeCanvas.drawText("♪", c.x, ty, paint)
        }
    }
}

/** 环绕唱片的倒计时环 */
@Composable
fun CountdownRing(progress: Float, color: Color, modifier: Modifier = Modifier, stroke: Dp = 5.dp) {
    Canvas(modifier = modifier) {
        val sw = stroke.toPx()
        val r = (size.minDimension - sw) / 2f
        drawCircle(color = Color.White.copy(alpha = 0.09f), radius = r, center = center, style = Stroke(sw))
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2, r * 2),
            style = Stroke(sw, cap = StrokeCap.Round),
        )
    }
}

/** 声波条：播放时随相位律动，暂停时落回低位 */
@Composable
fun WaveformBars(active: Boolean, modifier: Modifier = Modifier, barCount: Int = 28, color: Color = Stage.Gold) {
    val reduce = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "wavePhase",
    )
    Canvas(modifier = modifier) {
        val n = barCount
        val gap = size.width / n
        val bw = (gap * 0.5f).coerceAtLeast(2.5.dp.toPx())
        val animate = active && !reduce
        val minH = 3.dp.toPx()
        for (i in 0 until n) {
            // 静止时：交替的短/中条（像一段蓄势的波形），不高过 35%
            val idle = if (i % 3 == 0) 0.2f else if (i % 2 == 0) 0.3f else 0.14f
            val amp = if (animate) {
                0.22f + 0.78f * abs(sin(phase * 6.2832f * (1 + (i % 3) * 0.5f) + i * 1.37f))
            } else {
                idle
            }
            val h = maxOf(minH, size.height * amp.coerceIn(0.12f, 1f))
            val x = gap * i + (gap - bw) / 2f
            drawRoundRect(
                color = color.copy(alpha = if (animate) 0.92f else 0.5f),
                topLeft = Offset(x, size.height - h),
                size = Size(bw, h),
                cornerRadius = CornerRadius(bw / 2f),
            )
        }
    }
}

/** 唱片 3D 翻转容器：正面唱片 / 背面封面 */
@Composable
fun VinylFlipCard(
    flipped: Boolean,
    modifier: Modifier = Modifier,
    front: @Composable BoxScope.() -> Unit,
    back: @Composable BoxScope.() -> Unit,
) {
    val reduce = LocalReduceMotion.current
    val rot by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = if (reduce) 0 else 520, easing = FastOutSlowInEasing),
        label = "vinylFlip",
    )
    Box(
        modifier = modifier.graphicsLayer {
            rotationY = rot
            cameraDistance = 14f * density
        },
        contentAlignment = Alignment.Center,
    ) {
        if (rot <= 90f) {
            Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.Center, content = front)
        } else {
            Box(
                modifier = Modifier.matchParentSize().graphicsLayer { rotationY = 180f },
                contentAlignment = Alignment.Center,
                content = back,
            )
        }
    }
}

/** 结算评级印章：盖下动画只播一次 */
@Composable
fun StampSeal(letter: String, word: String, color: Color = Stage.Gold, modifier: Modifier = Modifier, animated: Boolean = true) {
    val reduce = LocalReduceMotion.current
    val scale = remember { Animatable(if (animated && !reduce) 2.4f else 1f) }
    val alpha = remember { Animatable(if (animated && !reduce) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animated && !reduce) {
            scale.animateTo(0.94f, tween(380, easing = FastOutSlowInEasing))
            scale.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
            alpha.snapTo(1f)
        }
    }
    Box(modifier = modifier.size(140.dp).graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        this.alpha = alpha.value
    }, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .rotate(-12f)
                .graphicsLayer { this.alpha = 1f },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 3.5.dp.toPx()
                drawCircle(color = color, radius = size.minDimension / 2f - sw, style = Stroke(sw))
                drawCircle(color = color, radius = size.minDimension / 2f - sw * 3.2f, style = Stroke(1.5.dp.toPx()))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = letter, color = color, fontSize = 46.sp, fontWeight = FontWeight.Black, style = TextStyle(fontWeight = FontWeight.Black))
                Text(text = word, color = color, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            }
        }
    }
}

/** 数字滚动计数 */
@Composable
fun CountUpScore(target: Int, modifier: Modifier = Modifier, color: Color = Stage.Gold, fontSize: androidx.compose.ui.unit.TextUnit = 72.sp, suffix: String? = null) {
    val reduce = LocalReduceMotion.current
    val anim = remember(target) { Animatable(0f) }
    LaunchedEffect(target) {
        if (reduce || target <= 0) { anim.snapTo(target.toFloat()); return@LaunchedEffect }
        anim.animateTo(target.toFloat(), tween(900, easing = FastOutSlowInEasing))
    }
    Text(
        text = anim.value.roundToInt().toString() + (suffix ?: ""),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = FontWeight.Black,
        style = TextStyle(fontWeight = FontWeight.Black),
    )
}

private data class BurstSeed(val angle: Float, val dist: Float, val size: Float)

/** 连对里程碑粒子（持续 < 1 秒） */
@Composable
fun ParticleBurst(trigger: Int, modifier: Modifier = Modifier, color: Color = Stage.GoldHi) {
    val reduce = LocalReduceMotion.current
    if (reduce || trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    val seeds = remember(trigger) {
        List(26) { BurstSeed(Random.nextFloat() * 6.2832f, 0.35f + Random.nextFloat() * 0.65f, 3f + Random.nextFloat() * 5f) }
    }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
    }
    Canvas(modifier) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val fade = 1f - t
        for (s in seeds) {
            val dist = size.minDimension * 0.5f * s.dist * (0.25f + 0.75f * t)
            val x = center.x + cos(s.angle) * dist
            val y = center.y + sin(s.angle) * dist
            drawCircle(
                color = color.copy(alpha = fade),
                radius = s.size * (1f - t * 0.5f),
                center = Offset(x, y),
            )
        }
    }
}

/** 封面主色晕染背景（揭晓时使用） */
fun Modifier.stageWash(coverColor: Color?): Modifier {
    if (coverColor == null) return this
    return this.drawBehind {
        val c = Offset(size.width * 0.30f, size.height * 0.42f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(coverColor.copy(alpha = 0.32f), coverColor.copy(alpha = 0.10f), Color.Transparent),
                center = c,
                radius = maxOf(size.width, size.height) * 0.72f,
            ),
        )
    }
}
