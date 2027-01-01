package com.xune.guesssong.ui.kit

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.tween
import com.xune.guesssong.ui.design.Motion
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.ui.stageClickable
import com.xune.guesssong.ui.design.Tokens
import com.xune.guesssong.ui.design.rememberBumpOffset
import com.xune.guesssong.ui.design.rememberPopScale
import com.xune.guesssong.ui.design.rememberStageHaptics
import top.yukonga.miuix.kmp.basic.Text

/**
 * 游戏核心组件库。
 *
 * 铁律（oil-ui 规范）：
 * - 所有颜色从 [Tokens] 取，跟随莫奈与双主题，不硬编码
 * - 所有按压走 [stageClickable]，统一手感
 * - 动效走 [com.xune.guesssong.ui.design.Choreography]，统一节奏
 * - 不手绘组件，只组合 Miuix 原子 + Tokens
 */

/**
 * 统计数字（游戏 HUD / 结算用）：数字滚动 + 可选跳动。
 *
 * [bumpTrigger] 变化时数字上跳（配合 [rememberBumpOffset]），用于 +1 / 连击跳动。
 */
@Composable
fun StatNumber(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    valueSize: androidx.compose.ui.unit.TextUnit = Tokens.HeadingSize,
    labelSize: androidx.compose.ui.unit.TextUnit = Tokens.TinySize,
    valueColor: Color = Tokens.textPrimary,
    bumpTrigger: Any? = null,
) {
    // 数字滚动：animateIntAsState（不引库，Compose 自带）
    val animatedValue by animateIntAsState(
        targetValue = value,
        animationSpec = com.xune.guesssong.ui.design.Motion.glide(),
        label = "statNumber",
    )
    // 跳动：仅在 trigger 变化时触发
    val offsetY = if (bumpTrigger != null) rememberBumpOffset(bumpTrigger) else null

    Column(
        modifier = modifier.graphicsLayer {
            translationY = offsetY?.value ?: 0f
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "$animatedValue",
            fontSize = valueSize,
            fontWeight = FontWeight.Black,
            color = valueColor,
            maxLines = 1,
        )
        Text(
            text = label,
            fontSize = labelSize,
            color = Tokens.textSecondary,
            maxLines = 1,
        )
    }
}

/**
 * 答题选项卡：点击反馈 + 选中/正确/错误三态。
 *
 * - 未选：普通卡（surface + 描边）
 * - 选中：accent 描边高亮
 * - 正确：success 底 + 弹跳
 * - 错误：danger 描边 + 轻微抖动（挫败感，不是惩罚感）
 */
@Composable
fun OptionCard(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: OptionState = OptionState.Idle,
    index: Int = 0,
) {
    val haptics = rememberStageHaptics()
    val popScale = if (state == OptionState.Correct) rememberPopScale(state) else null

    val background = when (state) {
        OptionState.Correct -> Tokens.success
        OptionState.Wrong -> Tokens.danger.copy(alpha = 0.12f)
        OptionState.Selected -> Tokens.accent.copy(alpha = 0.14f)
        OptionState.Idle -> Tokens.surface
    }
    val borderColor = when (state) {
        OptionState.Correct -> Tokens.success
        OptionState.Wrong -> Tokens.danger
        OptionState.Selected -> Tokens.accent
        OptionState.Idle -> Tokens.divider
    }
    val textColor = when (state) {
        OptionState.Correct -> Tokens.onAccent
        else -> Tokens.textPrimary
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = popScale?.value ?: 1f
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(Tokens.RadiusMd))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(Tokens.RadiusMd))
            .stageClickable(
                scaleTo = 0.97f,
                haptic = false,
            ) {
                haptics.select()
                onClick()
            }
            .padding(horizontal = Tokens.Space5, vertical = Tokens.Space5),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            fontSize = Tokens.BodySize,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 选项状态：四态。 */
enum class OptionState { Idle, Selected, Correct, Wrong }

/**
 * 胶囊按钮：主 CTA / 次级操作。
 *
 * 按压缩放 + 触觉反馈（所有按钮统一）。
 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    height: Dp = 52.dp,
    icon: (@Composable () -> Unit)? = null,
) {
    val haptics = rememberStageHaptics()
    val background = when {
        !enabled -> Tokens.surface.copy(alpha = Tokens.DisabledAlpha)
        primary -> Tokens.accent
        else -> Tokens.surface
    }
    val textColor = when {
        !enabled -> Tokens.textSecondary.copy(alpha = Tokens.DisabledAlpha)
        primary -> Tokens.onAccent
        else -> Tokens.textPrimary
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(Tokens.RadiusPill))
            .background(background)
            .then(
                if (!primary) Modifier.border(1.dp, Tokens.divider, RoundedCornerShape(Tokens.RadiusPill))
                else Modifier
            )
            .stageClickable(scaleTo = 0.965f, enabled = enabled) {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = Tokens.Space7),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                icon()
                Spacer(Modifier.width(Tokens.Space3))
            }
            Text(
                text = text,
                fontSize = Tokens.BodySize,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * 圆环倒计时：游戏 HUD 的紧张感核心。
 *
 * - 进度用 animateFloatAsState 平滑填充
 * - 最后 5 秒变 danger 色（心跳加速感）
 * - 中心显示秒数
 */
@Composable
fun CountdownRing(
    progress: Float,
    seconds: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 48.dp,
    strokeWidth: Dp = 4.dp,
) {
    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 250, easing = Motion.EaseEnter),
        label = "countdownRing",
    )
    val urgent = seconds <= 5
    val ringColor = if (urgent) Tokens.danger else Tokens.accent

    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        // 圆环：用 Canvas 画（这是必要的自绘，无现成组件）
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            // 底环
            drawCircle(
                color = ringColor.copy(alpha = 0.18f),
                radius = (size.minDimension - stroke) / 2,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
            )
            // 进度弧
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                size = androidx.compose.ui.geometry.Size(
                    size.minDimension - stroke,
                    size.minDimension - stroke,
                ),
                topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
            )
        }
        Text(
            text = "$seconds",
            fontSize = Tokens.CaptionSize,
            fontWeight = FontWeight.Bold,
            color = ringColor,
            textAlign = TextAlign.Center,
        )
    }
}
