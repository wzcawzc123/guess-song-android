package com.xune.guesssong.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.stageClickable

/**
 * 统一玻璃卡片容器（与首页玩法卡同款：8% 白底 + 13% 描边）。
 */
@Composable
fun GroupCard(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(Color(0x14FFFFFF))
        .border(1.dp, Color(0x22FFFFFF), shape)
    CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides Color.White,
        top.yukonga.miuix.kmp.theme.LocalContentColor provides Color.White,
    ) {
        if (onClick != null) {
            Column(
                modifier = base.stageClickable(scaleTo = 0.98f, onClick = onClick),
                content = content,
            )
        } else {
            Column(modifier = base, content = content)
        }
    }
}
