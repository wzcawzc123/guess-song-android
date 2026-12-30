package com.xune.guesssong.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.Text
import kotlin.math.roundToInt

/**
 * 滚动计数：数字从旧值平滑滚到新值，而不是瞬间跳变。
 *
 * 这是"游戏感"里最便宜也最有效的招数之一——分数跳变读起来像后台刷新，
 * 滚动到位才像"我挣到了这些分"。用 Animatable 保证中途改目标值也能顺滑衔接。
 */
@Composable
fun RollingNumber(
    value: Int,
    style: TextStyle = StageType.numericLarge,
    color: androidx.compose.ui.graphics.Color = Palette.TextPrimary,
    modifier: Modifier = Modifier,
    durationMs: Int = StageMotion.CountUp,
) {
    val anim = remember { Animatable(value.toFloat()) }
    val target by rememberUpdatedState(value)

    LaunchedEffect(value) {
        anim.animateTo(
            targetValue = value.toFloat(),
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = durationMs,
                easing = androidx.compose.animation.core.FastOutSlowInEasing,
            ),
        )
    }

    Text(
        text = anim.value.roundToInt().toString(),
        style = style,
        color = color,
        modifier = modifier,
    )
}

/**
 * 按下缩放修饰符（不带动画的简化版，用于卡片）。
 * 与 [StageButtons] 的下沉不同：卡片用轻微缩放，因为卡片不该"沉下去"。
 */
@Composable
fun Modifier.pressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = StageMotion.pressSpring,
        label = "pressScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * 抖动动画修饰符：答错时左右轻抖。
 *
 * 抖动量随进度衰减（越抖越小），比固定幅度的往复更像"撞到了然后弹回"。
 * @param trigger 每次变化都会重新播放一次（用递增计数驱动）
 * @param enabled 关闭时完全不抖
 */
@Composable
fun Modifier.shake(
    trigger: Int,
    enabled: Boolean = true,
    amplitudeDp: Float = 8f,
    cycles: Int = 3,
): Modifier {
    val density = LocalDensity.current
    val anim = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        if (!enabled || trigger == 0) return@LaunchedEffect
        anim.snapTo(0f)
        val ampPx = with(density) { amplitudeDp.toDp().toPx() }
        val steps = cycles * 2
        for (i in 1..steps) {
            // 衰减：每次幅度乘以 0.72
            val decay = Math.pow(0.72, i.toDouble()).toFloat()
            val dir = if (i % 2 == 1) 1f else -1f
            anim.animateTo(
                targetValue = dir * ampPx * decay,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 55,
                    easing = androidx.compose.animation.core.LinearEasing,
                ),
            )
        }
        anim.animateTo(0f, androidx.compose.animation.core.tween(40))
    }

    return this.graphicsLayer { translationX = anim.value }
}

/**
 * 弹跳修饰符：答对时放大再回弹。
 * @param trigger 变化即播放
 */
@Composable
fun Modifier.pop(
    trigger: Int,
    enabled: Boolean = true,
): Modifier {
    val scale = remember { Animatable(1f) }

    LaunchedEffect(trigger) {
        if (!enabled || trigger == 0) return@LaunchedEffect
        scale.animateTo(1.06f, animationSpec = androidx.compose.animation.core.tween(110))
        scale.animateTo(1f, animationSpec = StageMotion.bounceSpring)
    }

    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
