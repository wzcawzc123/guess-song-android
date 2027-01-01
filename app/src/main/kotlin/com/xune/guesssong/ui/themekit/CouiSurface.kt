package com.xune.guesssong.ui.themekit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 主题质感开关：两套体系用同一套布局，只在「质感」上有差别。
 *
 * | | HyperOS | ColorOS |
 * |---|---|---|
 * | 圆角 | 基准值 | 更圆（+6dp） |
 * | 描边 | 1dp 细描边 | 无 |
 * | 卡片底 | surfaceContainerHigh | surfaceContainerHigh（同） |
 */
val LocalColorOsStyle: Boolean
    @Composable get() = LocalAppTheme.current.style == ThemeStyle.COLOR_OS

/** 按主题体系调整圆角：ColorOS 更圆润。 */
@Composable
fun themedCorner(base: Dp): Dp = if (LocalColorOsStyle) base + 6.dp else base

/** 按主题体系决定是否画描边。 */
@Composable
fun themedStroke(): BorderStroke? =
    if (LocalColorOsStyle) null else BorderStroke(1.dp, cardStroke())
