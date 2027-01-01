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

/**
 * oil-motion-effect 的进离场缓动与预设（补进 StageMotion，不另开第二个库）。
 *
 * - [EaseEnter]：进场 / 展开，起步干脆、尾段柔和（指数减速 cubic-bezier 0.22, 1, 0.36, 1）
 * - [EaseExit]：离场 / 收起，加速曲线，比进场短 30–40%
 *
 * 弹簧预设对应 oil-motion-effect 的四个 preset：
 * - [snap]：开关、选中滑块、勾选、小控件换位
 * - [glide]：面板、抽屉、展开收起
 * - [flow]：视图切换、大面积位移、首屏主角
 * - [pop]：徽章、点赞、成功标记（小物件专用，明显回弹）
 */
object Motion {

    /** 进场 / 展开：起步干脆、尾段柔和（指数减速）。 */
    val EaseEnter: androidx.compose.animation.core.Easing =
        androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** 离场 / 收起：加速曲线，比进场短。 */
    val EaseExit: androidx.compose.animation.core.Easing =
        androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** 进场时长。 */
    const val ENTER = 200

    /** 离场时长（比进场短 35%）。 */
    const val EXIT = 130

    /** 开关、选中滑块、勾选、小控件换位：快、微回弹。 */
    fun <T> snap(): SpringSpec<T> = SpringSpec(dampingRatio = 0.559f, stiffness = 503.6f)

    /** 面板、抽屉、展开收起：稳、不回弹。 */
    fun <T> glide(): SpringSpec<T> = SpringSpec(dampingRatio = 1f, stiffness = 223.8f)

    /** 视图切换、大面积位移、首屏主角：慢、稳。 */
    fun <T> flow(): SpringSpec<T> = SpringSpec(dampingRatio = 1f, stiffness = 157.9f)

    /** 徽章、点赞、成功标记：小物件专用，明显回弹。 */
    fun <T> pop(): SpringSpec<T> = SpringSpec(dampingRatio = 0.341f, stiffness = 385.5f)
}
