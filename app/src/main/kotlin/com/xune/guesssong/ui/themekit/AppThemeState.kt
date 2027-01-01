package com.xune.guesssong.ui.themekit

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 应用级主题状态：视觉体系（HyperOS / ColorOS）+ Eta 风格的外观设置。
 */
data class AppThemeState(
    val style: ThemeStyle = ThemeStyle.HYPER_OS,
    val appearance: AppearanceSettings = AppearanceSettings(),
)

val LocalAppTheme = staticCompositionLocalOf { AppThemeState() }

/** 当前生效的深浅（已按 themeMode 解析），供系统栏图标等使用。 */
val LocalAppDark = staticCompositionLocalOf { false }
