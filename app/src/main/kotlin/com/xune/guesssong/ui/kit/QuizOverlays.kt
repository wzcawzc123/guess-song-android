package com.xune.guesssong.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.R
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.design.Motion
import com.xune.guesssong.ui.design.rememberBreath
import com.xune.guesssong.ui.design.rememberStageHaptics
import com.xune.guesssong.ui.stageClickable
import com.xune.guesssong.ui.design.rememberVinylRotation
import com.xune.guesssong.ui.stageClickable
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

/**
 * 答题舞台的一次性浮层：开局 3-2-1 倒数、暂停、积分飘字。
 *
 * 这些浮层都不改变页面结构，只是「盖在舞台上的一层」，
 * 所以和舞台组件放在一起，保持答题页的视觉完整。
 */

// ============================================================
// 开局倒数
// ============================================================

/** 3-2-1 倒数：每跳一个数字弹一下 + 一圈扩撒光，最后一个数字金绿转暖白。 */
@Composable
fun CountdownOverlay(number: Int) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(number) {
        appear.snapTo(0f)
        appear.animateTo(1f, androidx.compose.animation.core.tween(420, easing = Motion.EaseEnter))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD90A141A)),
        contentAlignment = Alignment.Center,
    ) {
        if (number <= 0) return@Box
        val scale = 0.82f + 0.5f * appear.value
        val alpha = (1f - appear.value * 0.55f)
        Box(contentAlignment = Alignment.Center) {
            // 扩散环
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .graphicsLayer {
                        scaleX = 0.5f + appear.value * 1.1f
                        scaleY = 0.5f + appear.value * 1.1f
                        this.alpha = 1f - appear.value
                    }
                    .border(2.dp, Brand.MintBright, CircleShape),
            )
            Text(
                text = number.toString(),
                fontSize = 96.sp,
                fontWeight = FontWeight.Black,
                color = if (number == 1) Brand.GoldBright else Color.White,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha.coerceIn(0f, 1f)
                },
            )
        }
    }
}

// ============================================================
// 暂停
// ============================================================

@Composable
fun PauseOverlay(onResume: () -> Unit, onQuit: () -> Unit) {
    val haptics = rememberStageHaptics()
    val angle by rememberVinylRotation(periodMs = 16000)
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xE6070F15)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(26.dp))
                .background(Brand.Glass)
                .border(1.dp, Brand.GlassStroke, RoundedCornerShape(26.dp))
                .padding(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VinylDisc(angle = angle, size = 108.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "已暂停",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "计时已停止，唱片也停在这一秒",
                    fontSize = 11.sp,
                    color = Brand.WhiteDim,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(listOf(Brand.MintDeep, Brand.Mint, Brand.MintBright)),
                        )
                        .stageClickable(scaleTo = 0.96f) {
                            haptics.submit()
                            onResume()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("继续", color = Brand.NightTop, fontSize = 17.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Brand.GlassStroke, RoundedCornerShape(50))
                        .stageClickable(scaleTo = 0.96f) {
                            haptics.select()
                            onQuit()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("退出本局", color = Brand.WhiteDim, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================
// 积分飘字
// ============================================================

/** 答对瞬间从选项位置飘出的 +N：往上飘 + 边飘边淡出，强化「分数在涨」。 */
@Composable
fun ScoreFloat(points: Int) {
    val rise = remember { Animatable(0f) }
    LaunchedEffect(points) {
        rise.snapTo(0f)
        rise.animateTo(1f, androidx.compose.animation.core.tween(900, easing = Motion.EaseExit))
    }
    Box(
        modifier = Modifier
            .graphicsLayer {
                translationY = -70.dp.toPx() * rise.value
                alpha = (1f - rise.value * rise.value).coerceIn(0f, 1f)
                scaleX = 1f + 0.25f * (1f - rise.value)
                scaleY = 1f + 0.25f * (1f - rise.value)
            }
            .clip(RoundedCornerShape(50))
            .background(Brand.Gold.copy(alpha = 0.18f))
            .border(1.dp, Brand.Gold.copy(alpha = 0.6f), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 5.dp),
    ) {
        Text(
            text = if (points >= 0) "+$points" else "$points",
            color = Brand.GoldBright,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

// ============================================================
// 通用小组件
// ============================================================

/** 舞台进度条：薄荷渐变填充 + 暗轨 + 两侧端点圆头。 */
@Composable
fun StageProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Brand.Mint,
    height: Dp = 6.dp,
) {
    val breath by rememberBreath(periodMs = 2400, low = 0.86f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.09f)),
    ) {
        if (progress <= 0f) return@Box
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(Brand.MintDeep, color, Brand.MintBright.copy(alpha = breath)),
                    ),
                ),
        )
    }
}

/** 判定圆盘：答对薄荷勾、答错玫瑰叉，外圈脉冲一次。 */
@Composable
fun VerdictBadge(
    correct: Boolean,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier,
) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(correct) {
        appear.snapTo(0f)
        appear.animateTo(1f, Motion.pop())
    }
    val accent = if (correct) Brand.Mint else Brand.Danger
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = appear.value
                scaleY = appear.value
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.10f), Color.Transparent),
                    center = center,
                    radius = r,
                ),
                radius = r,
                center = center,
            )
            drawCircle(
                color = accent,
                radius = r * 0.72f,
                center = center,
                style = Stroke(2.dp.toPx()),
            )
        }
        Icon(
            painter = painterResource(if (correct) R.drawable.ic_tick else R.drawable.ic_cross),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(size * 0.40f),
        )
    }
}

