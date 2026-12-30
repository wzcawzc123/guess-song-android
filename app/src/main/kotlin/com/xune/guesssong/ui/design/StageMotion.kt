package com.xune.guesssong.ui.design

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 动效规格：全项目的动画时长与弹簧参数只从这里取。
 *
 * 游戏感和 App 感的差别，很大一部分在「动画节奏」：
 *   - App 用统一的 300ms ease，什么都是慢慢淡入，显得温吞
 *   - 游戏用小而快、带过冲的弹簧，按下去立刻有反应，回弹还带一点「弹」
 *
 * 所以这里刻意把「按下」做得极快（90ms），把「回弹」做成带过冲的弹簧。
 */
object StageMotion {

    // ---------- 时长（毫秒） ----------

    /** 90ms —— 按下。要快到几乎感觉不到延迟，才有「按到了」的确定感 */
    const val Instant = 90

    /** 150ms —— 状态切换（选中、展开） */
    const val Quick = 150

    /** 220ms —— 页面内元素进出 */
    const val Standard = 220

    /** 320ms —— 页面转场、大块布局变化 */
    const val Slow = 320

    /** 600ms —— 数字滚动、进度填充等需要「看着它变化」的过程 */
    const val CountUp = 600

    /** 800ms —— 强调动画（光环扫过） */
    const val Emphasis = 800

    // ---------- 弹簧 ----------

    /**
     * 按下回弹：刚性高、阻尼低。
     * 阻尼比 0.35 意味着会明显过冲再回正——这就是「肉感」的来源。
     */
    val pressSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.35f,
        stiffness = 1400f,
    )

    /** 位置移动：稍微soft一点，避免抖动 */
    val positionSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.75f,
        stiffness = 700f,
    )

    /** 尺寸变化：阻尼高，不要过冲（尺寸过冲会显得卡顿） */
    val sizeSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.9f,
        stiffness = 600f,
    )

    /** 弹跳（答对时的缩放）：过冲明显，像球落地反弹 */
    val bounceSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow,
    )

    // ---------- 位移量 ----------

    /** 按钮按下时的下沉距离。4dp 是"刚好能感觉到但不会跳动"的量 */
    val pressOffset: Dp = 4.dp

    /** 卡片按下的额外下沉 */
    val cardPressOffset: Dp = 3.dp

    /** 按钮底边（实心色块）的高度，等于按下下沉量，按下时正好被"压平" */
    val buttonEdge: Dp = 4.dp

    // ---------- 渐变 ----------

    /** 标准淡入 */
    fun <T> fadeIn(durationMs: Int = Standard) = tween<T>(durationMillis = durationMs)

    /** 快速淡入 */
    fun <T> fadeInFast() = tween<T>(durationMillis = Quick)
}
