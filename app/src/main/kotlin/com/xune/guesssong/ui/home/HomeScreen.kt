package com.xune.guesssong.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.ui.CoverLoader
import com.xune.guesssong.data.GameStats
import com.xune.guesssong.ui.PrepStage
import com.xune.guesssong.ui.ToastHost
import com.xune.guesssong.ui.design.Brand
import com.xune.guesssong.ui.design.FloatingParticles
import com.xune.guesssong.ui.design.LiveWaveform
import com.xune.guesssong.ui.design.Motion
import com.xune.guesssong.ui.design.rememberStageHaptics
import com.xune.guesssong.ui.design.rememberVinylRotation
import com.xune.guesssong.ui.kit.VinylDisc
import com.xune.guesssong.ui.stageClickable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

/**
 * 首页 · Cytus 启发的「舞台底景」方案。
 *
 * 和「玻璃卡片堆叠」最大的区别：**把卡片框拿掉，让字和图形直接浮在画面上**。
 * - 底景：一首真实曲目的封面放大 + 系统模糊 + 压暗，整屏是一幅图而不是一块空颜色
 * - 字：大号薄字 + 拉开字距（Cytus II 标题的那种「细而自信」），不靠加粗撑气势
 * - 入口：「开始挑战」用文字 + 两侧渐变细线表达（文字即按钮）
 * - 玩法：每日 / 闯关 / 无尽 横向一排纯文字 + 小图标，竖细线分隔，没有卡框
 * - 等级：左上角一小行细字 + 2dp 细进度线，不占一张大卡
 */
@Composable
fun HomeScreen(vm: GameViewModel, contentPadding: PaddingValues = PaddingValues()) {
    LaunchedEffect(Unit) { vm.refreshHome() }
    val state by vm.gameState.collectAsState()
    val stats = state.stats
    val landscape = LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE

    // 封面：优先用收藏/错题本里最近一首的封面；没有就不放图（纯夜色）
    val coverUrl = com.xune.guesssong.ui.kit.cachedStageCoverUrl().ifBlank {
        state.favorites.lastOrNull()?.song?.coverUrl ?: state.wrongBook.lastOrNull()?.song?.coverUrl ?: ""
    }
    val cover by produceState<ImageBitmap?>(initialValue = null, coverUrl) {
        if (coverUrl.isBlank()) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching { CoverLoader.load(coverUrl)?.asImageBitmap() }.getOrNull()
        }
    }

    val enter = androidx.compose.runtime.remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(620, easing = Motion.EaseEnter)) }

    Box(Modifier.fillMaxSize()) {
        StageBackdrop(cover = null)

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = enter.value
                    translationY = (1f - enter.value) * 24.dp.toPx()
                },
        ) {
            if (landscape) LandscapeHome(vm, stats, contentPadding)
            else if (isTabletPortrait()) TabletPortraitHome(vm, stats, contentPadding)
            else PortraitHome(vm, stats, contentPadding)
        }

        ToastHost(vm.toastMessage) { vm.consumeToast() }
    }
    if (vm.preparing) PrepStage(vm.prepText)
}

@Composable
private fun StageBackdrop(cover: ImageBitmap?) {
    com.xune.guesssong.ui.kit.SharedStageBackdrop(cover = null)
}

