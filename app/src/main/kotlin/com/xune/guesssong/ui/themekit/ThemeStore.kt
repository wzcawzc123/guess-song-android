package com.xune.guesssong.ui.themekit

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 主题与外观设置的本地持久化（SharedPreferences + StateFlow）。 */
class ThemeStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("app_theme", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppThemeState> = _state

    fun update(transform: (AppThemeState) -> AppThemeState) {
        val next = transform(_state.value)
        if (next == _state.value) return
        _state.value = next
        write(next)
    }

    fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) =
        update { it.copy(appearance = transform(it.appearance)) }

    fun setStyle(style: ThemeStyle) = update { it.copy(style = style) }
    fun setThemeMode(mode: AppearanceThemeMode) = updateAppearance { it.copy(themeMode = mode) }
    fun setMonetEnabled(enabled: Boolean) = updateAppearance { it.copy(monetEnabled = enabled) }
    fun setPaletteStyle(style: AppearancePaletteStyle) = updateAppearance { it.copy(paletteStyle = style) }
    fun setAccentColor(accent: AppearanceAccentColor) = updateAppearance { it.copy(accentColor = accent) }
    fun setPureBlack(enabled: Boolean) = updateAppearance { it.copy(pureBlackEnabled = enabled) }
    fun setProgressiveBlur(enabled: Boolean) = updateAppearance { it.copy(progressiveBlurEnabled = enabled) }
    fun setDensityScale(scale: Float) =
        updateAppearance { it.copy(densityScale = normalizeAppearanceDensityScale(scale)) }

    fun setSwipeDismiss(enabled: Boolean) = updateAppearance { it.copy(swipeDismissEnabled = enabled) }
    fun setPredictiveBack(enabled: Boolean) = updateAppearance { it.copy(predictiveBackEnabled = enabled) }

    private fun write(state: AppThemeState) {
        val a = state.appearance
        prefs.edit()
            .putString(KEY_STYLE, state.style.key)
            .putString(KEY_THEME_MODE, a.themeMode.persistedValue)
            .putBoolean(KEY_MONET, a.monetEnabled)
            .putString(KEY_PALETTE, a.paletteStyle.persistedValue)
            .putString(KEY_ACCENT, a.accentColor.persistedValue)
            .putBoolean(KEY_PURE_BLACK, a.pureBlackEnabled)
            .putBoolean(KEY_BLUR, a.progressiveBlurEnabled)
            .putBoolean(KEY_SWIPE, a.swipeDismissEnabled)
            .putBoolean(KEY_PREDICTIVE, a.predictiveBackEnabled)
            .putFloat(KEY_DENSITY, a.densityScale)
            .apply()
    }

    private fun read(): AppThemeState {
        val d = AppearanceSettings()
        return AppThemeState(
            style = ThemeStyle.fromKey(prefs.getString(KEY_STYLE, null)),
            appearance = AppearanceSettings(
                themeMode = AppearanceThemeMode.fromPersistedValue(prefs.getString(KEY_THEME_MODE, null)),
                monetEnabled = prefs.getBoolean(KEY_MONET, d.monetEnabled),
                paletteStyle = AppearancePaletteStyle.fromPersistedValue(prefs.getString(KEY_PALETTE, null)),
                accentColor = AppearanceAccentColor.fromPersistedValue(prefs.getString(KEY_ACCENT, null)),
                pureBlackEnabled = prefs.getBoolean(KEY_PURE_BLACK, d.pureBlackEnabled),
                progressiveBlurEnabled = prefs.getBoolean(KEY_BLUR, d.progressiveBlurEnabled),
                swipeDismissEnabled = prefs.getBoolean(KEY_SWIPE, d.swipeDismissEnabled),
                predictiveBackEnabled = prefs.getBoolean(KEY_PREDICTIVE, d.predictiveBackEnabled),
                densityScale = prefs.getFloat(KEY_DENSITY, d.densityScale),
            ),
        )
    }

    private companion object {
        const val KEY_STYLE = "style"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_MONET = "monet"
        const val KEY_PALETTE = "palette_style"
        const val KEY_ACCENT = "accent"
        const val KEY_PURE_BLACK = "pure_black"
        const val KEY_BLUR = "blur"
        const val KEY_SWIPE = "swipe_dismiss"
        const val KEY_PREDICTIVE = "predictive_back"
        const val KEY_DENSITY = "density"
    }
}
