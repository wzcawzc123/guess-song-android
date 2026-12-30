package com.tinggecaiming.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/** 统一动效令牌：全项目只从这里取时长与曲线，保证手感一致。 */
object MotionSpec {
    const val DurationFast = 140
    const val DurationNormal = 260
    const val DurationSlow = 420
    const val DurationCelebrate = 900

    val EaseOut: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseInOut: Easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    val EaseBounce: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

    fun <T> fast() = tween<T>(DurationFast, easing = EaseOut)
    fun <T> normal() = tween<T>(DurationNormal, easing = EaseOut)
    fun <T> slow() = tween<T>(DurationSlow, easing = EaseInOut)
    fun <T> pop() = spring<T>(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
    fun <T> gentle() = spring<T>(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)
}
