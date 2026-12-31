package com.xune.guesssong.ui.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.content.res.Configuration

/**
 * 平板判定：短边 ≥ 600dp 即平板（Android 官方大小屏分界）。
 * 手机竖屏约 360dp、横屏约 720×360dp，短边都是 360dp，不会误判。
 */
@Composable
fun rememberIsTablet(): Boolean {
    val c = LocalConfiguration.current
    return minOf(c.screenWidthDp, c.screenHeightDp) >= 600
}

/** 平板横屏（宽屏大屏）：如 1280×800dp、1920×1200dp */
@Composable
fun rememberTabletLandscape(): Boolean {
    val c = LocalConfiguration.current
    return rememberIsTablet() && c.screenWidthDp >= 900 && c.orientation == Configuration.ORIENTATION_LANDSCAPE
}

/**
 * 内容限宽容器：背景层保持满宽，内容列居中。
 *
 * 平板横屏放宽到 960dp（页面自己还会按需全宽分区），
 * 平板竖屏 720dp，手机不限宽（本来就没那么宽）。
 */
@Composable
fun StageContentFrame(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 640.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalConfiguration.current
    val effectiveMax = when {
        rememberTabletLandscape() -> maxOf(maxWidth, 1120.dp)
        rememberIsTablet() -> maxOf(maxWidth, 720.dp)
        else -> maxWidth
    }
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = effectiveMax),
            content = content,
        )
    }
}
