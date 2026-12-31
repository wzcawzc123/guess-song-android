package com.xune.guesssong.ui.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 平板适配：判定当前是否是大屏设备。
 *
 * 阈值用 600dp（Android 官方对「中等/大屏」的分界）：
 * 手机竖屏约 360dp，横屏手机约 720×360 dp（短边仍是 360dp），
 * 平板无论横竖短边都在 600dp 以上，所以按 screenWidthDp 判横屏平板不会误判。
 */
@Composable
fun rememberIsTablet(): Boolean {
    val config = LocalConfiguration.current
    return config.screenWidthDp >= 600
}

/**
 * 内容限宽容器：平板上把内容收进一条最大宽度的列里并居中，
 * 两侧留白由页面自己的满宽背景层填充。
 *
 * 为什么必须在「内容列」这一层限宽，而不是给滚动容器限宽：
 * 11 个页面用的是 verticalScroll，滚动容器若仍满宽，
 * 惯性区、overscroll 边缘、滚动条位置都会贴着屏幕边，手感不对。
 *
 * 用法：
 * ```
 * Box(Modifier.fillMaxSize()) {
 *     SkyBackdrop()                       // 背景保持满宽
 *     StageContentFrame {                 // 内容限宽居中
 *         Column(Modifier.fillMaxSize().windowInsetsPadding(...)) { ... }
 *     }
 * }
 * ```
 *
 * @param maxWidth 内容最大宽度。手机竖屏（<600dp）时该约束不生效，因为屏幕本来就窄于它。
 */
@Composable
fun StageContentFrame(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 640.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = maxWidth),
            content = content,
        )
    }
}
