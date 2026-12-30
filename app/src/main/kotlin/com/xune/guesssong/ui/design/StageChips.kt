package com.xune.guesssong.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nightlife
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.xune.guesssong.game.Categories

/**
 * 曲库视觉标识：每类给一个专属图标与色相。
 *
 * 为什么需要：13 个曲库原来全是同一个音符图标，扫一眼分不出「粤语金曲」和「摇滚经典」，
 * 全靠读标题。给每类一个可识别的图标后，老用户会形成肌肉记忆——看到吉他形就知道是摇滚。
 *
 * 色相不做成"主题色之外的第二套彩色"，而是只用在图标上，且饱和度压到 65% 左右，
 * 保证整体仍然是「薄荷青绿 + 中性灰」的调子，不会花。
 */
data class CategoryVisual(
    val icon: ImageVector,
    val tint: Color,
)

private val VISUALS: Map<String, CategoryVisual> = mapOf(
    Categories.MIX to CategoryVisual(Icons.Rounded.Shuffle, Color(0xFF3ECFAF)),
    "huayu-classic" to CategoryVisual(Icons.Rounded.LibraryMusic, Color(0xFF5AC8FA)),
    "yueyu-classic" to CategoryVisual(Icons.Rounded.Nightlife, Color(0xFF9B8CFF)),
    "huayu-90s" to CategoryVisual(Icons.Rounded.Album, Color(0xFFFFB067)),
    "huayu-00s" to CategoryVisual(Icons.Rounded.AutoAwesome, Color(0xFFFF8FA3)),
    "huayu-80s" to CategoryVisual(Icons.Rounded.Piano, Color(0xFFD9B382)),
    "westpop-classic" to CategoryVisual(Icons.Rounded.Public, Color(0xFF6FD3E8)),
    "jpop-classic" to CategoryVisual(Icons.Rounded.Celebration, Color(0xFFFF9EC4)),
    "kpop-classic" to CategoryVisual(Icons.Rounded.LocalFireDepartment, Color(0xFFFF7A7A)),
    "rock-classic" to CategoryVisual(Icons.Rounded.Bolt, Color(0xFFE85D75)),
    "folk-classic" to CategoryVisual(Icons.Rounded.Forest, Color(0xFF7DD3A0)),
    "ost-classic" to CategoryVisual(Icons.Rounded.Movie, Color(0xFFB48CFF)),
    "huayu-hot" to CategoryVisual(Icons.Rounded.Equalizer, Color(0xFF4ADE80)),
    Categories.CUSTOM to CategoryVisual(Icons.Rounded.Favorite, Color(0xFFFFC857)),
)

private val DEFAULT_VISUAL = CategoryVisual(Icons.Rounded.MusicNote, Palette.Mint)

fun visualOf(categoryKey: String): CategoryVisual = VISUALS[categoryKey] ?: DEFAULT_VISUAL

/**
 * 曲库 chip：横向滚动的胶囊选择器。
 *
 * 替代原来的双列大卡片。好处：
 *   - 一屏能放 3~4 个，13 个曲库滑两下就到底（原来要滑三屏）
 *   - 不需要副标题，也就不会出现「邓丽君/罗大佑年…」这种截断
 *   - 图标 + 名字足够识别，不靠一行没信息量的说明
 */
@Composable
fun CategoryChip(
    categoryKey: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLight: Boolean = false,
) {
    val haptics = rememberStageHaptics()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val visual = visualOf(categoryKey)

    val bg: Brush = if (selected) {
        Brush.horizontalGradient(listOf(Lobby.MintBright, Lobby.Mint))
    } else if (onLight) {
        Brush.horizontalGradient(listOf(Color.White, Color.White))
    } else {
        Palette.surfaceBrush
    }
    val contentColor = if (selected) {
        if (onLight) Color.White else Palette.OnMint
    } else if (onLight) Lobby.Ink else Palette.TextSecondary

    Row(
        modifier = modifier
            .height(StageSize.chip)
            .clip(StageShape.pill)
            .background(bg)
            .border(
                StageBorder.hairline,
                if (selected) Color.Transparent else if (onLight) Lobby.Stroke else Palette.Stroke,
                StageShape.pill,
            )
            .clickable(
                interactionSource = source,
                indication = null,
            ) {
                haptics.select()
                onClick()
            }
            // 按下时轻微内缩，制造"被压住"的手感
            .padding(horizontal = Dimens.md + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = null,
            tint = if (selected) (if (onLight) Color.White else Palette.OnMint) else visual.tint,
            modifier = Modifier.size(StageSize.iconSm),
        )
        Spacer(Modifier.width(Dimens.xs + 2.dp))
        androidx.compose.material3.Text(
            text = label,
            style = StageType.label,
            color = contentColor,
        )
    }
}

/**
 * 玩法 / 难度的分段控件里的单个分段。
 * 与 chip 的区别：等宽排列，用底部指示条表示选中，更像"选项卡"而不是"标签"。
 */
@Composable
fun SegmentCell(
    text: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLight: Boolean = false,
) {
    val haptics = rememberStageHaptics()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()

    Box(
        modifier = modifier
            .height(if (subtitle != null) 58.dp else 44.dp)
            .clip(StageShape.md)
            .background(
                if (onLight) { if (selected) Lobby.Mint.copy(alpha = 0.16f) else Color.White }
                else { if (selected) Palette.MintSoft else Color.Transparent },
            )
            .border(
                StageBorder.hairline,
                if (onLight) { if (selected) Lobby.MintDeep else Lobby.Stroke }
                else { if (selected) Palette.Mint.copy(alpha = 0.45f) else Palette.Stroke },
                StageShape.md,
            )
            .clickable(
                interactionSource = source,
                indication = null,
            ) {
                haptics.select()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            androidx.compose.material3.Text(
                text = text,
                style = StageType.body,
                color = if (onLight) { if (selected) Lobby.MintDeep else Lobby.Ink }
                        else { if (selected) Palette.Mint else Palette.TextPrimary },
            )
            if (subtitle != null) {
                androidx.compose.material3.Text(
                    text = subtitle,
                    style = StageType.micro,
                    color = if (onLight) Lobby.Muted
                            else if (selected) Palette.Mint.copy(alpha = 0.75f) else Palette.TextTertiary,
                )
            }
        }
    }
}
