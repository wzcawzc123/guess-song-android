package com.xune.guesssong.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.data.Combo
import com.xune.guesssong.data.PersistedGame
import com.xune.guesssong.game.Categories
import com.xune.guesssong.ui.design.ChevronGlyph
import com.xune.guesssong.ui.design.Dimens
import com.xune.guesssong.ui.design.GlassCircleButton
import com.xune.guesssong.ui.design.GlassPanel
import com.xune.guesssong.ui.design.Gloss
import com.xune.guesssong.ui.design.GlossPillButton
import com.xune.guesssong.ui.design.Lobby
import com.xune.guesssong.ui.design.Palette
import com.xune.guesssong.ui.design.WhiteCard
import com.xune.guesssong.ui.design.rememberStageHaptics
import com.xune.guesssong.ui.design.StageContentFrame
import com.xune.guesssong.ui.design.rememberIsTablet
import com.xune.guesssong.ui.design.rememberTabletLandscape
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Cycle
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.utils.overScrollVertical
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// ============================================================
// 大厅（对照 01_screens/screen_16_home_v4）
// ============================================================

@Composable
private fun SkyBackdrop(overlay: Brush? = null) {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_04_sky_city_v2),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (overlay != null) Box(Modifier.fillMaxSize().background(overlay))
    }
}

@Composable
fun HomeScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    var showReset by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.refreshHome() }

    Box(Modifier.fillMaxSize()) {
        SkyBackdrop()
        val enter = remember { Animatable(0f) }
        LaunchedEffect(Unit) { enter.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
        val enterOffset = with(androidx.compose.ui.platform.LocalDensity.current) { 18.dp.toPx() }
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * enterOffset },
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .overScrollVertical(),
            ) {
                // 平板横屏：大立绘移到左侧成独立一列，内容列占右侧（否则内容挤中间、两边空）
                val wideTablet = rememberTabletLandscape()
                val heroBox: @Composable () -> Unit = {
                Box(Modifier.fillMaxWidth().height(if (wideTablet) 520.dp else 250.dp)) {
                    Image(
                        painter = painterResource(R.drawable.character_06_main_girl_eyes_closed_transparent),
                        contentDescription = "音乐向导",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.TopEnd,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .fillMaxWidth(if (wideTablet) 1f else 0.78f)
                            .height(if (wideTablet) 620.dp else 336.dp)
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0f to Color.Black,
                                        (if (wideTablet) 0.15f else 0.60f) to Color.Black,
                                        1f to Color.Transparent,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                    )
                    Image(
                        painter = painterResource(R.drawable.logo_01_music_quiz_main),
                        contentDescription = "听歌猜歌名",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 14.dp)
                            .width(162.dp),
                    )
                    // 右上角：重置已出过的歌曲（设置入口在底部「个人中心」里，不重复）
                    GlassCircleButton(
                        size = 42.dp,
                        background = Color(0x8CFFFFFF),
                        borderColor = Color(0xCCFFFFFF),
                        onClick = { showReset = true },
                        modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = 12.dp),
                    ) {
                        // 这批 icon 本身自带浅色圆形底，tint 会把整块涂成实心深色圆点，所以不 tint
                        Image(
                            painter = painterResource(R.drawable.icon_12_refresh),
                            contentDescription = "重置已出歌曲",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                }
                val contentBlock: @Composable () -> Unit = {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    StartHeroCard { vm.navigate(Screen.Setup) }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        LobbyMode.entries.take(3).forEach { mode ->
                            HomeModeCard(
                                mode = mode,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    when (mode) {
                                        LobbyMode.DAILY -> vm.startDaily()
                                        LobbyMode.CAMPAIGN -> vm.navigate(Screen.Setup)
                                        LobbyMode.ENDLESS -> vm.startEndless()
                                        LobbyMode.PRACTICE -> vm.navigate(Screen.Setup)
                                    }
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("更多玩法", color = Color(0xFF0B4A55), fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MoreTile("排行榜", R.drawable.icon_05_trophy, Modifier.weight(1f)) { vm.navigate(Screen.Leaderboard) }
                        MoreTile("成就", R.drawable.icon_13_crown, Modifier.weight(1f)) { vm.navigate(Screen.Achievements) }
                        MoreTile("错题本", R.drawable.icon_10_list, Modifier.weight(1f)) { vm.navigate(Screen.Lists) }
                        MoreTile("个人中心", R.drawable.icon_04_settings, Modifier.weight(1f)) { vm.navigate(Screen.Settings) }
                    }
                    Spacer(Modifier.height(4.dp))
                    if (!rememberTabletLandscape())
                    Box(Modifier.fillMaxWidth().height(128.dp), contentAlignment = Alignment.BottomCenter) {
                        Image(
                            painter = painterResource(R.drawable.character_10_chibi_cheer_sticks_transparent),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(156.dp),
                        )
                    }
                }
                }
                if (wideTablet) {
                    // 平板横屏：左 38% 大立绘 + Logo，右 62% 全功能卡片区，铺满整屏不浪费两侧
                    Row(
                        modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(0.85f).fillMaxHeight()) { heroBox() }
                        Box(Modifier.weight(1.35f).fillMaxHeight(), contentAlignment = Alignment.Center) { contentBlock() }
                    }
                } else {
                    heroBox()
                    contentBlock()
                }
            }
        }
        if (showReset) {
            ConfirmDialog(
                title = "重置已出歌曲？",
                message = "已经出现过的 ${state.seen.size} 首歌会重新进入题池，分数与战绩保留。",
                confirmText = "重置",
                danger = true,
                onConfirm = {
                    vm.resetSeen()
                    showReset = false
                },
                onDismiss = { showReset = false },
            )
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
        if (vm.preparing) PrepOverlay(vm.prepText)
    }
}

