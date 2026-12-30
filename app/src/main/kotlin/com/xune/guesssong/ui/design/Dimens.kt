package com.xune.guesssong.ui.design

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 间距尺度：全项目只允许这 8 档。
 *
 * 为什么强制：重构前有 338 处裸 `.dp`，每个数字都是随手写的，
 * 想统一调整等于改 338 个地方。收敛到 8 档之后，改 [Dimens] 一处即可全局生效，
 * 也让界面天然有节奏感——间距是 8 的倍数，视觉上就是会对齐的。
 *
 * 取值依据 4dp 基准网格：4 是最小可视间隙，8 是元素内间距，16 是区块内间距，
 * 24 是区块间距，32/40 用于页面级留白。
 */
object Dimens {
    /** 4dp —— 图标与文字间的最小间隙 */
    val xs: Dp = 4.dp

    /** 8dp —— 同类元素内部间距 */
    val sm: Dp = 8.dp

    /** 12dp —— 卡片内边距下限 */
    val md: Dp = 12.dp

    /** 16dp —— 卡片标准内边距 */
    val lg: Dp = 16.dp

    /** 20dp —— 卡片宽松内边距 */
    val xl: Dp = 20.dp

    /** 24dp —— 区块之间 */
    val xxl: Dp = 24.dp

    /** 32dp —— 页面级留白 */
    val xxxl: Dp = 32.dp

    /** 40dp —— 大区块留白 */
    val huge: Dp = 40.dp

    /** 页面左右边距（全项目统一，保证各页内容左边缘对齐） */
    val pageHorizontal: Dp = 20.dp

    /** 页面顶部留白（避开状态栏后） */
    val pageTop: Dp = 12.dp
}