/** 揭晓页的封面转盘：黑胶 + 中心封面（揭晓后才允许露封面，不会漏题）。 */
@Composable
fun RevealTurntable(
    coverUrl: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val angle by rememberVinylRotation(periodMs = 12000)
    val breathing by rememberBreath(periodMs = 2600, low = 0.9f)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { scaleX = breathing; scaleY = breathing }
                .background(
                    Brush.radialGradient(
                        listOf(Brand.Mint.copy(alpha = 0.18f), Color.Transparent),
                    ),
                ),
        )
        VinylDisc(angle = angle, size = size, tiltDeg = 20f, coverUrl = coverUrl.ifBlank { null })
    }
}

/** 揭晓页底部行动条：下一题（主）/ 收藏（次）。 */
@Composable
fun NextActionBar(
    primaryText: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryText: String? = null,
    secondarySelected: Boolean = false,
    onSecondary: (() -> Unit)? = null,
) {
    val haptics = rememberStageHaptics()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onSecondary != null && secondaryText != null) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (secondarySelected) Brand.Gold.copy(alpha = 0.14f) else Color(0x12FFFFFF))
                    .stageClickable(scaleTo = 0.92f) {
                        haptics.select()
                        onSecondary()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_heart),
                    contentDescription = secondaryText,
                    tint = if (secondarySelected) Brand.Gold else Color(0xCCFFFFFF),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        LineActionButton(text = primaryText, onClick = onPrimary, fontSize = 21)
    }
}

/**
 * 极简统计块（母版「字与线」语言）：数字在上、细线居中、标签在下，无外框。
 */
@Composable
fun StatLine(
    label: String,
    value: String,
    valueColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = value,
            color = valueColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        Box(Modifier.fillMaxWidth(0.6f).height(1.dp).background(Color(0x1FFFFFFF)))
        Text(text = label, color = Brand.WhiteDim, fontSize = 11.sp, maxLines = 1)
    }
}

/**
 * 文字 + 两侧细线的轻量主入口（与首页 TextStartAction 同一语言），替代厚重胶囊。
 */
@Composable
fun LineActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: Int = 20,
) {
    val haptics = rememberStageHaptics()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .stageClickable(scaleTo = 0.955f, haptic = false) {
                haptics.submit()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .width(38.dp)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, Brand.Mint.copy(alpha = 0.85f)))),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            color = Color.White,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 2.sp,
            maxLines = 1,
        )
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .width(38.dp)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Brand.Mint.copy(alpha = 0.85f), Color.Transparent))),
        )
    }
}

/** 歌词卡拉 OK：当前行高亮，上下行压暗。 */
@Composable
fun LyricLines(
    lines: List<com.xune.guesssong.data.LyricLine>,
    currentMs: Long,
    modifier: Modifier = Modifier,
    highlightAll: Boolean = false,
) {
    val idx = lines.indexOfLast { it.ms <= currentMs }.coerceAtLeast(0)
    val start = (idx - 1).coerceAtLeast(0)
    val window = lines.drop(start).take(3)
    // 三行槽位固定写满（不足 3 行用空行补齐），行距紧凑、容器自适应高度，任何窗口比例都不裁切歌词
    Column(
        modifier = modifier.fillMaxWidth().heightIn(min = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        repeat(3) { slot ->
            val item = window.getOrNull(slot)
            if (item == null) {
                Text(text = " ", fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            } else {
                val live = highlightAll || (start + slot) == idx
                Text(
                    text = item.text.ifBlank { " " },
                    color = if (live) Brand.MintBright else Color(0x73FFFFFF),
                    fontSize = if (live) 17.sp else 13.sp,
                    fontWeight = if (live) FontWeight.Medium else FontWeight.Normal,
                    letterSpacing = 1.sp,
                    lineHeight = if (live) 24.sp else 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** 结算页头图的光晕装饰。 */
@Composable
fun HaloDisc(size: Dp, modifier: Modifier = Modifier) {
    val breathing by rememberBreath(periodMs = 3000, low = 0.88f)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { scaleX = breathing; scaleY = breathing }
                .background(
                    Brush.radialGradient(listOf(Brand.Mint.copy(alpha = 0.2f), Color.Transparent)),
                ),
        )
    }
}