@Composable
private fun StartHeroCard(onClick: () -> Unit) {
    val haptics = rememberStageHaptics()
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .shadow(10.dp, shape, clip = false, ambientColor = Color(0x44105E6E), spotColor = Color(0x44105E6E))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE8EEFBF8))), shape)
            .border(1.5.dp, Color.White, shape)
            .stageClickable(scaleTo = 0.98f) { haptics.submit(); onClick() }
            .padding(start = 10.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val heroSpin = rememberInfiniteTransition(label = "heroSpin")
        val heroAngle by heroSpin.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
            label = "heroAngle",
        )
        Image(
            painter = painterResource(R.drawable.element_05_vinyl_record_big),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(86.dp).graphicsLayer { rotationZ = heroAngle },
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text("开始挑战", color = Color(0xFF0B4450), fontSize = 24.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(2.dp))
            Text("开启你的音乐之旅", color = Color(0xFF4E8089), fontSize = 12.sp)
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF7DEFDA), Color(0xFF20B69E))))
                .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            ChevronGlyph(color = Color.White, modifier = Modifier.size(18.dp), pointLeft = false)
        }
    }
}

@Composable
private fun HomeModeCard(mode: LobbyMode, modifier: Modifier = Modifier, onClick: () -> Unit) {
    WhiteCard(
        modifier = modifier.height(102.dp),
        radius = 22,
        padding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        onClick = onClick,
    ) {
        Image(
            painter = painterResource(mode.iconRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(34.dp),
        )
        Spacer(Modifier.height(5.dp))
        Text(mode.title, color = Gloss.Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Spacer(Modifier.height(1.dp))
        Text(mode.subtitle, color = Gloss.InkSoft, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun MoreTile(label: String, iconRes: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    WhiteCard(
        modifier = modifier.height(82.dp),
        radius = 20,
        padding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
        onClick = onClick,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(label, color = Gloss.Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

// ============================================================
// 选择模式（对照 01_screens/screen_17_mode_select_v2）
// ============================================================

@Composable
fun SetupScreen(vm: GameViewModel) {
    var picker by remember { mutableStateOf(false) }
    // 分类弹层开着时，返回键只关弹层，不要连带退回上一级页面
    BackHandler(enabled = picker) { picker = false }
    Box(Modifier.fillMaxSize()) {
        SkyBackdrop()
        val tabletWide = rememberTabletLandscape()
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = if (tabletWide) 56.dp else 0.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(
                    size = 40.dp,
                    background = Color(0xE6FFFFFF),
                    borderColor = Color.White,
                    onClick = { vm.goBack() },
                ) {
                    ChevronGlyph(color = Color(0xFF0E5562), modifier = Modifier.size(18.dp), pointLeft = true)
                }
                Text(
                    "选择模式",
                    color = Color(0xFF0B4450),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                GlassCircleButton(
                    size = 40.dp,
                    background = Color(0xE6FFFFFF),
                    borderColor = Color.White,
                    onClick = { vm.goBack() },
                ) {
                    Image(painter = painterResource(R.drawable.icon_01_home), contentDescription = "回首页", modifier = Modifier.size(22.dp))
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .overScrollVertical()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SetupBanner()
                SectionLabel("选择玩法")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GameMode.entries.forEach { m ->
                        ModeChoiceCard(m, selected = vm.gameMode == m, modifier = Modifier.weight(1f)) {
                            vm.selectGameMode(m)
                        }
                    }
                }
                SectionLabel("难度选择")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Difficulty.entries.forEach { d ->
                        DifficultyChoiceCard(d, selected = vm.difficulty == d, modifier = Modifier.weight(1f)) {
                            vm.selectDifficulty(d)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("选择曲库", color = Color(0xFF0B4450), fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                    CategoryPill(vm) { picker = true }
                }
                if (vm.selectedCategory == Categories.CUSTOM) {
                    CustomSection(vm)
                }
                Spacer(Modifier.height(2.dp))
            }

            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                vm.startError?.let { err ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFFE8E9))
                            .border(1.dp, Color(0xFFF3B7BC), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(err, color = Color(0xFFB64250), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        TextButton(text = "重试", onClick = { vm.clearStartError(); vm.startRun() })
                    }
                }
                GlossPillButton(
                    text = if (vm.preparing) "正在备题…" else "开始挑战",
                    onClick = { vm.startRun() },
                    enabled = !vm.preparing,
                    height = 58.dp,
                    textSize = 21.sp,
                    trailing = {
                        Spacer(Modifier.width(8.dp))
                        Image(
                            painter = painterResource(R.drawable.icon_02_play),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
        if (vm.preparing) PrepOverlay(vm.prepText)
    }
    if (picker) {
        CategoryDialog(vm) { picker = false }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Color(0xFF0B4450), fontSize = 19.sp, fontWeight = FontWeight.Black)
}

@Composable
private fun SetupBanner() {
    // 平板适配：原来唱片是绝对定位在卡片左端、靠 padding(start = 66/76.dp) 给文字让位，
    // 宽度一变唱片和文字就脱节。改成 Row 让唱片参与布局，宽窄屏都不会错位。
    Box(Modifier.fillMaxWidth().height(130.dp)) {
        Box(
            modifier = Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .height(104.dp)
                .shadow(6.dp, RoundedCornerShape(24.dp), clip = false, ambientColor = Color(0x33126676), spotColor = Color(0x33126676))
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xD9FFFFFF), Color(0xA6FFFFFF))), RoundedCornerShape(24.dp))
                .border(1.5.dp, Color.White, RoundedCornerShape(24.dp)),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 8.dp, top = 10.dp, end = 44.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.element_05_vinyl_record_big),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(84.dp)
                        .graphicsLayer { rotationZ = -10f },
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("听歌猜歌名", color = Color(0xFF0B4450), fontSize = 23.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(1.dp))
                    Text("挑战你的音乐记忆", color = Color(0xFF4D7E88), fontSize = 13.sp)
                    Spacer(Modifier.height(3.dp))
                    Text("选好玩法与难度，开始你的音乐之旅", color = Color(0xFF6C949C), fontSize = 10.sp)
                }
            }
            Image(
                painter = painterResource(R.drawable.element_08_music_note_teal),
                contentDescription = null,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 8.dp).size(24.dp),
            )
        }
    }
}

@Composable
private fun ModeChoiceCard(mode: GameMode, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val haptics = rememberStageHaptics()
    Column(
        modifier = modifier
            .height(106.dp)
            .shadow(if (selected) 8.dp else 4.dp, shape, clip = false, ambientColor = Color(0x33126676), spotColor = Color(0x33126676))
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(listOf(Color(0xF2E7FEF9), Color(0xE6FFFFFF)))
                else Brush.verticalGradient(listOf(Color(0xD9FFFFFF), Color(0xC4F4FCFB))),
                shape,
            )
            .border(if (selected) 2.5.dp else 1.5.dp, if (selected) Color(0xFF1ABBA4) else Color.White, shape)
            .stageClickable(scaleTo = 0.97f) { haptics.select(); onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(
                when (mode) {
                    GameMode.TITLE -> R.drawable.icon_09_music_note
                    GameMode.ARTIST -> R.drawable.icon_21_headphones
                    GameMode.ERA -> R.drawable.icon_15_calendar
                },
            ),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(34.dp).graphicsLayer { if (selected) rotationZ = -8f; alpha = if (selected) 1f else 0.85f },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            mode.label,
            color = if (selected) Color(0xFF0B8F7E) else Color(0xFF0B4450),
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(1.dp))
        Text(
            when (mode) {
                GameMode.TITLE -> "听歌选歌名"
                GameMode.ARTIST -> "听歌选歌手"
                GameMode.ERA -> "听歌猜年代"
            },
            color = Color(0xFF5E8A93),
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun DifficultyChoiceCard(d: Difficulty, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val haptics = rememberStageHaptics()
    Column(
        modifier = modifier
            .height(68.dp)
            .shadow(if (selected) 8.dp else 3.dp, shape, clip = false, ambientColor = Color(0x33126676), spotColor = Color(0x33126676))
            .clip(shape)
            .background(
                if (selected) Gloss.mintButtonBrush
                else Brush.verticalGradient(listOf(Color(0xD9FFFFFF), Color(0xC4F4FCFB))),
                shape,
            )
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Color(0xCCFFFFFF) else Color.White, shape)
            .stageClickable(scaleTo = 0.97f) { haptics.select(); onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            d.label,
            color = if (selected) Color.White else Color(0xFF0B4450),
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(1.dp))
        Text(
            "听 ${d.clipSeconds} 秒 · ${d.baseScore} 分",
            color = if (selected) Color.White.copy(alpha = 0.9f) else Color(0xFF5E8A93),
            fontSize = 10.sp,
        )
    }
}

private fun categoryLabel(vm: GameViewModel): String =
    when (vm.selectedCategory) {
        Categories.MIX -> "全部曲库"
        Categories.CUSTOM -> "自选歌手"
        else -> vm.categories.firstOrNull { it.key == vm.selectedCategory }?.label ?: vm.selectedCategory
    }

@Composable
private fun CategoryPill(vm: GameViewModel, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xF2FFFFFF), Color(0xE6F0FBF8))), shape)
            .border(1.5.dp, Color.White, shape)
            .stageClickable(scaleTo = 0.96f) { onClick() }
            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.icon_09_music_note),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(categoryLabel(vm), color = Color(0xFF0B4450), fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.width(4.dp))
        ChevronGlyph(color = Color(0xFF0B4450), modifier = Modifier.size(14.dp), pointLeft = false)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryDialog(vm: GameViewModel, onDismiss: () -> Unit) {
    val entries = remember(vm.categories) {
        buildList {
            add(Categories.MIX to "全曲库混搭")
            vm.categories.forEach { c -> add(c.key to c.label) }
            add(Categories.CUSTOM to "自选歌手")
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFF9FFFE), Color(0xFFEFFBF8))))
                .border(1.5.dp, Color.White, RoundedCornerShape(28.dp))
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.element_05_vinyl_record_big),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("选择曲库", color = Color(0xFF0B4450), fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Text("挑一个你熟悉的歌单，范围越准越好猜", color = Color(0xFF5E8A93), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                val curated = entries.filter { it.first != Categories.MIX && it.first != Categories.CUSTOM }
                Text("精选分类", color = Color(0xFF159E8A), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    curated.forEach { (key, label) ->
                        CategoryOption(label = label, selected = vm.selectedCategory == key) {
                            vm.selectCategory(key)
                            onDismiss()
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("其他", color = Color(0xFF159E8A), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    entries.filter { it.first == Categories.MIX || it.first == Categories.CUSTOM }.forEach { (key, label) ->
                        CategoryOption(label = label, selected = vm.selectedCategory == key) {
                            vm.selectCategory(key)
                            onDismiss()
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GlossPillButton(text = "完成", onClick = onDismiss, height = 46.dp, textSize = 16.sp)
        }
    }
}

@Composable
private fun CategoryOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val haptics = rememberStageHaptics()
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) Gloss.mintButtonBrush else Brush.verticalGradient(listOf(Color.White, Color(0xFFF3FCFA))),
                shape,
            )
            .border(1.5.dp, if (selected) Color.White else Color(0xFFCDEBE3), shape)
            .stageClickable(scaleTo = 0.95f) { haptics.select(); onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (selected) Color.White else Color(0xFF0B4450),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun CustomSection(vm: GameViewModel) {
    val inputState = rememberTextFieldState()
    val nameState = rememberTextFieldState(vm.comboName)
    var renaming by remember { mutableStateOf<Combo?>(null) }
    var deleting by remember { mutableStateOf<Combo?>(null) }
    val state by vm.gameState.collectAsState()
    val haptics = rememberStageHaptics()
    val imeVisible = WindowInsets.isImeVisible
    val artistSource = remember { MutableInteractionSource() }
    val comboSource = remember { MutableInteractionSource() }
    val artistFocused by artistSource.collectIsFocusedAsState()
    val comboFocused by comboSource.collectIsFocusedAsState()
    val artistRequester = remember { BringIntoViewRequester() }
    val comboRequester = remember { BringIntoViewRequester() }
    // 键盘弹出后，把正在编辑的那一行滚到键盘上沿：输入框底部贴近键盘，而不是被盖住
    LaunchedEffect(artistFocused, imeVisible) {
        if (artistFocused && imeVisible) {
            kotlinx.coroutines.delay(140)
            try { artistRequester.bringIntoView() } catch (_: Exception) { }
        }
    }
    LaunchedEffect(comboFocused, imeVisible) {
        if (comboFocused && imeVisible) {
            kotlinx.coroutines.delay(140)
            try { comboRequester.bringIntoView() } catch (_: Exception) { }
        }
    }

    StagePanel(modifier = Modifier.fillMaxWidth()) {
        SectionHeader("自选歌手", "回车添加 · 粘贴多个自动拆分")
        Spacer(Modifier.height(8.dp))
        if (vm.customArtists.isEmpty()) {
            Text("还没有添加歌手。输入「周杰伦」「陈奕迅」等，回车或点添加；粘贴一串名字会自动拆分。", color = Palette.TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                vm.customArtists.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        row.forEach { name ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(Palette.MintSoft)
                                    .border(1.dp, Palette.Mint.copy(alpha = 0.35f), RoundedCornerShape(50))
                                    .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(name, color = Palette.MintBright, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                IconButton(onClick = { vm.removeCustomArtist(name) }, modifier = Modifier.size(28.dp)) {
                                    Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Close1), contentDescription = "移除 $name", tint = Palette.Mint, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(artistRequester),
        ) {
            TextField(
                state = inputState,
                modifier = Modifier.weight(1f),
                label = "歌手名（多个用顿号或逗号分隔）",
                useLabelAsPlaceholder = true,
                lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
                interactionSource = artistSource,
            )
            Spacer(Modifier.width(8.dp))
            TextButton(
                text = "添加",
                onClick = {
                    haptics.submit()
                    if (vm.addCustomArtists(inputState.text.toString()) >= 0) inputState.replaceAllText("")
                },
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(comboRequester),
        ) {
            TextField(
                state = nameState,
                modifier = Modifier.weight(1f),
                label = "组合名（可选）",
                useLabelAsPlaceholder = true,
                lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
                interactionSource = comboSource,
            )
            Spacer(Modifier.width(8.dp))
            TextButton(
                text = "保存组合",
                onClick = {
                    vm.comboName = nameState.text.toString()
                    vm.saveCurrentCombo(nameState.text.toString())
                },
                enabled = vm.customArtists.isNotEmpty(),
            )
        }
        Spacer(Modifier.height(10.dp))
        if (state.combos.isEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("暂无已存组合。开始一局自选歌手后会自动存档，也可以点「保存组合」手动保存。", color = Palette.TextTertiary, fontSize = 12.sp)
        } else {
            Spacer(Modifier.height(10.dp))
            Text("已存组合（${state.combos.size}/10）", color = Palette.TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            state.combos.forEach { combo ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(combo.name, color = Palette.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(combo.artists.joinToString("、"), color = Palette.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { vm.applyCombo(combo) }, modifier = Modifier.size(36.dp)) {
                        Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Cycle), contentDescription = "复用 ${combo.name}", tint = Palette.Mint, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { renaming = combo }, modifier = Modifier.size(36.dp)) {
                        Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Edit), contentDescription = "重命名 ${combo.name}", tint = Palette.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { deleting = combo }, modifier = Modifier.size(36.dp)) {
                        Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Delete), contentDescription = "删除 ${combo.name}", tint = Palette.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
    renaming?.let { combo ->
        PromptDialog(
            title = "重命名组合",
            initial = combo.name,
            placeholder = "组合名",
            onConfirm = { name ->
                val trimmed = name.trim()
                if (trimmed.isNotEmpty()) vm.renameCombo(combo.id, trimmed)
                renaming = null
            },
            onDismiss = { renaming = null },
        )
    }
    deleting?.let { combo ->
        ConfirmDialog(
            title = "删除组合？",
            message = "将删除组合「${combo.name}」，删除后无法恢复。",
            confirmText = "删除",
            danger = true,
            onConfirm = { vm.deleteCombo(combo.id); deleting = null },
            onDismiss = { deleting = null },
        )
    }
}

/** 开局备题遮罩：声波弧 + 旋转唱片 + AB?D 卡片节奏（纯 Compose 矢量，无外部依赖） */
@Composable
fun PrepOverlay(text: String) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(220)) }
    val beat = rememberInfiniteTransition(label = "prepBeat")
    val beatT by beat.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "beatT",
    )
    val vinylAngle by rememberInfiniteTransition(label = "prepVinyl").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing)),
        label = "vinylAngle",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = enter.value }
            .background(
                Brush.verticalGradient(listOf(Color(0xFF35BECB), Color(0xFF1B96A9), Color(0xFF0B5B70)))
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // 唱片本体：外围波形动效已去掉，只保留唱片旋转
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .background(
                        Brush.radialGradient(listOf(Palette.Mint.copy(alpha = 0.20f), Color.Transparent)),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.element_05_vinyl_record_big),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(118.dp)
                        .graphicsLayer { rotationZ = vinylAngle },
                )
            }
            // 音符：缩小后放在唱片正下方
            Spacer(Modifier.height(10.dp))
            Image(
                painter = painterResource(R.drawable.element_08_music_note_teal),
                contentDescription = null,
                colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.9f)),
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.height(30.dp))
            PrepOptionCards(phase = beatT)
            Spacer(Modifier.height(26.dp))
            Text(text.ifEmpty { "正在备题…" }, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                InfiniteProgressIndicator(modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("查曲库、核实音源，马上开始", color = Color.White.copy(alpha = 0.82f), fontSize = 13.sp)
            }
        }
    }
}

