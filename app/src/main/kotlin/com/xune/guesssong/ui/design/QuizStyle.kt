package com.xune.guesssong.ui.design

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * 最终效果图（docs/design/refs）配套的界面令牌。
 *
 * 与 [Palette] / [Lobby] 的分工：
 *  - [Palette] 是浅色薄荷主界面（大厅/选择模式/列表）的底色与语义色
 *  - [Lobby] 是 miuix 组件用的浅色主题
 *  - 本文件只放「保存一个色调的场景」：深青答题舞台、浅青答对页、粉红答错页、深色结算页
 * 颜色取值来自资源包 design-tokens.json（primary #1AC3A6 / stageDeep #095F6C / rewardGold #F5B93F / wrongPink #EB8694）
 */
object StageDark {
    val BgTop = Color(0xFF126877)
    val BgMid = Color(0xFF0A4654)
    val BgBottom = Color(0xFF052A34)
    val Text = Color(0xFFF2FCFA)
    val Sub = Color(0xFFA6DAD3)
    val Faint = Color(0xFF6FA8A3)
    val Gold = Color(0xFFF6C453)
    val GoldDeep = Color(0xFFD89B28)
    val Mint = Color(0xFF3FD9BE)
    val MintSoft = Color(0x2E3FD9BE)
    val Card = Color(0x14FFFFFF)
    val CardBorder = Color(0x2EFFFFFF)
    val OptionBg = Color(0xE8F3FBFA)
    val OptionText = Color(0xFF0E3B3F)
    val OptionBorder = Color(0xFFBFE9E2)
    val OptionIdle = Color(0xFFEAF7F4)
    val background: Brush get() = Brush.verticalGradient(0f to BgTop, 0.52f to BgMid, 1f to BgBottom)
}

object LightMintPage {
    val BgTop = Color(0xFFEAFBF6)
    val BgMid = Color(0xFFD9F5EE)
    val BgBottom = Color(0xFFC4ECE3)
    val Ink = Color(0xFF11433F)
    val Muted = Color(0xFF5D8983)
    val Mint = Color(0xFF1FC5AA)
    val MintDeep = Color(0xFF0F9E88)
    val MintBright = Color(0xFF55DCC4)
    val Card = Color(0xE6FFFFFF)
    val Stroke = Color(0xFFCDEBE3)
    val Gold = Color(0xFFE9A829)
    val GoldSoft = Color(0x33F5B93F)
    val Success = Color(0xFF19A986)
    val SuccessSoft = Color(0x2619A986)
    val background: Brush get() = Brush.verticalGradient(0f to BgTop, 0.55f to BgMid, 1f to BgBottom)
}

object PinkPage {
    val BgTop = Color(0xFFFDE8EC)
    val BgMid = Color(0xFFF9D2DC)
    val BgBottom = Color(0xFFF3BECA)
    val Ink = Color(0xFF7A2B44)
    val Muted = Color(0xFFA2657A)
    val Rose = Color(0xFFE5657F)
    val RoseDeep = Color(0xFFC94864)
    val RoseSoft = Color(0x33E5657F)
    val Card = Color(0xE6FFFFFF)
    val Stroke = Color(0xFFF3C4CF)
    val Mint = Color(0xFF1FC5AA)
    val MintDeep = Color(0xFF0F9E88)
    val background: Brush get() = Brush.verticalGradient(0f to BgTop, 0.55f to BgMid, 1f to BgBottom)
}

object DarkSummary {
    val BgTop = Color(0xFF123E57)
    val BgMid = Color(0xFF0A2A3C)
    val BgBottom = Color(0xFF04161F)
    val Text = Color(0xFFF2FCFA)
    val Sub = Color(0xFFA8D4D8)
    val Faint = Color(0xFF6F9CA4)
    val Gold = Color(0xFFF6C453)
    val Mint = Color(0xFF3FD9BE)
    val MintDeep = Color(0xFF19A88F)
    val Card = Color(0x1AFFFFFF)
    val CardBorder = Color(0x2EFFFFFF)
    val background: Brush get() = Brush.verticalGradient(0f to BgTop, 0.5f to BgMid, 1f to BgBottom)
}
