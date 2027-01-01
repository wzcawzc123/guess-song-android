package com.xune.guesssong.ui.themekit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 双主题组件适配层。
 *
 * 由当前 ThemeStyle 决定用哪个库的组件：
 * - HyperOS（液态玻璃）→ Miuix 原生组件
 * - ColorOS（凝光）→ COUI-Kit 组件（带跟手弹性与轮廓光）
 *
 * 页面只写 FlexibleXxx，不关心底层。
 */
@Composable
fun FlexibleSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 两套主题用同一套控件骨架（尺寸、圆角、间距完全一致），
    // 只有配色随主题走，避免切换时布局跳动。
    MiuixSegmented(options, selectedIndex, onSelect, modifier)
}

/** Miuix 风格分段控件：浅槽 + 实心主色选中块。 */
@Composable
private fun MiuixSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainerHighest, RoundedCornerShape(14.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        color = if (selected) scheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(11.dp),
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) scheme.onPrimary else scheme.onSurfaceSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