/** 备题画面 · 弧形声波条：围绕唱片上沿，按相位逐根跳动 */
@Composable
private fun PrepWaveArc(phase: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = center
        // 内端贴住唱片外缘：唱片 112dp/画布 320dp → 半径比 0.175，留 0.03 间隙
        val r0 = size.minDimension * 0.215f
        val bars = 26
        val span = 196f                          // 覆盖 ~196° 弧（上开口）
        val startDeg = 270f - span / 2f          // 以正上方为中心
        for (i in 0 until bars) {
            val t = i / (bars - 1).toFloat()
            val deg = Math.toRadians((startDeg + span * t).toDouble())
            // 律动：中央最强、两翼渐弱；高度随相位波动（相邻条相位错开形成波浪）
            val envelope = 0.35f + 0.65f * (1f - abs(t - 0.5f) * 2f)
            val wave = (sin((phase * 2f * Math.PI + t * 6.0)).toFloat() + 1f) / 2f
            val len = size.minDimension * (0.045f + 0.115f * envelope * (0.35f + 0.65f * wave))
            val p0 = Offset(c.x + cos(deg).toFloat() * r0, c.y + sin(deg).toFloat() * r0)
            val p1 = Offset(c.x + cos(deg).toFloat() * (r0 + len), c.y + sin(deg).toFloat() * (r0 + len))
            // 中央与随机感的几根用亮金，其余用暗金
            val hot = (i * 7 + 3) % 9 == 0
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color(0x55FFFFFF), if (hot) Color(0xFFFFD25C) else Color(0xCCFFFFFF)),
                    start = p0, end = p1,
                ),
                start = p0, end = p1,
                strokeWidth = size.minDimension * 0.014f,
                cap = StrokeCap.Round,
            )
        }
        // 点缀星尘（静态散布，随相位微闪）
        val stars = listOf(
            0.16f to 0.18f, 0.84f to 0.22f, 0.10f to 0.55f, 0.90f to 0.60f,
            0.22f to 0.86f, 0.78f to 0.84f, 0.50f to 0.06f,
        )
        stars.forEachIndexed { idx, (fx, fy) ->
            val tw = ((sin(phase * 2f * Math.PI + idx * 1.7).toFloat() + 1f) / 2f)
            drawCircle(
                color = if (idx % 3 == 0) Color(0xFFFFD25C).copy(alpha = 0.5f + 0.4f * tw) else Color.White.copy(alpha = 0.25f + 0.45f * tw),
                radius = size.minDimension * (if (idx % 3 == 0) 0.008f else 0.005f) * (0.8f + 0.5f * tw),
                center = Offset(size.width * fx, size.height * fy),
            )
        }
    }
}

