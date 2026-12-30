package com.xune.guesssong.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.xune.guesssong.ui.design.Palette
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * 应用主题：把 miuix 的语义色接到我们的设计系统上。
 *
 * miuix 组件（Button / Card / TextField / Switch 等）只认它自己的 colorScheme，
 * 所以这里做一次映射：miuix 需要什么语义色，就从 [Palette] 取什么。
 *
 * 强制深色：本应用是「暗夜舞台 + 薄荷青绿」的固定视觉，
 * 不跟随系统浅色模式——否则 miuix 组件在系统切浅色时会突然变白，和舞台背景打架。
 * 用 lightColorScheme 是因为 miuix 的「Light」指它自己的配色槽位映射方式，
 * 我们喂进去的仍然是深色值。
 */
private val StageColors = lightColorScheme(
    // ---------- 主色：薄荷青绿 ----------
    primary = Palette.Mint,
    onPrimary = Palette.OnMint,
    primaryVariant = Palette.MintPressed,
    onPrimaryVariant = Palette.MintBright,
    primaryContainer = Palette.Mint.copy(alpha = 0.18f),
    onPrimaryContainer = Palette.MintBright,

    // ---------- 语义：错误 ----------
    error = Palette.Danger,
    onError = Color(0xFF2B0606),
    errorContainer = Palette.Danger.copy(alpha = 0.16f),
    onErrorContainer = Color(0xFFFFD9D5),

    // ---------- 禁用态 ----------
    disabledPrimary = Palette.Mint.copy(alpha = 0.35f),
    disabledOnPrimary = Palette.OnMint.copy(alpha = 0.5f),
    disabledPrimaryButton = Palette.Mint.copy(alpha = 0.25f),
    disabledOnPrimaryButton = Palette.OnMint.copy(alpha = 0.45f),
    disabledPrimarySlider = Palette.Mint.copy(alpha = 0.2f),

    // ---------- 次级（中性面） ----------
    secondary = Palette.SurfaceHigh,
    onSecondary = Palette.TextPrimary,
    secondaryVariant = Palette.Surface,
    onSecondaryVariant = Palette.TextPrimary,
    disabledSecondary = Palette.Surface,
    disabledOnSecondary = Palette.TextTertiary,
    disabledSecondaryVariant = Palette.SurfaceSunken,
    disabledOnSecondaryVariant = Palette.TextTertiary,
    secondaryContainer = Palette.SurfaceHigh,
    onSecondaryContainer = Palette.TextSecondary,
    secondaryContainerVariant = Palette.Surface,
    onSecondaryContainerVariant = Palette.TextSecondary,

    // ---------- 三级容器 ----------
    tertiaryContainer = Palette.Mint.copy(alpha = 0.10f),
    onTertiaryContainer = Palette.Mint,
    tertiaryContainerVariant = Palette.SurfaceHigh,


    // ---------- 背景与表面 ----------
    background = Palette.BgBottom,
    onBackground = Palette.TextPrimary,
    onBackgroundVariant = Palette.TextSecondary,
    surface = Palette.BgBottom,
    onSurface = Palette.TextPrimary,
    surfaceVariant = Palette.SurfaceSunken,
    onSurfaceSecondary = Palette.TextSecondary,
    onSurfaceVariantSummary = Palette.TextSecondary,
    onSurfaceVariantActions = Palette.TextTertiary,
    disabledOnSurface = Palette.TextTertiary,
    surfaceContainer = Palette.Surface,
    onSurfaceContainer = Palette.TextPrimary,
    onSurfaceContainerVariant = Palette.TextSecondary,
    surfaceContainerHigh = Palette.SurfaceHigh,
    onSurfaceContainerHigh = Palette.TextPrimary,
    surfaceContainerHighest = Palette.SurfaceHigh,
    onSurfaceContainerHighest = Palette.TextPrimary,

    // ---------- 描边与分割 ----------
    outline = Palette.StrokeStrong,
    dividerLine = Palette.Stroke,
    windowDimming = Color.Black.copy(alpha = 0.72f),

    // ---------- 滑条 ----------
    sliderKeyPoint = Palette.TextTertiary,
    sliderKeyPointForeground = Palette.MintBright,
    sliderBackground = Palette.StrokeStrong,
)

@Composable
fun GuessSongTheme(content: @Composable () -> Unit) {
    val controller = remember {
        ThemeController(colorSchemeMode = ColorSchemeMode.Light, lightColors = StageColors)
    }
    MiuixTheme(controller = controller, content = content)
}
