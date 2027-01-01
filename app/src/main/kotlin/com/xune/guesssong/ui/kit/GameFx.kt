package com.xune.guesssong.ui.kit

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.R
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.design.Motion
import com.xune.guesssong.ui.design.rememberPhase
import com.xune.guesssong.ui.design.rememberStageHaptics
import com.xune.guesssong.ui.design.rememberVinylRotation
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.PI
import kotlin.math.sin

/**
 * 「游戏感」三件套：厚底按钮、舞台光束、带唱臂的唱片机。
 *
 * 系统软件和游戏的差别主要在这三处：
 * - 按钮有没有「厚度」（按下去沉进底座）
 * - 背景是渐变色还是「有灯的舞台」
 * - 核心道具是图标还是「拟物的机器」
 */

/** 舞台光束：三道从顶上打下来的锥形光，缓慢摆动。放在任何夜幕页背景上。 */
@Composable
fun StageBeams(
    modifier: Modifier = Modifier,
    color: Color = Brand.Mint,
    alpha: Float = 0.12f,
) {
    val phase by rememberPhase(9000)
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        repeat(3) { i ->
            val sway = sin(phase * 2f * PI + i * 2.1).toFloat() * w * 0.05f
            val topX = w * (0.22f + 0.28f * i) + sway
            val halfTop = w * 0.025f
            val halfBottom = w * 0.15f
            val lean = sway * 2.2f
            val path = Path().apply {
                moveTo(topX - halfTop, 0f)
                lineTo(topX + halfTop, 0f)
                lineTo(topX + lean + halfBottom, size.height)
                lineTo(topX + lean - halfBottom, size.height)
                close()
            }
            drawPath(
                path,
                Brush.verticalGradient(
                    listOf(color.copy(alpha = alpha), Color.Transparent),
                    startY = 0f,
                    endY = size.height,
                ),
            )
        }
    }
}

/**
 * 厚底游戏按钮：底座（深色）+ 按钮（亮面），按下时按钮下沉「坐进」底座。
 *
 * 这是横版手游按钮的经典做法，比平面胶囊多出实体感。
 */
@Composable
fun ThickButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 56.dp,
    fontSize: TextUnit = 19.sp,
    brush: Brush = Brush.verticalGradient(listOf(Brand.MintBright, Brand.Mint)),
    edge: Color = Brand.MintDeep,
    contentColor: Color = Brand.NightTop,
    leadingIcon: Int? = null,
) {
    val haptics = rememberStageHaptics()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val edgeDepth = 5.dp
    val sink by animateDpAsState(
        targetValue = if (pressed && enabled) edgeDepth else 0.dp,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.6f,
            stiffness = 700f,
        ),
        label = "thickSink",
    )
    val shape = RoundedCornerShape(50)
    Box(modifier.fillMaxWidth().height(height + edgeDepth)) {
        // 底座
        if (enabled) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .offset(y = edgeDepth)
                    .clip(shape)
                    .background(edge),
            )
        }
        // 亮面主体
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = sink)
                .clip(shape)
                .background(
                    if (enabled) brush else Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.06f)),
                    ),
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                ) {
                    haptics.submit()
                    onClick()
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null && enabled) {
                Image(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    modifier = Modifier.size(fontSize.value.dp * 0.95f),
                )
                Spacer(Modifier.width(9.dp))
            }
            Text(
                text = text,
                fontSize = fontSize,
                fontWeight = FontWeight.Black,
                color = if (enabled) contentColor else Brand.WhiteDim,
            )
        }
    }
}

/**
 * 唱片机：黑胶 + 唱臂（tonearm）。
 *
 * 唱臂是从右上角底座伸到盘面的机械臂，播放时轻微摆动——
 * 有唱臂才是「唱片机」，没有就只是个转的圆盘。
 */