/** 竖屏：非对称留白，主视觉居中偏上，入口靠文字层级排布。 */
@Composable
private fun PortraitHome(
    vm: GameViewModel,
    stats: GameStats,
    contentPadding: PaddingValues,
) {
    Box(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(contentPadding),
    ) {
        // 左上角：最小一行的等级信息（不再是大卡）
        Box(Modifier.align(Alignment.TopStart).padding(start = 24.dp, top = 14.dp)) {
            MiniLevel(stats = stats)
        }

        // 主角：大黑胶（唯一强视觉）+ 上方文字标识
        Column(
            modifier = Modifier.align(Alignment.Center).padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TitleBlock()
            Spacer(Modifier.height(44.dp))
            VinylStageArt(size = 236.dp)
            Spacer(Modifier.height(16.dp))
            LiveWaveform(
                modifier = Modifier.width(170.dp).height(12.dp),
                bars = 26,
                active = true,
                color = Brand.Mint.copy(alpha = 0.5f),
                peakColor = Brand.MintBright.copy(alpha = 0.75f),
                periodMs = 3600,
            )
            Spacer(Modifier.height(30.dp))
            // 「开始挑战」：文字 + 两侧渐变细线（文字即按钮）
            TextStartAction { vm.navigate(Screen.Setup) }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "20 首随机歌曲 · 答对得分",
                fontSize = 11.sp,
                color = Color(0x80FFFFFF),
                letterSpacing = 0.5.sp,
            )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "局域网双机对战",
                    fontSize = 12.sp,
                    color = Brand.MintBright.copy(alpha = 0.88f),
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .stageClickable(scaleTo = 0.95f) { vm.navigate(Screen.Battle) }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )

        }

        // 底部：三种玩法入口（无卡框，竖细线分隔）
        ModeStrip(
            vm = vm,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 26.dp, end = 26.dp, bottom = 18.dp),
        )
    }
}

@Composable
private fun LandscapeHome(
    vm: GameViewModel,
    stats: GameStats,
    contentPadding: PaddingValues,
) {
    val hDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    val discSize = (hDp * 0.50f).dp.coerceIn(180.dp, 280.dp)

    Box(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(contentPadding),
    ) {
        // 左上：等级（避开左侧 80dp 竖导航区）
        Box(Modifier.align(Alignment.TopStart).padding(start = 32.dp, top = 18.dp)) {
            MiniLevel(stats)
        }

        // 两栏：左黑胶、右文字与入口（右栏内部全部中轴对齐，标题「弦音」严格居中）
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.84f)
                .widthIn(max = 980.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(56.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VinylStageArt(size = discSize)
                Spacer(Modifier.height(14.dp))
                LiveWaveform(
                    modifier = Modifier.width(discSize * 0.62f).height(14.dp),
                    bars = 26,
                    active = true,
                    color = Brand.Mint.copy(alpha = 0.5f),
                    peakColor = Brand.MintBright.copy(alpha = 0.75f),
                    periodMs = 3600,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "弦音",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                    letterSpacing = 8.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.offset(x = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "听旋律 · 猜歌名 · 挑战你的耳朵",
                    fontSize = 12.sp,
                    color = Brand.MintBright.copy(alpha = 0.75f),
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(28.dp))
                TextStartAction { vm.navigate(Screen.Setup) }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "20 首随机歌曲 · 答对得分",
                    fontSize = 11.sp,
                    color = Color(0x80FFFFFF),
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                    Text(
                        text = "局域网双机对战",
                        fontSize = 12.sp,
                        color = Brand.MintBright.copy(alpha = 0.88f),
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .stageClickable(scaleTo = 0.95f) { vm.navigate(Screen.Battle) }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )

                Spacer(Modifier.height(20.dp))
                ModeStrip(
                    vm = vm,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
    }
}

/** 文字块：主标题用「细而自信」的字重 + 拉开字距。 */
@Composable
private fun TitleBlock() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "弦音",
            fontSize = 34.sp,
            fontWeight = FontWeight.Light,
            color = Color.White,
            letterSpacing = 8.sp,
            modifier = Modifier.offset(x = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "听旋律 · 猜歌名 · 挑战你的耳朵",
            fontSize = 11.sp,
            color = Brand.MintBright.copy(alpha = 0.70f),
            letterSpacing = 2.sp,
        )
    }
}

/** 文字即按钮：中央文字 + 两侧渐变细线。 */
@Composable
private fun TextStartAction(onClick: () -> Unit) {
    val haptics = rememberStageHaptics()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
            .stageClickable(scaleTo = 0.955f, haptic = false) {
                haptics.submit()
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Box(
            Modifier
                .width(44.dp)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(listOf(Color.Transparent, Brand.Mint.copy(alpha = 0.85f))),
                ),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = "开始挑战",
            fontSize = 21.sp,
            fontWeight = FontWeight.Normal,
            color = Color.White,
            letterSpacing = 3.sp,
        )
        Spacer(Modifier.width(14.dp))
        Box(
            Modifier
                .width(44.dp)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(listOf(Brand.Mint.copy(alpha = 0.85f), Color.Transparent)),
                ),
        )
    }
}

