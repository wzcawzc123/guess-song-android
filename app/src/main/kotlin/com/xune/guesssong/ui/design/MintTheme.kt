package com.xune.guesssong.ui.design

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * 薄荷清新主题配色（浅色大厅 / 深色游戏页双主题）。
 *
 * 为什么单独一个文件：界面里有 98 处直接写死的 Color(0x…)，
 * 改一个颜色要翻 6 个文件。收口到这里之后，改令牌改一处即可。
 *
 * 两条约束：
 *  1. 只有一个主题色 [Mint]，其余是中性灰（墨绿/灰绿）或语义色
 *  2. 浅色与深色各自成套，不要混用（浅底上用深字、深底上用浅字）
 */
object Lobby {
    // ── 浅色大厅 ──
    /** 主墨色（标题、正文） */
    val Ink = Color(0xFF174B46)

    /** 次级文字 */
    val Muted = Color(0xFF64847E)

    /** 更弱的文字 */
    val Faint = Color(0xFF78938D)

    /** 主题色（按钮、选中态） */
    val Mint = Color(0xFF24BFA7)

    /** 主题色深一档（渐变底） */
    val MintDeep = Color(0xFF169C8A)

    /** 主题色亮一档（渐变顶） */
    val MintBright = Color(0xFF55DCC4)

    /** 描边 */
    val Stroke = Color(0xFFD8EFE8)

    /** 卡片底 */
    val Card = Color(0xFFF6FBF9)

    /** 选中底 */
    val CardSelected = Color(0xFFDDF8F0)

    /** 页面背景（上→中→下） */
    val Background = listOf(Color(0xFFE8FAF4), Color(0xFFF7FCFA), Color(0xFFE5F7F1))

    /** 主按钮渐变 */
    val ButtonBrush: Brush
        get() = Brush.horizontalGradient(listOf(MintBright, MintDeep))

    /** 主按钮上的文字 */
    val OnMint = Color(0xFF06443D)
}

/**
 * 深色游戏页配色（答题页 / 揭露页 / 结算页）。
 * 与 [Lobby] 是同一套薄荷色系，只是明度压低，让唱片和封面成为视觉主角。
 */
object Arena {
    /** 背景渐变：深青 → 墨绿 → 近黑 */
    val Background = listOf(Color(0xFF0B4642), Color(0xFF082A2B), Color(0xFF06191D))

    /** 卡片底 */
    val Card = Color(0xFF12332F)

    /** 卡片高亮 */
    val CardHigh = Color(0xFF1B4542)

    /** 描边 */
    val Stroke = Color(0x33FFFFFF)

    /** 主文字 */
    val Text = Color(0xFFF0FBF8)

    /** 次文字 */
    val TextDim = Color(0xFF9CC9C2)

    /** 弱文字 */
    val TextFaint = Color(0xFF6E9C95)

    /** 主题色（深底上提亮一档，保证对比度） */
    val Mint = Color(0xFF5FE0C3)
    val MintDeep = Color(0xFF21B99F)

    /** 按钮渐变 */
    val ButtonBrush: Brush
        get() = Brush.horizontalGradient(listOf(Color(0xFF68E6D0), Color(0xFF20B99F)))

    /** 按钮文字 */
    val OnMint = Color(0xFF06443D)
}
