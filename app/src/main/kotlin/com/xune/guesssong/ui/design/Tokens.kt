package com.xune.guesssong.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设计令牌：全站唯一的颜色 / 圆角 / 间距 / 字号来源。
 *
 * 设计北极星：「电台里的夜」——墨蓝底、琥珀高光，每一步操作都像按下一个会呼吸的按钮。
 *
 * 铁律：
 * - 不硬编码色值：所有颜色从 MiuixTheme / 莫奈取，跟随主题切换
 * - 不手绘组件：用 Miuix / COUI 现成组件，令牌只负责取值
 * - 间距走 Scale：4/8/12/16/20/24/32，不出现 7dp 这种随手值
 */
object Tokens {

    // ---------- 颜色（委托 MiuixTheme，跟随莫奈与双主题） ----------
    val background: Color @Composable @ReadOnlyComposable get() = MiuixTheme.colorScheme.background
    val surface: Color @Composable @ReadOnlyComposable get() = MiuixTheme.colorScheme.surfaceContainerHigh
    val accent: Color @Composable @ReadOnlyComposable get() = MiuixTheme.colorScheme.primary
    val onAccent: Color @Composable @ReadOnlyComposable get() = MiuixTheme.colorScheme.onPrimary
    val textPrimary: Color @Composable @ReadOnlyComposable get() = MiuixTheme.colorScheme.onSurface
    val textSecondary: Color @Composable @ReadOnlyComposable get() = MiuixTheme.colorScheme.onSurfaceSecondary
    val success: Color @Composable @ReadOnlyComposable get() = MiuixTheme.colorScheme.primary
    val danger: Color @Composable @ReadOnlyComposable get() = MiuixTheme.colorScheme.error
    val divider: Color @Composable @ReadOnlyComposable get() = MiuixTheme.colorScheme.dividerLine
    val highlight: Color @Composable @ReadOnlyComposable get() = MiuixTheme.colorScheme.primary

    // ---------- 圆角 ----------
    val RadiusSm: Dp = 12.dp
    val RadiusMd: Dp = 16.dp
    val RadiusLg: Dp = 22.dp
    val RadiusXl: Dp = 28.dp
    val RadiusPill: Dp = 50.dp

    // ---------- 间距（4 基准） ----------
    val Space2: Dp = 4.dp
    val Space3: Dp = 8.dp
    val Space4: Dp = 12.dp
    val Space5: Dp = 16.dp
    val Space6: Dp = 20.dp
    val Space7: Dp = 24.dp
    val Space8: Dp = 32.dp

    val PagePadding: Dp = Space6
    val CardPadding: Dp = Space5
    val CardGap: Dp = Space4

    // ---------- 字号（层级） ----------
    val DisplaySize = 32.sp
    val TitleSize = 22.sp
    val HeadingSize = 18.sp
    val BodySize = 15.sp
    val CaptionSize = 12.sp
    val TinySize = 11.sp

    // ---------- 字重 ----------
    val DisplayWeight = FontWeight.Black
    val TitleWeight = FontWeight.Bold
    val BodyWeight = FontWeight.Medium
    val CaptionWeight = FontWeight.Normal

    // ---------- 透明度 ----------
    val ScrimAlpha = 0.6f
    val DisabledAlpha = 0.4f
    val DecorAlpha = 0.35f
}
