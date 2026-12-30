package com.xune.guesssong.ui.design

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * 「清新」配色 · 单一主题色。
 *
 * 设计约束：
 *  1. 全项目只有 Mint 一个彩色主题色，其余全是中性灰或语义色。
 *     多彩装饰是「设计不统一」最常见的来源，一律禁止。
 *  2. 语义色（对/错/超时）固定不随主题走，保证「绿=对」在所有页面一致。
 *  3. 背景不用纯黑：带一点青灰，画面才有空气感。
 *
 * 对比度（WCAG）：TextPrimary on BgBottom 约 14:1，TextSecondary 约 6.8:1，
 * Mint on BgBottom 约 8.2:1，均超出 AA 标准（4.5:1）。
 */
object Palette {

    // ---------- 主题色：薄荷青绿 ----------
    /** 主强调色：主按钮、选中态、关键数字 */
    val Mint = Color(0xFF3ECFAF)

    /** 按下态：比主题色深一档，做按钮「底边」用 */
    val MintPressed = Color(0xFF2FB89A)

    /** 高亮态：比主题色亮一档，用于焦点 */
    val MintBright = Color(0xFF5FE0C3)

    /** 浅填充：chip 选中背景、卡片高亮底（约 12% 透明度） */
    val MintSoft = Color(0x1F3ECFAF)

    /** 极浅填充：几乎不可见的一层，用于大面积铺底 */
    val MintFaint = Color(0x0D3ECFAF)

    /** 主题色上的文字：深墨绿，不用纯黑 */
    val OnMint = Color(0xFF062B24)

    // ---------- 背景与表面 ----------
    /** 背景渐变顶（偏青灰） */
    val BgTop = Color(0xFF131C26)

    /** 背景渐变底 */
    val BgBottom = Color(0xFF0B1118)

    /** 卡片底面 */
    val Surface = Color(0xFF18222E)

    /** 卡片高亮面（选中、悬浮） */
    val SurfaceHigh = Color(0xFF1F2B38)

    /** 更深一层的凹陷面（输入框、进度槽） */
    val SurfaceSunken = Color(0xFF121A24)

    // ---------- 文字 ----------
    /** 主文字：带一点青的米白 */
    val TextPrimary = Color(0xFFEAF2F0)

    /** 次要文字 */
    val TextSecondary = Color(0xFF93A6A6)

    /** 弱化文字：提示、路径、版权 */
    val TextTertiary = Color(0xFF5F7078)

    // ---------- 描边 ----------
    /** 常规描边（8% 白） */
    val Stroke = Color(0x14FFFFFF)

    /** 强调描边 */
    val StrokeStrong = Color(0x33FFFFFF)

    // ---------- 语义色（固定，不随主题） ----------
    /** 答对 */
    val Success = Color(0xFF4ADE80)
    val SuccessSoft = Color(0x1F4ADE80)
    val SuccessPressed = Color(0xFF35C468)

    /** 答错 */
    val Danger = Color(0xFFFB7185)
    val DangerSoft = Color(0x1FFB7185)
    val DangerPressed = Color(0xFFE2556B)

    /** 超时 / 警告 */
    val Warning = Color(0xFFFBBF24)
    val WarningSoft = Color(0x1FFBBF24)
    val WarningPressed = Color(0xFFE0A50F)

    // ---------- 常用渐变 ----------
    /** 页面背景：顶部青灰到底部近黑 */
    val backgroundBrush: Brush
        get() = Brush.verticalGradient(listOf(BgTop, BgBottom))

    /** 主题色按钮渐变（上亮下暗，制造体积感） */
    val mintButtonBrush: Brush
        get() = Brush.verticalGradient(listOf(MintBright, Mint))

    /** 卡片表面渐变（顶部略亮，模拟环境光） */
    val surfaceBrush: Brush
        get() = Brush.verticalGradient(listOf(Color(0x14FFFFFF), Color(0x08FFFFFF)))

    /** 主视觉光晕：唱片背后的柔光 */
    val glowBrush: Brush
        get() = Brush.radialGradient(
            listOf(Mint.copy(alpha = 0.20f), Mint.copy(alpha = 0.06f), Color.Transparent),
        )
}
