package com.xune.guesssong.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.ui.design.Lobby

/**
 * 玩法入口卡片（效果图 2×2 网格单格）。
 * 效果图：白底圆角卡 + 左上角手绘位图图标（素材 03_icons），下面标题/副标题两行。
 */
@Composable
fun LobbyModeTile(
    mode: LobbyMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color.White, Lobby.Card)))
            .border(1.dp, Lobby.Stroke, RoundedCornerShape(22.dp))
            .stageClickable(scaleTo = 0.97f) { onClick() }
            .padding(horizontal = 12.dp, vertical = 13.dp),
    ) {
        Image(
            painter = painterResource(mode.iconRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(38.dp),
        )
        Spacer(Modifier.size(9.dp))
        Text(
            mode.title,
            color = Lobby.Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        Spacer(Modifier.size(2.dp))
        Text(
            mode.subtitle,
            color = Lobby.Muted,
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}

/**
 * 底部导航条：首页 / 排行榜 / 成就 / 我的。
 * 效果图：白底，选中项图标点亮、文字加粗。
 */
@Composable
fun LobbyBottomBar(
    current: LobbyTab,
    onSelect: (LobbyTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LobbyTab.entries.forEach { tab ->
            val selected = tab == current
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .stageClickable(scaleTo = 0.97f) { onSelect(tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(tab.iconRes),
                    contentDescription = tab.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { alpha = if (selected) 1f else 0.42f },
                )
                Spacer(Modifier.size(3.dp))
                Text(
                    tab.label,
                    color = if (selected) Lobby.MintDeep else Lobby.Faint,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                )
            }
        }
    }
}
