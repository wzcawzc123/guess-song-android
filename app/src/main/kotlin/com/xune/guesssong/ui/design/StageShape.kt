package com.xune.guesssong.ui.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * 圆角与描边尺度：全项目只允许这 5 档。
 *
 * 重构前有 37 处圆角，从 8dp 到 24dp 各种值都有，卡片挨在一起时圆角对不齐。
 */
object StageShape {
    /** 12dp —— 小元件：chip、标签 */
    val sm = RoundedCornerShape(12.dp)

    /** 16dp —— 中等元件：按钮、输入框 */
    val md = RoundedCornerShape(16.dp)

    /** 20dp —— 卡片标准 */
    val lg = RoundedCornerShape(20.dp)

    /** 28dp —— 大面板、弹层 */
    val xl = RoundedCornerShape(28.dp)

    /** 胶囊：完全圆角 */
    val pill = RoundedCornerShape(percent = 50)

    /** 圆形（唱片、头像） */
    val circle = RoundedCornerShape(percent = 50)
}

/**
 * 描边宽度。
 * 1dp 用于常规分割，2dp 用于强调选中态（配主题色描边），3dp 用于按钮底边（物理感）。
 */
object StageBorder {
    val hairline = 1.dp
    val emphasis = 2.dp
    val buttonEdge = 3.dp
}

/**
 * 组件尺寸常量：把散落在各处的组件高度收敛到这里。
 * 高度按 4dp 网格对齐，保证并排元件等高。
 */
object StageSize {
    /** 主按钮高度 —— 足够大，拇指容易命中 */
    val buttonPrimary = 56.dp

    /** 次按钮高度 */
    val buttonSecondary = 44.dp

    /** 曲库 chip 高度 */
    val chip = 40.dp

    /** 图标：小 */
    val iconSm = 18.dp

    /** 图标：中（列表项） */
    val iconMd = 22.dp

    /** 图标：大（卡片头） */
    val iconLg = 26.dp

    /** 唱片：游戏页主视觉 */
    val vinylLarge = 220.dp

    /** 唱片：列表缩略 */
    val vinylSmall = 44.dp

    /** 唱片：首页主卡片 */
    val vinylMedium = 56.dp

    /** 图标容器（曲库 chip 里的圆角方块） */
    val iconBox = 32.dp
}
