package com.xune.guesssong.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.xune.guesssong.ui.design.Brand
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
val StageColors = lightColorScheme(
    primary = Brand.Mint,
    onPrimary = Color(0xFF06202A),
    primaryVariant = Brand.MintDeep,
    onPrimaryVariant = Brand.MintBright,
    primaryContainer = Brand.Mint.copy(alpha = 0.20f),
    onPrimaryContainer = Brand.MintBright,

    error = Brand.Danger,
    onError = Color(0xFF2B0606),
    errorContainer = Brand.Danger.copy(alpha = 0.18f),
    onErrorContainer = Color(0xFFFFD9D5),

    disabledPrimary = Brand.Mint.copy(alpha = 0.35f),
    disabledOnPrimary = Color(0x80FFFFFF),
    disabledPrimaryButton = Color(0x22FFFFFF),
    disabledOnPrimaryButton = Color(0x66FFFFFF),
    disabledPrimarySlider = Brand.Mint.copy(alpha = 0.22f),

    secondary = Color(0x1FFFFFFF),
    onSecondary = Color.White,
    secondaryVariant = Color(0x14FFFFFF),
    onSecondaryVariant = Color.White,
    disabledSecondary = Color(0x10FFFFFF),
    disabledOnSecondary = Color(0x66FFFFFF),
    disabledSecondaryVariant = Color(0x10FFFFFF),
    disabledOnSecondaryVariant = Color(0x66FFFFFF),
    secondaryContainer = Color(0x1FFFFFFF),
    onSecondaryContainer = Color.White,
    secondaryContainerVariant = Color(0x14FFFFFF),
    onSecondaryContainerVariant = Color(0xB3FFFFFF),

    tertiaryContainer = Brand.Mint.copy(alpha = 0.12f),
    onTertiaryContainer = Brand.Mint,
    tertiaryContainerVariant = Color(0x1FFFFFFF),

    background = Color(0xFF0A1A22),
    onBackground = Color.White,
    onBackgroundVariant = Color(0x99FFFFFF),
    surface = Color(0xFF0A1A22),
    onSurface = Color.White,
    surfaceVariant = Color(0x1FFFFFFF),
    onSurfaceSecondary = Color(0x99FFFFFF),
    onSurfaceVariantSummary = Color(0x99FFFFFF),
    onSurfaceVariantActions = Color(0x80FFFFFF),
    disabledOnSurface = Color(0x66FFFFFF),
    surfaceContainer = Color(0x14FFFFFF),
    onSurfaceContainer = Color.White,
    onSurfaceContainerVariant = Color(0x99FFFFFF),
    surfaceContainerHigh = Color(0x1FFFFFFF),
    onSurfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0x28FFFFFF),
    onSurfaceContainerHighest = Color.White,

    outline = Color(0x33FFFFFF),
    dividerLine = Color(0x22FFFFFF),
    windowDimming = Color.Black.copy(alpha = 0.65f),

    sliderKeyPoint = Color(0x66FFFFFF),
    sliderKeyPointForeground = Brand.MintBright,
    sliderBackground = Color(0x26FFFFFF),)

@Composable
fun GuessSongTheme(content: @Composable () -> Unit) {
    val controller = remember {
        ThemeController(colorSchemeMode = ColorSchemeMode.Light, lightColors = StageColors)
    }
    MiuixTheme(controller = controller, content = content)
}
