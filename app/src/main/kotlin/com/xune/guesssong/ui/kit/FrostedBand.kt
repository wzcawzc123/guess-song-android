package com.xune.guesssong.ui.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults

private val BandNight = Color(0xFF07151D)

/**
 * Eta 同款横向渐进模糊带：全宽直角矩形，无圆角外框。
 * 顶部用 ProgressiveBlur.Top（上实下虚），底部用 ProgressiveBlur.Bottom。
 * 模糊背景向内侧延伸 Overhang（只占绘制空间，不撑大前景高度）。
 */
@Composable
fun FrostedBand(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    isTop: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val overhangPx = with(density) { GlassTopAppBarDefaults.ProgressiveBlurOverhang.roundToPx() }
    val blurRadiusDp = GlassTopAppBarDefaults.ProgressiveBlurRadius
    val scrim = if (isTop) {
        Brush.verticalGradient(
            0f to BandNight.copy(alpha = 0.80f),
            0.38f to BandNight.copy(alpha = 0.76f),
            0.68f to BandNight.copy(alpha = 0.48f),
            0.88f to BandNight.copy(alpha = 0.14f),
            1f to Color.Transparent,
        )
    } else {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.2f to BandNight.copy(alpha = 0.12f),
            0.55f to BandNight.copy(alpha = 0.42f),
            1f to BandNight.copy(alpha = 0.62f),
        )
    }
    val bgModifier = Modifier
        .progressiveTextureBlur(
            backdrop = backdrop,
            shape = RectangleShape,
            gradient = if (isTop) ProgressiveBlur.Top else ProgressiveBlur.Bottom,
            blurRadius = 28f,
        )
        .drawWithContent {
            drawContent()
            drawRect(brush = scrim)
        }

    Layout(
        modifier = modifier,
        content = {
            Box(modifier = bgModifier)
            Box(content = content)
        },
    ) { measurables, constraints ->
        val bgMeas = measurables[0]
        val fgMeas = measurables[1]
        val fg = fgMeas.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val w = constraints.constrainWidth(fg.width)
        val h = constraints.constrainHeight(fg.height)
        val bgH = (h + overhangPx).coerceAtLeast(h)
        val bg = bgMeas.measure(Constraints.fixed(w, bgH))
        layout(w, h) {
            if (isTop) {
                bg.placeRelative(0, 0)
            } else {
                bg.placeRelative(0, h - bgH)
            }
            fg.placeRelative(0, 0)
        }
    }
}
