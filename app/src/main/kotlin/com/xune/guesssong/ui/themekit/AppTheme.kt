package com.xune.guesssong.ui.themekit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.itos.coui.theme.LocalCouiDarkTheme
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.theme.platformDynamicColors

/** 两套视觉体系，共用同一份莫奈种子色。 */
enum class ThemeStyle(val key: String, val label: String, val shortLabel: String) {
    HYPER_OS("hyperos", "HyperOS 液态玻璃", "HyperOS"),
    COLOR_OS("coloros", "ColorOS 凝光", "ColorOS"),
    ;

    companion object {
        fun fromKey(key: String?): ThemeStyle = entries.firstOrNull { it.key == key } ?: HYPER_OS
    }
}

/** 当前生效的深浅（由 themeMode + 系统状态解析）。 */
val LocalResolvedDarkMode = staticCompositionLocalOf { false }

/** 当前外观设置，供页面读取（如顶栏模糊开关）。 */
val LocalAppearanceSettings = staticCompositionLocalOf { AppearanceSettings() }

/** 动态取色的来源：用户选的 accent，或跟随壁纸。 */
@Composable
fun resolveDarkMode(mode: AppearanceThemeMode): Boolean = when (mode) {
    AppearanceThemeMode.SYSTEM -> isSystemInDarkTheme()
    AppearanceThemeMode.LIGHT -> false
    AppearanceThemeMode.DARK -> true
}

/**
 * 应用主题入口 · 对齐 Eta 的 AgentAppTheme。
 *
 * 行为：
 * - themeMode 决定深浅；monetEnabled 决定莫奈取色还是 Miuix 经典配色
 * - paletteStyle 对应 10 种 tonal palette，colorSpec 用 Spec2025
 * - accentColor 非 SYSTEM 时作种子色；SYSTEM 且 paletteStyle 非 TonalSpot 时
 *   先取系统动态色 primary 再生成（与 Eta 一致）
 * - pureBlackEnabled 在莫奈 + 深色时把 background/surface 压成纯黑
 * - densityScale 通过局部 Density 给全应用做尺寸缩放
 */
@Composable
fun AppTheme(
    state: AppThemeState,
    content: @Composable () -> Unit,
) {
    val appearance = state.appearance
    // 统一基调：固定暗夜舞台深色。外观里的「深浅模式 / 莫奈」不再改变游戏 UI，
    // 只保留用户调的字体缩放（densityScale）。
    val baseDensity = LocalDensity.current
    val effectiveScale = normalizeAppearanceDensityScale(appearance.densityScale)
    val appDensity = remember(baseDensity, effectiveScale) {
        if (effectiveScale == DEFAULT_APPEARANCE_DENSITY_SCALE) baseDensity
        else Density(density = baseDensity.density * effectiveScale, fontScale = baseDensity.fontScale)
    }

    CompositionLocalProvider(
        LocalAppDark provides true,
        LocalResolvedDarkMode provides true,
        LocalAppearanceSettings provides appearance,
        LocalAppTheme provides state,
        LocalDensity provides appDensity,
    ) {
        MiuixTheme(colors = com.xune.guesssong.ui.StageColors) {
            content()
        }
    }
}

/** 由外观设置构造 Miuix ThemeController（对齐 Eta 的 rememberAppearanceThemeController）。 */
@Composable
private fun rememberAppearanceThemeController(
    appearance: AppearanceSettings,
    isDark: Boolean,
): ThemeController {
    val colorSchemeMode = when {
        !appearance.monetEnabled && appearance.themeMode == AppearanceThemeMode.LIGHT -> ColorSchemeMode.Light
        !appearance.monetEnabled && appearance.themeMode == AppearanceThemeMode.DARK -> ColorSchemeMode.Dark
        !appearance.monetEnabled -> ColorSchemeMode.System
        appearance.themeMode == AppearanceThemeMode.LIGHT -> ColorSchemeMode.MonetLight
        appearance.themeMode == AppearanceThemeMode.DARK -> ColorSchemeMode.MonetDark
        else -> ColorSchemeMode.MonetSystem
    }
    val systemSeedColor = if (
        appearance.monetEnabled &&
        appearance.accentColor == AppearanceAccentColor.SYSTEM &&
        appearance.paletteStyle != AppearancePaletteStyle.TONAL_SPOT
    ) {
        platformDynamicColors(isDark).primary
    } else {
        null
    }
    val keyColor = when {
        !appearance.monetEnabled -> null
        appearance.accentColor == AppearanceAccentColor.SYSTEM -> systemSeedColor
        else -> appearance.accentColor.seedColor()
    }
    return remember(colorSchemeMode, keyColor, appearance.paletteStyle, isDark) {
        ThemeController(
            colorSchemeMode = colorSchemeMode,
            keyColor = keyColor,
            colorSpec = ThemeColorSpec.Spec2025,
            paletteStyle = appearance.paletteStyle.toMiuixPaletteStyle(),
            isDark = isDark,
        )
    }
}

/** 纯黑模式：莫奈 + 深色时把背景与表面压成纯黑（对齐 Eta）。 */
private fun applyPureBlackBackground(
    colors: Colors,
    appearance: AppearanceSettings,
    isDark: Boolean,
): Colors = if (appearance.monetEnabled && appearance.pureBlackEnabled && isDark) {
    colors.copy(background = Color.Black, surface = Color.Black)
} else {
    colors
}

private fun AppearancePaletteStyle.toMiuixPaletteStyle(): ThemePaletteStyle = when (this) {
    AppearancePaletteStyle.TONAL_SPOT -> ThemePaletteStyle.TonalSpot
    AppearancePaletteStyle.NEUTRAL -> ThemePaletteStyle.Neutral
    AppearancePaletteStyle.VIBRANT -> ThemePaletteStyle.Vibrant
    AppearancePaletteStyle.EXPRESSIVE -> ThemePaletteStyle.Expressive
    AppearancePaletteStyle.RAINBOW -> ThemePaletteStyle.Rainbow
    AppearancePaletteStyle.FRUIT_SALAD -> ThemePaletteStyle.FruitSalad
    AppearancePaletteStyle.MONOCHROME -> ThemePaletteStyle.Monochrome
    AppearancePaletteStyle.FIDELITY -> ThemePaletteStyle.Fidelity
    AppearancePaletteStyle.CONTENT -> ThemePaletteStyle.Content
    AppearancePaletteStyle.CMF -> ThemePaletteStyle.Cmf
}

private fun AppearanceAccentColor.seedColor(): Color = when (this) {
    AppearanceAccentColor.SYSTEM, AppearanceAccentColor.BLUE -> Color(0xFF4285F4)
    AppearanceAccentColor.PURPLE -> Color(0xFF7C4DFF)
    AppearanceAccentColor.PINK -> Color(0xFFE91E63)
    AppearanceAccentColor.RED -> Color(0xFFEA4335)
    AppearanceAccentColor.ORANGE -> Color(0xFFFF5722)
    AppearanceAccentColor.YELLOW -> Color(0xFFFBBC04)
    AppearanceAccentColor.GREEN -> Color(0xFF34A853)
    AppearanceAccentColor.TEAL -> Color(0xFF00BCD4)
}

/** 把 miuix 语义色桥接成 Material 3 角色，供 COUI 组件跟随莫奈配色。 */
private fun Colors.toMaterialScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiaryContainer,
        onTertiary = onTertiaryContainer,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceSecondary,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
        outlineVariant = dividerLine,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
    )
}
