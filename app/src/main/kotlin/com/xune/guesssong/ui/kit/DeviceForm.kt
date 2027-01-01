package com.xune.guesssong.ui.kit

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 全站唯一「设备形态」判定入口。
 * 所有页面据此分流横屏双栏 / 平板竖屏 / 手机竖屏，禁止各写一套 w>h、w>=600、orientation 混用。
 */
val ShellNavStart: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp(80f)

data class DeviceForm(
    val widthDp: Int,
    val heightDp: Int,
    val isTablet: Boolean,
    val isLandscape: Boolean,
    val isLandscapeTwoPane: Boolean,
    val maxContentWidth: Dp,
    val navStartPadding: Dp,
)

@Composable
fun rememberDeviceForm(): DeviceForm {
    val c = LocalConfiguration.current
    val w = c.screenWidthDp
    val h = c.screenHeightDp
    val isTablet = minOf(w, h) >= 600
    // 横屏判定与尺寸判断解耦：短边 >= 500 的横屏（真平板横屏）才走宽双栏；
    // 若窗口宽明显大于高（如横屏/折叠屏展开比例），同样允许双栏。
    val isLandscape = w > h
    val twoPane = isLandscape && h >= 320
    val maxW: Dp = when {
        twoPane -> 1040.dp
        isTablet -> 720.dp
        else -> 640.dp
    }
    return DeviceForm(
        widthDp = w,
        heightDp = h,
        isTablet = isTablet,
        isLandscape = isLandscape,
        isLandscapeTwoPane = twoPane,
        maxContentWidth = maxW,
        navStartPadding = if (isLandscape) ShellNavStart else 0.dp,
    )
}
