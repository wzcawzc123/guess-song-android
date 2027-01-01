package com.xune.guesssong.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem

val LocalShellPadding = staticCompositionLocalOf { PaddingValues(0.dp) }

@Composable
private fun rememberIsLandscape(): Boolean {
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    return config.screenWidthDp > config.screenHeightDp
}

enum class HubTab(val label: String, val screen: Screen) {
    HOME("首页", Screen.Home),
    RANK("排行榜", Screen.Leaderboard),
    ACHIEVE("成就", Screen.Achievements),
    ME("我的", Screen.Settings),
}

@Composable
private fun HubTab.iconVector(): ImageVector = when (this) {
    HubTab.HOME -> ImageVector.vectorResource(R.drawable.ic_nav_home)
    HubTab.RANK -> ImageVector.vectorResource(R.drawable.ic_nav_ranking)
    HubTab.ACHIEVE -> ImageVector.vectorResource(R.drawable.ic_nav_trophy)
    HubTab.ME -> ImageVector.vectorResource(R.drawable.ic_nav_user)
}

/**
 * 自适应外壳（参考图形态）：
 * - 横屏：左侧居中的竖直玻璃胶囊导航栏（图标上文字下，选中胶囊高亮），
 *   没有深色侧栏面板、没有折叠按钮。
 * - 竖屏（手机 + 平板竖屏）：底部悬浮胶囊导航栏，与手机一致。
 */
@Composable
fun AppShell(
    current: Screen,
    onSelect: (Screen) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    if (!current.isHub()) {
        val zero = PaddingValues(0.dp)
        CompositionLocalProvider(LocalShellPadding provides zero) { content(zero) }
        return
    }
    val backdrop = rememberLayerBackdrop()
    val selected = HubTab.entries.indexOfFirst { it.screen == current }.coerceAtLeast(0)
    val isLand = rememberIsLandscape()

    Box(Modifier.fillMaxSize()) {
        val shellPadding = if (isLand) PaddingValues(start = ShellNavStart) else PaddingValues(bottom = 104.dp)
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            CompositionLocalProvider(LocalShellPadding provides shellPadding) {
                content(shellPadding)
            }
        }

        if (isLand) {
            VerticalCapsuleNav(
                selected = selected,
                onSelect = { onSelect(HubTab.entries[it].screen) },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp),
            )
        } else {
            val items = HubTab.entries.map { GlassNavigationItem(icon = it.iconVector(), label = it.label) }
            GlassNavigationBar(
                items = items,
                selectedIndex = selected,
                onSelect = { onSelect(HubTab.entries[it].screen) },
                backdrop = backdrop,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 28.dp),
                height = 50.dp,
                capsuleMaxWidth = 292.dp,
                material = top.yukonga.miuix.kmp.material.GlassMaterials.puredThinGlass(isDark = true),
                selectedColor = Brand.MintBright,
                unselectedColor = Color.White.copy(alpha = 0.72f),
                indicatorColor = Brand.Mint.copy(alpha = 0.42f),
                indicatorPressedColor = Brand.Mint.copy(alpha = 0.58f),
            )
        }
    }
}

/** 参考图同款：竖直胶囊玻璃栏，选中项是一颗竖向胶囊高亮。 */
@Composable
private fun VerticalCapsuleNav(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(64.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0x1AFFFFFF))
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(50))
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HubTab.entries.forEachIndexed { i, tab ->
            val isSel = i == selected
            Column(
                modifier = Modifier
                    .width(54.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSel) Brand.Mint.copy(alpha = 0.28f) else Color.Transparent,
                    )
                    .stageClickable(scaleTo = 0.92f) { onSelect(i) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = tab.iconVector(),
                    contentDescription = null,
                    tint = if (isSel) Brand.MintBright else Color(0xB3FFFFFF),
                    modifier = Modifier.size(23.dp),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = tab.label,
                    fontSize = 10.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSel) Brand.MintBright else Color(0xB3FFFFFF),
                    maxLines = 1,
                )
            }
        }
    }
}

/** 是否属于带主导航的大厅页面。 */
fun Screen.isHub(): Boolean = this in HubTab.entries.map { it.screen }
