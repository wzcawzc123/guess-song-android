package com.xune.guesssong.ui.themekit

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

const val MIN_APPEARANCE_DENSITY_SCALE = 0.8f
const val MAX_APPEARANCE_DENSITY_SCALE = 1.1f
const val DEFAULT_APPEARANCE_DENSITY_SCALE = 1f

fun normalizeAppearanceDensityScale(value: Float): Float {
    if (!value.isFinite()) return DEFAULT_APPEARANCE_DENSITY_SCALE
    val clamped = value.coerceIn(MIN_APPEARANCE_DENSITY_SCALE, MAX_APPEARANCE_DENSITY_SCALE)
    return (clamped * 100f).roundToInt() / 100f
}

/**
 * 外观设置 · 对齐 Eta 的 AppearanceSettings。
 *
 * 与「纯色模式 vs 莫奈」的 Eta 语义保持一致：
 * - themeMode 决定深浅（也可跟随系统）
 * - monetEnabled 为 false 时用 Miuix 经典配色；为 true 时从壁纸/种子色生成
 * - paletteStyle 对应 Miuix 的 10 种 tonal palette
 * - pureBlackEnabled 是「纯黑模式」（莫奈开启 + 深色时生效）
 * - progressiveBlurEnabled 控制顶栏渐进模糊
 */
@Serializable
data class AppearanceSettings(
    val themeMode: AppearanceThemeMode = AppearanceThemeMode.SYSTEM,
    val monetEnabled: Boolean = true,
    val paletteStyle: AppearancePaletteStyle = AppearancePaletteStyle.TONAL_SPOT,
    val accentColor: AppearanceAccentColor = AppearanceAccentColor.SYSTEM,
    val pureBlackEnabled: Boolean = false,
    val progressiveBlurEnabled: Boolean = true,
    val swipeDismissEnabled: Boolean = true,
    val predictiveBackEnabled: Boolean = true,
    val densityScale: Float = DEFAULT_APPEARANCE_DENSITY_SCALE,
)

@Serializable
enum class AppearanceThemeMode(val persistedValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromPersistedValue(value: String?): AppearanceThemeMode =
            entries.firstOrNull { it.persistedValue == value } ?: SYSTEM
    }
}

@Serializable
enum class AppearancePaletteStyle(val persistedValue: String, val label: String) {
    TONAL_SPOT("tonal_spot", "自然"),
    NEUTRAL("neutral", "素雅"),
    VIBRANT("vibrant", "鲜艳"),
    EXPRESSIVE("expressive", "张扬"),
    RAINBOW("rainbow", "彩虹"),
    FRUIT_SALAD("fruit_salad", "果味"),
    MONOCHROME("monochrome", "单色"),
    FIDELITY("fidelity", "原色"),
    CONTENT("content", "内容"),
    CMF("cmf", "CMF");

    companion object {
        fun fromPersistedValue(value: String?): AppearancePaletteStyle =
            entries.firstOrNull { it.persistedValue == value } ?: TONAL_SPOT
    }
}

@Serializable
enum class AppearanceAccentColor(val persistedValue: String, val label: String) {
    SYSTEM("system", "跟随壁纸"),
    BLUE("blue", "蓝"),
    PURPLE("purple", "紫"),
    PINK("pink", "粉"),
    RED("red", "红"),
    ORANGE("orange", "橙"),
    YELLOW("yellow", "黄"),
    GREEN("green", "绿"),
    TEAL("teal", "青");

    companion object {
        fun fromPersistedValue(value: String?): AppearanceAccentColor =
            entries.firstOrNull { it.persistedValue == value } ?: SYSTEM
    }
}
