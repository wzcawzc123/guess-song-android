package com.xune.guesssong.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * 暗夜舞台 · 黑胶唱机 设计令牌。
 * miuix 组件通过自定义的深色 Colors 统一换肤；这里再补充 miuix 语义之外的颜色。
 */
object Stage {
    val Gold = Color(0xFFE8B34B)
    val GoldHi = Color(0xFFF5C86B)
    val GoldInk = Color(0xFF1A1405)
    val GoldSoft = Color(0x29E8B34B)
    val GoldLine = Color(0x59E8B34B)

    val Green = Color(0xFF35D07F)
    val GreenSoft = Color(0x2635D07F)
    val Red = Color(0xFFFF5A5A)
    val RedSoft = Color(0x26FF5A5A)
    val Orange = Color(0xFFFF9F43)
    val OrangeSoft = Color(0x29FF9F43)

    val Text = Color(0xFFF5F1E8)
    val Text2 = Color(0xFFA7A3B5)
    val Text3 = Color(0xFF6E6A7E)

    val Bg = Color(0xFF0B0B10)
    val BgCenter = Color(0xFF171722)
    val Surface = Color(0xFF15151E)
    val SurfaceHigh = Color(0xFF1D1D29)
    val Stroke = Color(0x1AFFFFFF)
    val StrokeHi = Color(0x0FFFFFFF)
    val Panel = Color(0x0FFFFFFF)

    /** 面板纵向渐变（顶部略亮） */
    val panelBrush: androidx.compose.ui.graphics.Brush
        get() = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0x12FFFFFF), Color(0x0AFFFFFF)))
}

/** 强制深色舞台，不受系统浅色模式影响 */
private val StageColors = lightColorScheme(
    primary = Stage.Gold,
    onPrimary = Stage.GoldInk,
    primaryVariant = Color(0xFFC8942F),
    onPrimaryVariant = Stage.GoldHi,
    error = Stage.Red,
    onError = Color(0xFF2B0606),
    errorContainer = Color(0xFF3A1616),
    onErrorContainer = Color(0xFFFFD9D5),
    disabledPrimary = Color(0xFF5A4A24),
    disabledOnPrimary = Color(0xFF9B8A63),
    disabledPrimaryButton = Color(0xFF4A3D20),
    disabledOnPrimaryButton = Color(0xFF8B7A55),
    disabledPrimarySlider = Color(0xFF4A3D20),
    primaryContainer = Color(0xFF3A2E14),
    onPrimaryContainer = Stage.GoldHi,
    secondary = Color(0xFF2A2A35),
    onSecondary = Stage.Text,
    secondaryVariant = Color(0xFF23232D),
    onSecondaryVariant = Stage.Text,
    disabledSecondary = Color(0xFF1E1E26),
    disabledOnSecondary = Stage.Text3,
    disabledSecondaryVariant = Color(0xFF1C1C24),
    disabledOnSecondaryVariant = Stage.Text3,
    secondaryContainer = Color(0xFF1E1E28),
    onSecondaryContainer = Stage.Text2,
    secondaryContainerVariant = Color(0xFF22222C),
    onSecondaryContainerVariant = Stage.Text2,
    tertiaryContainer = Color(0xFF2A2620),
    onTertiaryContainer = Stage.Gold,
    tertiaryContainerVariant = Color(0xFF262620),
    background = Stage.Bg,
    onBackground = Stage.Text,
    onBackgroundVariant = Stage.Text2,
    surface = Stage.Bg,
    onSurface = Stage.Text,
    surfaceVariant = Color(0xFF14141C),
    onSurfaceSecondary = Stage.Text2,
    onSurfaceVariantSummary = Stage.Text2,
    onSurfaceVariantActions = Stage.Text3,
    disabledOnSurface = Stage.Text3,
    surfaceContainer = Stage.Surface,
    onSurfaceContainer = Stage.Text,
    onSurfaceContainerVariant = Stage.Text2,
    surfaceContainerHigh = Stage.SurfaceHigh,
    onSurfaceContainerHigh = Color(0xFFC9C5D6),
    surfaceContainerHighest = Color(0xFF23232F),
    onSurfaceContainerHighest = Stage.Text,
    outline = Color(0xFF2A2A36),
    dividerLine = Color(0xFF24242F),
    windowDimming = Color.Black.copy(alpha = 0.72f),
    sliderKeyPoint = Color(0x4D8A86A0),
    sliderKeyPointForeground = Stage.GoldHi,
    sliderBackground = Color(0x26FFFFFF),
)

@Composable
fun GuessSongTheme(content: @Composable () -> Unit) {
    val controller = remember {
        ThemeController(colorSchemeMode = ColorSchemeMode.Light, lightColors = StageColors)
    }
    MiuixTheme(controller = controller, content = content)
}