/** 备题画面 · A B ? D 四张卡片，按相位波浪跳动（? 卡金色高亮） */
@Composable
private fun PrepOptionCards(phase: Float) {
    val labels = listOf("A", "B", "?", "D")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { idx, label ->
            val highlight = label == "?"
            val w = (sin((phase * 2f * Math.PI - idx * (Math.PI / 2))).toFloat() + 1f) / 2f
            val lift = (if (highlight) 10f else 6f) * w
            val shape = RoundedCornerShape(18.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(62.dp)) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationY = -lift }
                        .size(54.dp)
                        .clip(shape)
                        .background(if (highlight) Gloss.mintButtonBrush else Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x1AFFFFFF))), shape)
                        .border(1.2.dp, if (highlight) Color.White.copy(alpha = 0.8f) else Color(0x55FFFFFF), shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(modifier = Modifier.height(14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "✦",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        modifier = Modifier.graphicsLayer { alpha = ((w - 0.72f) / 0.28f).coerceIn(0f, 1f) },
                    )
                }
            }
        }
    }
}


/** 顶部等级横幅卡（成就/排行榜/错题本共用，统一视觉） */
@Composable
fun LevelBannerCard(state: com.xune.guesssong.data.PersistedGame, modifier: Modifier = Modifier) {
    // 保留原签名兼容调用方，但内容改为「最近战绩」风格（分类无关的紧凑数据条）
    val stats = state.stats
    WhiteCard(modifier = modifier.fillMaxWidth(), radius = 22, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LevelStat("${stats.bestRun}", "最高单局", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
            LevelStat("${stats.totalScore}", "累计积分", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
            LevelStat("${stats.runs}", "对局数", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFFE0F2EF)))
            LevelStat("${stats.bestStreak}", "最高连击", Modifier.weight(1f))
        }
    }
}

@Composable
fun LevelStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color(0xFF11433F), fontSize = 18.sp, fontWeight = FontWeight.Black)
        Text(label, color = Color(0xFF6E9A94), fontSize = 10.sp)
    }
}