@Composable
fun VinylPlayer(
    playing: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    labelColor: Color = Brand.Mint,
    tiltZ: Float = 0f,
) {
    val angle by rememberVinylRotation(periodMs = if (playing) 3200 else 12000)
    val phase by rememberPhase(5000)
    Box(
        modifier.size(size).graphicsLayer { rotationZ = tiltZ },
        contentAlignment = Alignment.Center,
    ) {
        VinylDisc(angle = angle, size = size, labelColor = labelColor)
        Canvas(Modifier.fillMaxSize()) {
            val s = this.size.minDimension
            // 唱臂底座：右上角
            val pivot = Offset(s * 0.90f, s * 0.10f)
            val sway = if (playing) sin(phase * 2f * PI).toFloat() * 0.03f else 0f
            // 臂朝向盘面约 40% 半径处（唱针位置）
            val aimAngle = Math.toRadians(132.0 + sway * 57.3)
            val armLen = s * 0.46f
            val end = Offset(
                pivot.x + (armLen * kotlin.math.cos(aimAngle)).toFloat(),
                pivot.y + (armLen * kotlin.math.sin(aimAngle)).toFloat(),
            )
            // 臂影
            drawLine(
                Color.Black.copy(alpha = 0.35f),
                pivot.copy(y = pivot.y + 3.dp.toPx()),
                end.copy(y = end.y + 3.dp.toPx()),
                5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // 臂身
            drawLine(Color(0xFFC9D6DE), pivot, end, 4.5f.dp.toPx(), cap = StrokeCap.Round)
            // 臂上的折角（第二段，更贴近盘面）
            val mid = Offset((pivot.x + end.x) / 2f, (pivot.y + end.y) / 2f)
            val head = Offset(
                end.x + s * 0.06f * kotlin.math.cos(aimAngle + 0.9).toFloat(),
                end.y + s * 0.06f * kotlin.math.sin(aimAngle + 0.9).toFloat(),
            )
            drawLine(Color(0xFF9FB4BF), mid, end, 5.5f.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Color(0xFF6E828C), end, head, 7f.dp.toPx(), cap = StrokeCap.Round)
            // 底座圆盘
            drawCircle(Color(0xFF14262F), s * 0.105f, pivot)
            drawCircle(Brand.MintDeep, s * 0.105f, pivot, style = Stroke(1.6f.dp.toPx()))
            drawCircle(Color(0xFF0A1620), s * 0.045f, pivot)
        }
    }
}

/** 虚线分隔（入场券撕票线）。 */
@Composable
fun DashedLine(
    modifier: Modifier = Modifier,
    color: Color = Brand.GlassStroke,
) {
    Canvas(modifier.fillMaxWidth().height(1.5f.dp)) {
        val step = 9.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(color, Offset(x, 0f), Offset(minOf(x + 5.dp.toPx(), size.width), 0f), 1.5f.dp.toPx())
            x += step
        }
    }
}

/**
 * 霓虹卡片高光：卡面顶部一条弧形光带，模拟顶灯打在玻璃上的反光。
 * 只是叠在玻璃卡内部，不改变布局。
 */
@Composable
fun GlassSheen(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    intensity: Float = 0.10f,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        // 顶部弧光：以卡宽为直径的半椭圆上半部
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.55f)
            quadraticTo(w * 0.5f, h * 0.18f, 0f, h * 0.45f)
            close()
        }
        drawPath(
            path,
            Brush.verticalGradient(
                listOf(color.copy(alpha = intensity), Color.Transparent),
                startY = 0f,
                endY = h * 0.6f,
            ),
        )
    }
}

/**
 * 舞台地砖纹：底部透视方格的微光线条，给「舞台地面」的纵深。
 */
@Composable
fun StageFloor(
    modifier: Modifier = Modifier,
    color: Color = Brand.MintBright,
    alpha: Float = 0.10f,
) {
    Canvas(modifier) {
        val horizon = size.height * 0.62f
        val vpx = size.width / 2f
        // 横线：越往下间距越大（透视）
        var y = horizon
        var step = 14f
        while (y < size.height) {
            drawLine(
                color.copy(alpha = alpha * (0.4f + 0.6f * (y - horizon) / (size.height - horizon))),
                Offset(0f, y), Offset(size.width, y), 1.2f,
            )
            step *= 1.32f
            y += step
        }
        // 竖线：向消失点收敛
        for (i in -4..4) {
            val x = vpx + i * size.width * 0.16f
            drawLine(
                color.copy(alpha = alpha * 0.7f),
                Offset(vpx + i * size.width * 0.5f, horizon),
                Offset(x + i * size.width * 0.28f, size.height),
                1.2f,
            )
        }
    }
}

/**
 * 装饰贴纸：圆形光点 + Kenney 的勾/叉/箭头素材（已染白，可 tint）。
 *
 * 用来给选中态、状态角标做「小徽章」，比裸文字更有游戏味。
 */
@Composable
fun StickerBadge(
    res: Int,
    tint: Color,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier,
    background: Color? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (background != null) {
                    Modifier.clip(CircleShape).background(background)
                } else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(res),
            contentDescription = null,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint),
            modifier = Modifier.size(size * 0.62f),
        )
    }
}