/** 三种玩法：一排纯文字 + 小图标，竖细线分隔，无卡框。 */
@Composable
private fun ModeStrip(vm: GameViewModel, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeLink("每日挑战", R.drawable.ic_calendar) { vm.startDaily() }
        VerticalRule()
        ModeLink("闯关模式", R.drawable.ic_trophy) { vm.navigate(Screen.Setup) }
        VerticalRule()
        ModeLink("无尽模式", R.drawable.ic_infinity) { vm.startEndless() }
    }
}

@Composable
private fun ModeLink(text: String, iconRes: Int, onClick: () -> Unit) {
    val haptics = rememberStageHaptics()
    Column(
        modifier = Modifier
            .stageClickable(scaleTo = 0.93f) {
                haptics.select()
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Brand.MintBright.copy(alpha = 0.86f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xD9FFFFFF),
            letterSpacing = 1.sp,
        )
    }
}

@Composable
private fun VerticalRule() {
    Box(Modifier.width(1.dp).height(34.dp).background(Color(0x1FFFFFFF)))
}

/** 左上角最小一行等级信息：不再占一张大卡。 */
@Composable
private fun MiniLevel(stats: GameStats) {
    val progress = Scoring.levelProgress(stats.totalScore).coerceIn(0f, 1f)
    Column(modifier = Modifier.width(112.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Lv.${Scoring.levelNumber(stats.totalScore)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Brand.Mint,
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "${stats.totalScore}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xCCFFFFFF),
            )
            Text(
                text = " 分",
                fontSize = 10.sp,
                color = Color(0x80FFFFFF),
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                .background(Color(0x1FFFFFFF)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .height(2.dp)
                    .background(Brand.Mint),
            )
        }
    }
}


/** 主视觉唱片机：斜躺 20° 的黑胶 + 外圈细光晕环 + 干净唱臂（右上斜搭，不占大面积）。 */
@Composable
private fun VinylStageArt(size: androidx.compose.ui.unit.Dp) {
    val angle by rememberVinylRotation(periodMs = 11000)
    Box(
        modifier = Modifier.size(width = size * 1.24f, height = size * 1.12f),
        contentAlignment = Alignment.Center,
    ) {
        // 斜躺的黑胶
        VinylDisc(angle = angle, size = size, tiltDeg = 20f)

        // 唱臂：S 形弯管 + 楔形唱头壳 + 唱针 + 后端配重（真唱臂结构）
        Canvas(
            Modifier.size(size * 1.18f).align(Alignment.Center),
        ) {
            val w = this.size.width
            val pivot = Offset(w * 0.92f, w * 0.17f)
            val back = Offset(w * 0.955f, w * 0.115f)
            val c1 = Offset(w * 0.83f, w * 0.39f)
            val c2 = Offset(w * 0.75f, w * 0.41f)
            val tip = Offset(w * 0.725f, w * 0.505f)

            // 配重坨
            drawLine(Color(0xFF4A6571), pivot, back, w * 0.030f, cap = StrokeCap.Round)

            val sPath = Path().apply {
                moveTo(pivot.x, pivot.y)
                cubicTo(c1.x, c1.y, c2.x, c2.y, tip.x, tip.y)
            }
            val brush = Brush.linearGradient(
                listOf(Color(0xFF8BA6B2), Color(0xFF57737F), Color(0xFF7C9AA6)),
                start = pivot, end = tip,
            )
            drawPath(sPath, Color(0xFF213842), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            drawPath(sPath, brush, style = Stroke(3.2.dp.toPx(), cap = StrokeCap.Round))

            // 楔形唱头壳
            val dir = Offset(tip.x - c2.x, tip.y - c2.y)
            val len = kotlin.math.sqrt(dir.x * dir.x + dir.y * dir.y).coerceAtLeast(1f)
            val ux = dir.x / len
            val uy = dir.y / len
            val pxv = -uy
            val pyv = ux
            val bodyLen = w * 0.075f
            val wBack = w * 0.017f
            val wFront = w * 0.010f
            val hs = Path().apply {
                moveTo(tip.x + pxv * wBack, tip.y + pyv * wBack)
                lineTo(tip.x + ux * bodyLen + pxv * wFront, tip.y + uy * bodyLen + pyv * wFront)
                lineTo(tip.x + ux * bodyLen - pxv * wFront, tip.y + uy * bodyLen - pyv * wFront)
                lineTo(tip.x - pxv * wBack, tip.y - pyv * wBack)
                close()
            }
            drawPath(hs, Brush.linearGradient(listOf(Color(0xFF9BB6C2), Color(0xFF5C7A87))))

            // 唱针尖
            val needleStart = Offset(tip.x + ux * bodyLen * 0.7f, tip.y + uy * bodyLen * 0.7f)
            drawLine(
                Color(0xFFBFE6E0),
                needleStart,
                Offset(needleStart.x + ux * w * 0.012f, needleStart.y + w * 0.022f),
                w * 0.0045f,
                cap = StrokeCap.Round,
            )

            // 枢轴盖（盖在管子上端，像金属轴承）
            drawCircle(Color(0xFF14272F), w * 0.034f, pivot)
            drawCircle(Color(0xFF6F909C), w * 0.034f, pivot, style = Stroke(1.2.dp.toPx()))
            drawCircle(Color(0xFF8BA6B2), w * 0.012f, pivot)
        }
    }
}

/** 竖屏且短边 ≥ 600dp 视为平板竖屏。 */
@Composable
private fun isTabletPortrait(): Boolean {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    return minOf(cfg.screenWidthDp, cfg.screenHeightDp) >= 600
}

/** 平板竖屏专用布局：纵向弹性三段节奏，避免上半空、下半挤。 */
@Composable
private fun TabletPortraitHome(
    vm: GameViewModel,
    stats: GameStats,
    contentPadding: PaddingValues,
) {
    val hDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    val discSize = (hDp * 0.24f).dp.coerceIn(260.dp, 310.dp)

    Box(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 上段：等级 + 标题（独立靠上，留白充足）
            Spacer(Modifier.height(18.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                MiniLevel(stats)
            }
            Spacer(Modifier.height(42.dp))
            TitleBlock()
            Spacer(Modifier.height(20.dp))

            // 中段：大黑胶与声波，弹性居中（弹性权重吸收多余高度）
            Column(
                modifier = Modifier.weight(1.2f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VinylStageArt(size = discSize)
                Spacer(Modifier.height(14.dp))
                LiveWaveform(
                    modifier = Modifier.width(discSize * 0.66f).height(14.dp),
                    bars = 30,
                    active = true,
                    color = Brand.Mint.copy(alpha = 0.5f),
                    peakColor = Brand.MintBright.copy(alpha = 0.75f),
                    periodMs = 3600,
                )
            }

            // 下段：开始挑战 + 说明 + 玩法，与底栏拉开距离
            Column(
                modifier = Modifier.weight(0.85f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TextStartAction { vm.navigate(Screen.Setup) }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "20 首随机歌曲 · 答对得分",
                    fontSize = 12.sp,
                    color = Color(0x80FFFFFF),
                    letterSpacing = 1.sp,
                )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "局域网双机对战",
                        fontSize = 12.sp,
                        color = Brand.MintBright.copy(alpha = 0.88f),
                        letterSpacing = 2.sp,
                        modifier = Modifier
                            .stageClickable(scaleTo = 0.95f) { vm.navigate(Screen.Battle) }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                Spacer(Modifier.height(36.dp))
                ModeStrip(
                    vm = vm,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}
