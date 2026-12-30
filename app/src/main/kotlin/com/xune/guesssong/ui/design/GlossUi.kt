package com.xune.guesssong.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import com.xune.guesssong.ui.stageClickable

/**
 * 「效果图」视觉语言：玻璃卡片 + 高光渐变胶囊 + 漫画描边标题。
 * 参考 hd 包 01_screens/screen_16~20 与 screen_14：鲜亮青绿天空背景、玻璃拟态白卡、
 * 白描边 + 下垂高光的胶囊按钮、大号粗体白字。
 */
object Gloss {
    val SkyTop = Color(0xFF35BECB)
    val SkyMid = Color(0xFF1B96A9)
    val SkyDeep = Color(0xFF0B5B70)
    val Ink = Color(0xFF0C4753)
    val InkSoft = Color(0xFF3E7580)
    val Gold = Color(0xFFFFD25C)
    val Mint = Color(0xFF25C7AE)
    val MintBright = Color(0xFF7BEFDB)
    val Pink = Color(0xFFF0678A)
    val PinkBright = Color(0xFFFFA3BA)

    val Glass = Color(0x2EFFFFFF)
    val GlassBorder = Color(0x73FFFFFF)
    val GlassCard = Color(0xD9FFFFFF)   // 白色玻璃卡（大厅/选择页）
    val GlassCardBorder = Color(0xFFFFFEFE)

    val skyBrush: Brush = Brush.verticalGradient(listOf(SkyTop, SkyMid, SkyDeep))
    val mintButtonBrush: Brush = Brush.verticalGradient(listOf(Color(0xFF86F2E1), Color(0xFF2ECDB4), Color(0xFF0C9C86)))
    val pinkButtonBrush: Brush = Brush.verticalGradient(listOf(Color(0xFFFFB1C6), Color(0xFFF67596), Color(0xFFDB4F73)))
    val goldButtonBrush: Brush = Brush.verticalGradient(listOf(Color(0xFFFFE79B), Color(0xFFF6BD45), Color(0xFFD89A24)))
}

/** 玻璃面板：白 18% 底 + 白 45% 描边，用于深色/青色场景 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    radius: Int = 20,
    color: Color = Gloss.Glass,
    borderColor: Color = Gloss.GlassBorder,
    padding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius.dp)
    Column(
        modifier = modifier.clip(shape).background(color, shape).border(1.dp, borderColor, shape).padding(padding),
        content = content,
    )
}

/** 白色实心玻璃卡（浅色页面用）：白 85% + 白色描边 + 轻阴影 */
@Composable
fun WhiteCard(
    modifier: Modifier = Modifier,
    radius: Int = 22,
    padding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius.dp)
    var m = modifier
        .shadow(6.dp, shape, clip = false, ambientColor = Color(0x33146A7A), spotColor = Color(0x33146A7A))
        .clip(shape)
        .background(Gloss.GlassCard, shape)
        .border(1.5.dp, Gloss.GlassCardBorder, shape)
    if (onClick != null) {
        m = m.then(Modifier.stageClickable(scaleTo = 0.975f) { onClick() })
    }
    Column(modifier = m.padding(padding), content = content)
}

/**
 * 高光渐变胶囊按钮（效果图主线按钮）：
 * 外白描边 2dp + 上缘高光 + 垂直渐变 + 下方投影。
 */
@Composable
fun GlossPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    brush: Brush = Gloss.mintButtonBrush,
    textSize: TextUnit = 20.sp,
    textColor: Color = Color.White,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val haptics = rememberStageHaptics()
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .shadow(10.dp, shape, clip = false, ambientColor = Color(0x55106B7A), spotColor = Color(0x55106B7A))
            .clip(shape)
            .background(if (enabled) brush else Brush.verticalGradient(listOf(Color(0xFF9CB9BD), Color(0xFF7F9EA2))), shape)
            .border(2.dp, Color.White.copy(alpha = 0.85f), shape)
            .then(if (enabled) Modifier.stageClickable(scaleTo = 0.975f) { haptics.submit(); onClick() } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        // 顶部高光条
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(height / 2)
                .clip(RoundedCornerShape(topStart = 50.dp, topEnd = 50.dp, bottomStart = 30.dp, bottomEnd = 30.dp))
                .background(Brush.verticalGradient(listOf(Color(0x59FFFFFF), Color(0x00FFFFFF)))),
        )
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) leading()
            Text(
                text = text,
                color = textColor,
                fontSize = textSize,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            if (trailing != null) trailing()
        }
    }
}

