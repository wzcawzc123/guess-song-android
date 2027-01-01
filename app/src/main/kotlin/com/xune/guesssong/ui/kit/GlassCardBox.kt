package com.xune.guesssong.ui.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.glass.glass

/**
 * 液态玻璃卡片：真折射材质（`Modifier.glass`），背后必须是可采样的 backdrop。
 *
 * 用法：页面根部用 `rememberLayerBackdrop()` 建源，背景层挂 `.layerBackdrop(backdrop)`，
 * 卡片传同一个 backdrop，玻璃就会折射它背后的真实画面（壁纸/渐变/列表内容）。
 */
@Composable
fun GlassCardBox(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    corner: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = remember(corner) { GlassShape(corner) }
    Box(
        modifier = modifier.glass(backdrop = backdrop, shape = shape).padding(contentPadding),
        content = content,
    )
}
