package com.xune.guesssong.ui.design

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

/**
 * 字号阶梯：全项目只允许这 8 档 × 3 字重。
 *
 * 重构前有 93 处自由组合的 fontsize，导致「标题」在不同页面大小不一。
 * 这里把层级固定下来，任何新界面都从这 8 档里选，不允许再写裸 sp。
 *
 * 遵循 Material 的层级逻辑：display → headline → title → body → label，
 * 相邻层级字号差 ≥ 3sp，保证缩略图里也能看出主次。
 */
object StageType {

    /** 结算页总分等超大字，全项目仅此一处使用 */
    val display = TextStyle(
        fontSize = 44.sp,
        lineHeight = 52.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.5).sp,
    )

    /** 页面主标题（首页「听歌猜歌名」） */
    val headline = TextStyle(
        fontSize = 30.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.3).sp,
    )

    /** 区块标题（「选玩法」「错题本与收藏」） */
    val title = TextStyle(
        fontSize = 19.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
    )

    /** 卡片标题（曲库名、歌曲名） */
    val subtitle = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
    )

    /** 正文（选项、描述） */
    val body = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    )

    /** 辅助说明（卡片副标题、提示语） */
    val caption = TextStyle(
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal,
    )

    /** 标签（chip、角标） */
    val label = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    )

    /** 极小注（版权、路径等可以放弃阅读的内容） */
    val micro = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Normal,
    )

    // ---------- 数字专用 ----------
    // 数字用等宽字形，避免 0→9 切换时宽度跳动（分数滚动动画的必要条件）

    /** 分数滚动用：等宽数字 */
    val numeric = display.copy(
        fontFeatureSettings = "tnum",
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
        ),
    )

    /** 大号数字（统计卡、倒计时） */
    val numericLarge = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Black,
        fontFeatureSettings = "tnum",
    )

    /** 中号数字（卡片上的计数） */
    val numericMedium = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
    )
}
