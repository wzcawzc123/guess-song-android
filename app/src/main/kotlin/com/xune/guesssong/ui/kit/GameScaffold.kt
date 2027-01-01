package com.xune.guesssong.ui.kit

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import com.xune.guesssong.ui.design.rememberStageHaptics
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.R
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.stageClickable
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

/**
 * 游戏页骨架：所有二级页面共用同一套舞台。
 *
 * 与首页同源的三层背景：
 * 1. 夜幕渐变（墨蓝 → 近黑）
 * 2. 可选立绘（按屏宽整幅，底部渐隐融入夜色）
 * 3. 顶部薄荷光晕
 *
 * 内容区统一：大字标题 + 返回胶囊 + 底部操作栏。
 */
@Composable
fun GamePage(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    illustration: Int? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shell = LocalShellPadding.current
    val shellStart = shell.calculateStartPadding(androidx.compose.ui.platform.LocalLayoutDirection.current)
    val shellBottom = shell.calculateBottomPadding()
    val backdrop = rememberLayerBackdrop()

    Box(modifier.fillMaxSize()) {
        // 背景 + 滚动列表铺满全屏（含状态栏区），让卡片能滑进横向模糊带内
        val form = rememberDeviceForm()
        // 背景层 100% 铺满全屏（含左侧导航区），绝不偏移，否则左侧会露出未绘制底色并被磨砂放大成炫光
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            // 背景铺满全屏（左缘不露未绘制底色，避免左侧亮条与炫光）
            SharedStageBackdrop()
            // 滚动内容也必须在 layerBackdrop 内部，否则磨砂模糊带采不到滑动的卡片与文字！
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = shellStart),
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Spacer(Modifier.height(124.dp))
                    Column(
                        Modifier
                            .widthIn(max = form.maxContentWidth)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        content()
                        Spacer(Modifier.height(12.dp))
                    }
                    Spacer(Modifier.height(28.dp + shellBottom + if (bottomBar != null) 64.dp else 0.dp))
                }
            }
        }

        // 顶部全宽横向渐进模糊带（贯通屏幕左右、无圆角外框，含状态栏）
        FrostedBand(
            backdrop = backdrop,
            isTop = true,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                Modifier.fillMaxWidth().padding(start = shellStart),
                contentAlignment = Alignment.TopCenter,
            ) {
            Row(
                Modifier
                    .widthIn(max = rememberDeviceForm().maxContentWidth)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    BackChip(onBack)
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 1.sp,
                        color = Color.White,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = Brand.MintBright.copy(alpha = 0.85f),
                        )
                    }
                }
            }
            }
        }

        if (bottomBar != null) {
            FrostedBand(
                backdrop = backdrop,
                isTop = false,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = shellStart)
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .widthIn(max = rememberDeviceForm().maxContentWidth)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        bottomBar()
                    }
                }
            }
        }
    }
}

/** 舞台背景：夜幕 + 可选立绘 + 薄荷光晕。 */
@Composable
fun StageBackdrop(
    modifier: Modifier = Modifier,
    illustration: Int? = null,
    showGlow: Boolean = true,
) {
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xFF0C2029),
                        0.48f to Color(0xFF0A1A22),
                        1f to Color(0xFF060E14),
                    ),
                ),
        )

        if (illustration != null) {
            Image(
                painter = painterResource(illustration),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .alpha(0.85f),
            )
            // 立绘底部渐隐融入夜色
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.22f to Color.Transparent,
                            0.34f to Brand.NightMid.copy(alpha = 0.92f),
                            0.42f to Brand.NightMid,
                            1f to Brand.NightBottom,
                        ),
                    ),
            )
        }

        if (showGlow) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(400.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Brand.Mint.copy(alpha = 0.15f), Color.Transparent),
                            radius = 700f,
                        ),
                    ),
            )
        }
    }
}

/** 返回胶囊：玻璃底 + 白色箭头。 */
@Composable
fun BackChip(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0x14FFFFFF))
            .border(1.dp, Color(0x22FFFFFF), CircleShape)
            .stageClickable(scaleTo = 0.92f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            painter = painterResource(R.drawable.ic_arrow_left),
            contentDescription = "返回",
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** 分组小标题：薄荷色，字距拉开，做节奏分隔。 */
@Composable
fun GameSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = Brand.MintBright.copy(alpha = 0.9f),
        modifier = modifier.padding(top = 8.dp, start = 4.dp),
    )
}

/** 玻璃卡：暗底上的一层半透明磨砂。 */
@Composable
fun GlassPanel(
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
    Column(
        modifier = if (onClick != null) base.stageClickable(scaleTo = 0.98f, onClick = onClick) else base,
    ) {
        GlassSheen(Modifier.fillMaxWidth().height(36.dp))
        content()
    }
}

/**
 * 胶囊选项：选中为薄荷实心，未选为玻璃底。
 *
 * 这是全 App 唯一的选择项语法，所有「单选/分段」都用它。
 */
@Composable
fun GlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(Brand.MintDeep, Brand.Mint))
                } else {
                    Brush.horizontalGradient(listOf(Brand.Glass, Brand.Glass))
                },
            )
            .border(
                width = 1.dp,
                color = if (selected) Brand.MintBright.copy(alpha = 0.7f) else Brand.GlassStroke,
                shape = shape,
            )
            .stageClickable(scaleTo = 0.94f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
            color = if (selected) Color.White else Brand.WhiteDim,
            maxLines = 1,
        )
    }
}

/** 横向可滚动的胶囊组。 */
@Composable
fun GlassChipRow(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEachIndexed { index, label ->
            GlassChip(
                text = label,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
            )
        }
    }
}

/** 主 CTA：渐变胶囊 + 同色系厚底边，按压下沉（与首页主按钮同一手感）。 */
@Composable
fun StageButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 56.dp,
) {
    val haptics = rememberStageHaptics()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val edge = 4.dp
    val sink by animateDpAsState(
        targetValue = if (pressed && enabled) edge else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 700f),
        label = "stageBtnSink",
    )
    val shape = RoundedCornerShape(50)
    Box(modifier.fillMaxWidth().height(height + edge)) {
        if (enabled) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(top = edge)
                    .clip(shape)
                    .background(Color(0xFF07665A)),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = sink)
                .clip(shape)
                .background(
                    if (enabled) {
                        Brush.horizontalGradient(listOf(Brand.MintDeep, Brand.Mint, Brand.MintBright))
                    } else {
                        Brush.horizontalGradient(listOf(Color(0x14FFFFFF), Color(0x14FFFFFF)))
                    },
                )
                .stageClickable(enabled = enabled, scaleTo = 0.98f, haptic = false) {
                    haptics.submit()
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                color = if (enabled) Color(0xFF06202A) else Color(0x99FFFFFF),
            )
        }
    }
}
