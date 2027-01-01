package com.xune.guesssong.ui.themekit

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 开关（系统风格）：胶囊滑轨 + 白色滑块。
 *
 * 按下时滑块横向轻微拉伸（液体被挤压的错觉），位移用弹性曲线。
 */
@Composable
fun LiquidSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MiuixTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val reduce = com.xune.guesssong.ui.LocalReduceMotion.current
    // 减少动态效果：位移与缩放归零，只保留颜色过渡
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (reduce) tween(0) else spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "switchTravel",
    )
    val stretch by animateFloatAsState(
        targetValue = if (pressed && !reduce) 1.12f else 1f,
        animationSpec = if (reduce) tween(0) else spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "switchStretch",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) scheme.primary else scheme.surfaceContainerHighest,
        label = "switchTrack",
    )

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .background(trackColor, RoundedCornerShape(16.dp))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interaction,
                indication = null,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .graphicsLayer {
                    val travel = 52.dp.toPx() - 24.dp.toPx() - 4.dp.toPx() * 2
                    translationX = 4.dp.toPx() + travel * progress
                    scaleX = stretch
                    alpha = if (enabled) 1f else 0.5f
                }
                .background(Color.White, CircleShape),
        )
    }
}

/** 带开关的设置行。 */
@Composable
fun LiquidSwitchRow(
    title: String,
    summary: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            androidx.compose.material3.Text(title, fontSize = 16.sp, color = scheme.onSurface)
            if (summary != null) {
                androidx.compose.material3.Text(summary, fontSize = 12.sp, color = scheme.onSurfaceSecondary)
            }
        }
        LiquidSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
