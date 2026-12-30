package com.xune.guesssong.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable

/**
 * 主按钮：带「物理下沉」的游戏式按钮。
 *
 * 原理：按钮下面垫一块同色但更深的实心块（底边），正常状态按钮浮在上面；
 * 按下时按钮整体下移 [StageMotion.buttonEdge]，底边被"压平"，视觉上就是被按进去了。
 * Duolingo 这类产品全靠这一招做出手感，零依赖、跨设备一致。
 *
 * 对比现在的实现：原来只有 scale 0.965 的缩放，看起来像"缩了一下"，不像"按了一下"。
 */
@Composable
fun MintButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    tonal: Boolean = false,
    height: Dp = StageSize.buttonPrimary,
    shape: Shape = StageShape.md,
    trailing: (@Composable () -> Unit)? = null,
) {
    val haptics = rememberStageHaptics()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val edge = if (tonal) Color.Transparent else Palette.MintPressed

    val faceBrush: Brush = when {
        tonal -> Brush.verticalGradient(listOf(Palette.MintSoft, Palette.MintFaint))
        else -> Palette.mintButtonBrush
    }
    val textColor = when {
        tonal -> Palette.Mint
        !enabled -> Palette.OnMint.copy(alpha = 0.55f)
        else -> Palette.OnMint
    }

    Box(modifier = modifier) {
        // 底边：只在非 tonal 时显示，代表按钮的「厚度」
        if (!tonal) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .offset(y = StageMotion.buttonEdge)
                    .clip(shape)
                    .background(if (enabled) edge else Palette.Stroke)
                    .padding(horizontal = 0.dp),
            ) {}
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                // 按下时下移，正好吃掉底边厚度
                .offset(y = if (pressed && enabled && !tonal) StageMotion.buttonEdge else 0.dp)
                .clip(shape)
                .background(faceBrush)
                .then(
                    if (tonal) Modifier.border(StageBorder.hairline, Palette.Mint.copy(alpha = 0.35f), shape)
                    else Modifier,
                )
                .clickable(
                    interactionSource = source,
                    indication = null,
                    enabled = enabled && !loading,
                ) {
                    haptics.submit()
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.height(22.dp).width(22.dp),
                    color = textColor,
                    strokeWidth = 2.dp,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Text(
                        text = text,
                        style = StageType.subtitle,
                        color = textColor,
                    )
                    if (trailing != null) {
                        Spacer(Modifier.width(Dimens.sm))
                        trailing()
                    }
                }
            }
        }
    }
}

/**
 * 次按钮 / 胶囊按钮：同样有物理感，但更薄。
 * 用于「重听」「换音源」「查看全部」这类次要动作。
 */
@Composable
fun StageButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    height: Dp = StageSize.buttonSecondary,
    leading: (@Composable () -> Unit)? = null,
) {
    val haptics = rememberStageHaptics()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()

    Box(modifier = modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = if (pressed && enabled) 2.dp else 0.dp)
                .clip(StageShape.md)
                .background(
                    when {
                        active -> Palette.MintSoft
                        else -> Color.White.copy(alpha = 0.06f)
                    },
                )
                .border(
                    StageBorder.hairline,
                    if (active) Palette.Mint.copy(alpha = 0.45f) else Palette.Stroke,
                    StageShape.md,
                )
                .clickable(
                    interactionSource = source,
                    indication = null,
                    enabled = enabled,
                ) {
                    haptics.tick()
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(Dimens.sm))
                }
                androidx.compose.material3.Text(
                    text = text,
                    style = StageType.body,
                    color = when {
                        !enabled -> Palette.TextTertiary
                        active -> Palette.Mint
                        else -> Palette.TextPrimary
                    },
                )
            }
        }
    }
}
