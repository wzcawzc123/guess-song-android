package com.xune.guesssong.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import io.github.sagar_viradiya.Koreography
import io.github.sagar_viradiya.LaunchKoreography

/**
 * 游戏复合动画编排（Koreography 封装）。
 *
 * 提供四个高频剧本，游戏里直接调用，不用每次手写 DSL：
 * - [CorrectFeedback]：答对反馈（暖光弹跳 + 轻微放大）
 * - [NumberBump]：数字跳动（分数/连击 +1 时的上跳）
 * - [CardEnter]：卡片错峰入场（列表 / 首页卡片）
 * - [ComboFlash]：连击高光扫过
 *
 * 每个剧本都是「Animatable 驱动 + 段落编排」，可中断、可重复触发。
 */

/** 答对反馈：暖光弹跳（scale 1 → 1.12 → 1）+ 轻微上跳。 */
@Composable
fun CorrectFeedback(
    trigger: Any?,
    onFinished: () -> Unit = {},
) {
    val scale = remember { Animatable(1f) }
    LaunchKoreography(state = trigger, onDanceFinished = onFinished) {
        move(scale, targetValue = 1.12f, animationSpec = spring(dampingRatio = 0.5f, stiffness = 380f))
        move(scale, targetValue = 1f, animationSpec = spring(dampingRatio = 0.75f, stiffness = 220f))
    }
}

/** 数字跳动：上跳再落（translateY 0 → -8 → 0），配合数字滚动。 */
@Composable
fun NumberBump(
    trigger: Any?,
    onFinished: () -> Unit = {},
) {
    val offset = remember { Animatable(0f) }
    LaunchKoreography(state = trigger, onDanceFinished = onFinished) {
        move(offset, targetValue = -8f, animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f))
        move(offset, targetValue = 0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f))
    }
}

/** 连击高光：亮度/透明度从 0.6 → 1 → 0.6 的呼吸扫过。 */
@Composable
fun ComboFlash(
    trigger: Any?,
    onFinished: () -> Unit = {},
) {
    val glow = remember { Animatable(0.6f) }
    LaunchKoreography(state = trigger, onDanceFinished = onFinished) {
        move(glow, targetValue = 1f, animationSpec = tween(220))
        move(glow, targetValue = 0.6f, animationSpec = tween(320))
    }
}

/**
 * 返回可直接 apply 到组件的 Animatable 剧本。
 *
 * 组件里：`val s = rememberPopScale(trigger); Modifier.graphicsLayer { scaleX = s.value; scaleY = s.value }`
 */

/** 弹跳缩放（答对、徽章达成）：1 → 1.12 → 1。返回 scale 动画值。 */
@Composable
fun rememberPopScale(trigger: Any?): Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    val scale = remember { Animatable(1f) }
    LaunchKoreography(state = trigger) {
        move(scale, targetValue = 1.12f, animationSpec = spring(dampingRatio = 0.5f, stiffness = 380f))
        move(scale, targetValue = 1f, animationSpec = spring(dampingRatio = 0.75f, stiffness = 220f))
    }
    return scale
}

/** 上跳位移（数字跳动）：0 → -8 → 0。返回 Y 偏移动画值。 */
@Composable
fun rememberBumpOffset(trigger: Any?): Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    val offset = remember { Animatable(0f) }
    LaunchKoreography(state = trigger) {
        move(offset, targetValue = -8f, animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f))
        move(offset, targetValue = 0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f))
    }
    return offset
}

/** 进场淡入（列表/卡片错峰）：0 → 1。返回 alpha 动画值。 */
@Composable
fun rememberFadeIn(trigger: Any?, durationMs: Int = Motion.ENTER): Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    val alpha = remember { Animatable(0f) }
    LaunchKoreography(state = trigger) {
        move(alpha, targetValue = 1f, animationSpec = tween(durationMs))
    }
    return alpha
}

/**
 * 卡片错峰入场：透明度 + 上移（12dp → 0）。
 * 用法：`val t = rememberCardEnter(index, trigger); Modifier.graphicsLayer { alpha = t.alpha.value; translationY = t.offsetY.value }`
 */
@Composable
fun rememberCardEnter(index: Int, trigger: Any?): CardEnterState {
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(12f) }
    val delayMs = (index % 8) * 40  // 错峰：每张卡延迟 40ms，最多 8 张一循环
    LaunchKoreography(state = trigger) {
        move(alpha, targetValue = 1f, animationSpec = tween(Motion.ENTER + delayMs))
        move(offsetY, targetValue = 0f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 220f))
    }
    return CardEnterState(alpha, offsetY)
}

@Stable
class CardEnterState(
    val alpha: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    val offsetY: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
)
