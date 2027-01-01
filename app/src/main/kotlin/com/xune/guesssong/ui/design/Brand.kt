package com.xune.guesssong.ui.design

import androidx.compose.ui.graphics.Color

/**
 * 本作的品牌色与舞台色。
 *
 * 全部取自美术素材本身（Logo 的薄荷青绿、黑胶标签、立绘光晕、演唱会紫），
 * 是这套插画的视觉资产，因此**不随莫奈取色变化**——换掉就会和插画打架。
 *
 * 用途分工：
 * - [Mint] 主色：CTA、选中、光晕
 * - [MintBright] 高光：副标题、图标、描边高光
 * - [MintDeep] 暗部：渐变起点、压暗
 * - [Gold] 成就色：分数、连击、排名
 * - [Night*] 舞台底色：墨蓝到紫黑的三段渐变
 */
object Brand {

    /** 主色：薄荷青绿。 */
    val Mint = Color(0xFF2AC6AB)

    /** 高光薄荷：用于副标题、图标高亮。 */
    val MintBright = Color(0xFF7CF0DE)

    /** 暗部薄荷：渐变起点、深色描边。 */
    val MintDeep = Color(0xFF0B8C79)

    /** 成就金：分数与连击。 */
    val Gold = Color(0xFFFFD98A)

    /** 暖金高光：撒花、达成。 */
    val GoldBright = Color(0xFFFFE8A3)

    /** 危险色：答错，低饱和避免惩罚感。 */
    val Danger = Color(0xFFE5657F)

    /** 舞台顶：带一点青的墨蓝。 */
    val NightTop = Color(0xFF0B1D26)

    /** 舞台中：深墨蓝。 */
    val NightMid = Color(0xFF08131B)

    /** 舞台底：近黑。 */
    val NightBottom = Color(0xFF040A0E)

    /** 玻璃卡片底：半透明白，叠在夜色上呈磨砂感。 */
    val Glass = Color(0x1FFFFFFF)

    /** 次要文字：半透明白，用于标签与说明。 */
    val WhiteDim = Color(0x99FFFFFF)

    /** 玻璃卡片描边。 */
    val GlassStroke = Color(0x33FFFFFF)
}