/** 手绘尖括号（不依赖素材，方向可控） */
@Composable
fun ChevronGlyph(
    color: Color,
    modifier: Modifier = Modifier,
    pointLeft: Boolean = true,
    strokeWidth: Dp = 3.dp,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = strokeWidth.toPx()
        val x0 = if (pointLeft) w * 0.64f else w * 0.36f
        val x1 = if (pointLeft) w * 0.28f else w * 0.72f
        drawLine(color, Offset(x0, h * 0.08f), Offset(x1, h * 0.5f), sw, cap = StrokeCap.Round)
        drawLine(color, Offset(x1, h * 0.5f), Offset(x0, h * 0.92f), sw, cap = StrokeCap.Round)
    }
}

/** 圆形玻璃图标按钮（深色/青色场景） */
@Composable
fun GlassCircleButton(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    background: Color = Color(0x33FFFFFF),
    borderColor: Color = Color(0x66FFFFFF),
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(50))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .stageClickable(scaleTo = 0.92f) { onClick() },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** 浅色进度条（青色场景里的回放进度）：白轨 + 白亮条 + 白圆点 */
@Composable
fun LightSeekBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = rememberStageHaptics()
    val onSeekState = rememberUpdatedState(onSeek)
    var widthPx by remember { mutableIntStateOf(1) }
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .then(
                if (enabled) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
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
        Canvas(Modifier.fillMaxWidth().height(26.dp)) {
            val cy = size.height / 2f
            val trackH = 4.dp.toPx()
            val r = 7.dp.toPx()
            val left = r
            val right = size.width - r
            val span = (right - left).coerceAtLeast(1f)
            val x = left + span * fraction
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(left, cy - trackH / 2f),
                size = Size(span, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            if (x > left) {
                drawLine(
                    color = Color.White.copy(alpha = 0.95f),
                    start = Offset(left, cy),
                    end = Offset(x, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(color = Color.White, radius = r, center = Offset(x, cy))
            drawCircle(color = Gloss.Mint, radius = r * 0.45f, center = Offset(x, cy))
        }
    }
}

/** 深色场景里的玻璃进度条（歌词滚动等）— 只是给老组件做颜色兼容的小工具 */
@Composable
fun GlossDivider(color: Color = Color(0x33FFFFFF), modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

/** 小圆点分隔行（用于统计行） */
@Composable
fun StatRowSpacer(modifier: Modifier = Modifier) {
    Spacer(modifier.width(1.dp).height(28.dp).background(Color(0x33FFFFFF)))
}

/** 供卡片内容里的小号说明文字使用 */
val CaptionStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)


/** 浅色版进度条（浅色卡片上用）：薄荷轨道 + 深青进度 + 白圆点 + 可拖动 */
@Composable
fun SoftSeekBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trackColor: Color = Color(0xFFD8EFE8),
    progressColor: Color = Color(0xFF139D89),
    thumbColor: Color = Color.White,
) {
    val haptics = rememberStageHaptics()
    val onSeekState = rememberUpdatedState(onSeek)
    var widthPx by remember { mutableIntStateOf(1) }
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .then(
                if (enabled) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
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
        Canvas(Modifier.fillMaxWidth().height(22.dp)) {
            val cy = size.height / 2f
            val trackH = 4.dp.toPx()
            val thumbR = 7.dp.toPx()
            val left = thumbR
            val right = size.width - thumbR
            val span = (right - left).coerceAtLeast(1f)
            val x = left + span * fraction
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, cy - trackH / 2f),
                size = Size(span, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            if (x > left) {
                drawLine(
                    color = progressColor,
                    start = Offset(left, cy),
                    end = Offset(x, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(color = thumbColor, radius = thumbR, center = Offset(x, cy))
            drawCircle(color = progressColor, radius = thumbR * 0.45f, center = Offset(x, cy))
        }
    }
}


/**
 * 横向滑动触发回调（用于揭晓卡左滑下一题）。
 *
 * 为什么不用 detectHorizontalDragGestures：页面主体是 verticalScroll，
 * 滚动会在 Main pass 抢先消费手势，横向检测根本收不到事件。
 * 这里改成在 Initial pass 抢先判断方向：只有横向位移超过阈值才消费并触发，
 * 纵向滑动完全不干预（滚动照常）。
 */
fun Modifier.swipeLeftToTrigger(
    thresholdPx: Float = 90f,
    onTrigger: () -> Unit,
): Modifier = composed {
    val current = rememberUpdatedState(onTrigger)
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var totalX = 0f
            var totalY = 0f
            var horizontal = false
            val slop = viewConfiguration.touchSlop
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val dx = change.position.x - change.previousPosition.x
                val dy = change.position.y - change.previousPosition.y
                totalX += dx
                totalY += dy
                if (!horizontal && kotlin.math.abs(totalX) > slop && kotlin.math.abs(totalX) > kotlin.math.abs(totalY)) {
                    horizontal = true
                }
                if (horizontal) {
                    change.consume()
                }
            } while (event.changes.any { it.pressed })
            if (horizontal && totalX < -thresholdPx) {
                current.value()
            }
        }
    }
}
