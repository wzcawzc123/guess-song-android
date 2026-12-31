package com.xune.guesssong.ui

import com.xune.guesssong.ui.design.Palette

import android.graphics.Paint
import com.xune.guesssong.data.LyricLine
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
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
        // 标贴：金底 + 压边 + 一圈内环，中心只留 ♪，不再叠中心孔圆点
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Palette.MintBright, Palette.Mint, Color(0xFFB78528)),
                center = Offset(c.x - r * 0.08f, c.y - r * 0.1f),
                radius = r * 0.44f,
            ),
            radius = r * 0.34f,
            center = c,
        )
        drawCircle(color = Color(0xFF8A6218).copy(alpha = 0.55f), radius = r * 0.34f, center = c, style = Stroke(width = r * 0.016f))
        drawCircle(color = Palette.OnMint.copy(alpha = 0.16f), radius = r * 0.265f, center = c, style = Stroke(width = r * 0.008f))
        // 旋转高光点
        val a = Math.toRadians(angleDeg.toDouble())
        drawCircle(
            color = Color.White.copy(alpha = 0.16f),
            radius = r * 0.022f,
            center = Offset(c.x + cos(a).toFloat() * r * 0.62f, c.y + sin(a).toFloat() * r * 0.62f),
        )
        // ♪ 标贴字：占满内环，视觉居中
        drawIntoCanvas { canvas ->
            val paint = Paint().apply {
                color = Palette.OnMint.toArgb()
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                textSize = r * 0.28f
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
fun WaveformBars(active: Boolean, modifier: Modifier = Modifier, barCount: Int = 28, color: Color = Palette.Mint) {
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
fun StampSeal(letter: String, word: String, color: Color = Palette.Mint, modifier: Modifier = Modifier, animated: Boolean = true) {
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
fun CountUpScore(target: Int, modifier: Modifier = Modifier, color: Color = Palette.Mint, fontSize: androidx.compose.ui.unit.TextUnit = 72.sp, suffix: String? = null) {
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
fun ParticleBurst(trigger: Int, modifier: Modifier = Modifier, color: Color = Palette.MintBright) {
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

/** 唱片匀速旋转的角度：起步/停下都用缓动，静止时停在初始角 */
@Composable
fun rememberVinylAngle(spinning: Boolean, degPerSec: Float = 360f / 7f, idleAngle: Float = 12f): Float {
    val reduce = LocalReduceMotion.current
    val angle = remember { mutableFloatStateOf(idleAngle) }
    val targetState = rememberUpdatedState(if (spinning) degPerSec else 0f)
    LaunchedEffect(reduce) {
        if (reduce) return@LaunchedEffect
        var last = withFrameNanos { it }
        var speed = 0f
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
            last = now
            speed += (targetState.value - speed) * min(1f, dt * 3.2f)
            if (abs(speed) > 0.02f) {
                angle.floatValue = (angle.floatValue + speed * dt) % 360f
            }
        }
    }
    return angle.floatValue
}

/** 小号旋转唱片：黑胶盘 + 封面当标贴，用于揭晓卡等场景（与舞台唱片同款） */
@Composable
fun MiniVinyl(coverUrl: String, angleDeg: Float, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    Box(
        modifier = modifier.size(size).graphicsLayer { rotationZ = angleDeg },
        contentAlignment = Alignment.Center,
    ) {
        VinylDisc(angleDeg = 0f, modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .size(size * 0.46f)
                .clip(CircleShape)
                .background(Color(0xFF17171F))
                .border(1.dp, Palette.Mint.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (coverUrl.isNotBlank()) {
                RemoteImage(url = coverUrl, modifier = Modifier.fillMaxSize(), contentDescription = "歌曲封面")
            } else {
                Text("♪", color = Palette.Mint, fontSize = 14.sp)
            }
        }
    }
}

/** 紧凑进度条（替换 miuix 大号 Slider）：可点可拖，刻度触感，垂直方向只占 32dp，不会压到下方按钮 */
@Composable
fun StageSeekBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Palette.Mint,
) {
    val haptics = rememberStageHaptics()
    val onSeekState = rememberUpdatedState(onSeek)
    var widthPx by remember { mutableIntStateOf(1) }
    val fraction = progress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .then(
                if (enabled) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            // requireUnconsumed=false：在滚动容器里 down 会被列表抢先消费
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var lastTick = -1
                            fun emit(x: Float) {
                                val f = (x / widthPx).coerceIn(0f, 1f)
                                onSeekState.value(f)
                                val tick = (f * 12f).toInt()
                                if (tick != lastTick) {
                                    lastTick = tick
                                    haptics.tick()
                                }
                            }
                            emit(down.position.x)
                            down.consume()
                            drag(down.id) { change ->
                                emit(change.position.x)
                                change.consume()
                            }
                        }
                    }
                } else Modifier
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val trackH = 6.dp.toPx()
            val thumbR = 9.dp.toPx()
            val left = thumbR
            val right = size.width - thumbR
            val span = (right - left).coerceAtLeast(1f)
            val x = left + span * fraction
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = Offset(left, cy - trackH / 2f),
                size = Size(span, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            if (x > left) {
                drawLine(
                    color = if (enabled) color else color.copy(alpha = 0.4f),
                    start = Offset(left, cy),
                    end = Offset(x, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = thumbR + 1.5.dp.toPx(), center = Offset(x, cy + 1.dp.toPx()))
            drawCircle(color = if (enabled) Palette.MintBright else Palette.TextTertiary, radius = thumbR, center = Offset(x, cy))
            drawCircle(color = Palette.OnMint.copy(alpha = 0.82f), radius = thumbR * 0.38f, center = Offset(x, cy))
        }
    }
}

/** 揭晓卡卡拉OK歌词窗：固定 3 行窗口（上一行/当前行/下一行），当前行居中高亮随回放更新 */
@Composable
fun LyricRoller(
    lines: List<LyricLine>,
    currentMs: Long,
    modifier: Modifier = Modifier,
    visibleRows: Int = 3,
) {
    if (lines.isEmpty()) return
    val idx = lines.indexOfLast { it.ms <= currentMs }.coerceAtLeast(0)
    val half = visibleRows / 2
    val lineHeight = 26.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(lineHeight * visibleRows)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Palette.Stroke, RoundedCornerShape(14.dp)),
    ) {
        Column(Modifier.fillMaxWidth()) {
            for (row in 0 until visibleRows) {
                val i = idx - half + row
                val line = lines.getOrNull(i)
                val current = i == idx
                // 整行内容随行号淡入淡出，滚动感来自逐行切换
                val alpha by animateFloatAsState(
                    targetValue = if (current) 1f else 0.55f,
                    tween(220),
                    label = "lyricRowAlpha",
                )
                Box(Modifier.fillMaxWidth().height(lineHeight), contentAlignment = Alignment.Center) {
                    if (line != null) {
                        Text(
                            text = line.text,
                            color = (if (current) Palette.MintBright else Palette.TextTertiary).copy(alpha = alpha),
                            fontSize = if (current) 15.sp else 12.sp,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}
