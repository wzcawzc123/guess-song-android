package com.xune.guesssong.ui

import com.xune.guesssong.ui.design.CategoryChip
import com.xune.guesssong.ui.design.Dimens
import com.xune.guesssong.ui.design.MintButton
import com.xune.guesssong.ui.design.Lobby
import com.xune.guesssong.ui.design.Palette
import com.xune.guesssong.ui.design.SegmentCell
import com.xune.guesssong.ui.design.StageBorder
import com.xune.guesssong.ui.design.StageShape
import com.xune.guesssong.ui.design.StageSize
import com.xune.guesssong.ui.design.StageType
import com.xune.guesssong.ui.design.visualOf


import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.abs
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xune.guesssong.GameViewModel
import com.xune.guesssong.R
import com.xune.guesssong.Screen
import com.xune.guesssong.core.Difficulty
import com.xune.guesssong.core.GameMode
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.data.Combo
import com.xune.guesssong.data.Endpoint
import com.xune.guesssong.data.PersistedGame
import com.xune.guesssong.game.Categories
import com.xune.guesssong.game.ReviewMode
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Cycle
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Mic
import top.yukonga.miuix.kmp.icon.symbol.Music1
import top.yukonga.miuix.kmp.icon.symbol.Music2
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.SoundWave
import top.yukonga.miuix.kmp.icon.symbol.Stopwatch
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private data class ModeTile(val key: String, val label: String, val icon: VariableSymbol)

@Composable
fun HomeScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    LaunchedEffect(Unit) { vm.refreshHome() }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        // 背景：素材包薄荷波浪背景（bg_05_mint_waves）+ 原来的浅色渐变兜底，
        // 效果图首页的底就是这种淡青水波，纯渐变显得太平。
        Image(
            painter = painterResource(R.drawable.bg_05_mint_waves),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Lobby.Background[0].copy(alpha = 0.55f), Lobby.Background[1].copy(alpha = 0.7f), Lobby.Background[2].copy(alpha = 0.6f)))),
        )
        val compact = maxWidth < 600.dp
        val side = if (compact) 16.dp else 28.dp
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .overScrollVertical()
                    .scrollEndHaptic()
                    .verticalScroll(rememberScrollState()),
            ) {
                // ── 英雄区：角色立绘 + 标题（对齐效果图 screen_16）──
                // 立绘是 1:1 方图（头在上半部）。之前用 Crop 撑满横幅会把脸裁掉，
                // 改成 Fit 让整张立绘完整落在顶部，右边留白给标题/logo。
                Box(modifier = Modifier.fillMaxWidth().height(if (compact) 300.dp else 360.dp)) {
                    Image(
                        painter = painterResource(R.drawable.character_06_main_girl_eyes_closed_hd),
                        contentDescription = "薄荷音乐向导",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // 底部渐隐：图自带浅薄荷底，靠渐变融进页面背景，避免出现方框硬边
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(110.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Lobby.Background[0]),
                                ),
                            ),
                    )
                    // 标题字标：素材包 logo_01（带黑胶+音符的手绘字标）。
                    // logo 自带浅青白底，往左缘贴并叠一层白色渐隐，免得出现方框边。
                    Image(
                        painter = painterResource(R.drawable.logo_01_music_quiz_main),
                        contentDescription = "听歌猜歌名",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = side - 10.dp, top = 4.dp)
                            .width(164.dp),
                    )
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(end = side - 6.dp, top = 6.dp)) {
                        LobbyIconAction("设置", onClick = { vm.navigate(Screen.Settings) })
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = side),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // ── 开始挑战（对齐效果图：左边黑胶 + 标题副标题 + 右箭头）──
                    StartChallengeCard(onClick = { vm.navigate(Screen.Setup) })

                    // ── 三个玩法入口 ──
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        LobbyMode.entries.take(3).forEach { mode ->
                            LobbyModeTile(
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

                    // ── 更多玩法 ──
                    Text("更多玩法", color = Lobby.Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MorePlayItem("排行榜", R.drawable.icon_29_trophy_v2, Modifier.weight(1f)) { vm.navigate(Screen.Leaderboard) }
                        MorePlayItem("成就", R.drawable.icon_13_crown, Modifier.weight(1f)) { vm.navigate(Screen.Achievements) }
                        MorePlayItem("错题本", R.drawable.icon_10_list, Modifier.weight(1f)) { vm.navigate(Screen.Lists) }
                        MorePlayItem("个人中心", R.drawable.icon_28_settings_v2, Modifier.weight(1f)) { vm.navigate(Screen.Settings) }
                    }

                    // 底部 Q 版吉祥物
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(R.drawable.character_07_chibi_sitting_hd),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (compact) 104.dp else 124.dp)
                                .clip(CircleShape)
                                .border(3.dp, Color.White, CircleShape),
                        )
                    }
                }
            }

            LobbyBottomBar(
                current = LobbyTab.HOME,
                onSelect = { tab ->
                    when (tab) {
                        LobbyTab.HOME -> Unit
                        LobbyTab.MINE -> vm.navigate(Screen.Settings)
                        LobbyTab.RANK -> vm.navigate(Screen.Leaderboard)
                        LobbyTab.ACHIEVE -> vm.navigate(Screen.Achievements)
                    }
                },
            )
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
        if (vm.preparing) PrepOverlay(vm.prepText)
    }
}

/** 开始挑战卡：黑胶 + 标题 + 副标题 + 右箭头，点击进入选择模式页 */
@Composable
private fun StartChallengeCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(Lobby.MintBright, Lobby.Mint, Lobby.MintDeep)))
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.element_05_vinyl_record_big),
            contentDescription = null,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("开始挑战", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
            Text("开启你的音乐之旅", color = Color.White.copy(alpha = 0.86f), fontSize = 11.sp)
        }
        Image(
            painter = painterResource(R.drawable.icon_02_play),
            contentDescription = null,
            modifier = Modifier.size(26.dp),
        )
    }
}

/** 更多玩法的小入口：圆角小方块 + 图标 + 文字 */
@Composable
private fun MorePlayItem(
    label: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Lobby.Stroke, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(label, color = Lobby.Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** 选择模式页（对齐效果图 screen_17：玩法 / 难度 / 曲库 + 开始挑战） */
@Composable
fun SetupScreen(vm: GameViewModel) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        // 背景：素材包薄荷波浪背景（bg_05_mint_waves）+ 原来的浅色渐变兜底，
        // 效果图首页的底就是这种淡青水波，纯渐变显得太平。
        Image(
            painter = painterResource(R.drawable.bg_05_mint_waves),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Lobby.Background[0].copy(alpha = 0.55f), Lobby.Background[1].copy(alpha = 0.7f), Lobby.Background[2].copy(alpha = 0.6f)))),
        )
        val compact = maxWidth < 600.dp
        val side = if (compact) 16.dp else 28.dp
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            // 顶栏
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = side, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).clickable { vm.navigate(Screen.Home) },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.icon_11_back),
                        contentDescription = "返回",
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text("选择模式", color = Lobby.Ink, fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).clickable { vm.navigate(Screen.Home) },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.icon_01_home),
                        contentDescription = "回首页",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .overScrollVertical()
                    .scrollEndHaptic()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = side)
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(Dimens.lg),
            ) {
                HomeSetup(vm)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFF0FBF7), Color(0xFFF0FBF7))))
                    .padding(horizontal = side, vertical = 10.dp),
            ) { HomeCta(vm) }
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
        if (vm.preparing) PrepOverlay(vm.prepText)
    }
}

@Composable
private fun LobbyIconAction(label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(horizontal = 7.dp, vertical = 3.dp)) {
        Image(
            painter = painterResource(if (label == "战绩") R.drawable.icon_06_chart else R.drawable.icon_04_settings),
            contentDescription = label,
            modifier = Modifier.size(20.dp),
        )
        Text(label, color = Color(0xFF64847E), fontSize = 9.sp)
    }
}

@Composable
private fun LobbySurface(stroke: Color, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier.fillMaxWidth().clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF9FDFC))))
            .border(1.dp, stroke, shape)
            .padding(15.dp),
        content = content,
    )
}

@Composable
private fun LobbyStat(value: String, label: String, modifier: Modifier, ink: Color, muted: Color) {
    Column(modifier = modifier.clip(RoundedCornerShape(15.dp)).background(Color(0xFFF0F9F6)).padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = ink, fontSize = 19.sp, fontWeight = FontWeight.Black)
        Text(label, color = muted, fontSize = 10.sp)
    }
}

@Composable
private fun LobbySectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = Color(0xFF174B46), fontSize = 17.sp, fontWeight = FontWeight.Black)
        Text(subtitle, color = Color(0xFF78938D), fontSize = 10.sp)
    }
}

@Composable
private fun BrandStage(
    vm: GameViewModel,
    state: PersistedGame,
    compact: Boolean,
    showVinyl: Boolean,
    wide: Boolean,
    modifier: Modifier = Modifier,
) {
    val spin = rememberVinylAngle(spinning = true, degPerSec = 360f / 30f)
    Column(modifier = modifier, verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MUSIC QUIZ · 10 题一局",
                    color = Palette.Mint,
                    fontSize = 11.sp,
                    letterSpacing = 2.4.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "听歌猜歌名",
                    color = Palette.TextPrimary,
                    fontSize = if (wide) 52.sp else if (compact) 36.sp else 44.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = (if (wide) 54.sp else if (compact) 40.sp else 48.sp),
                )
                Spacer(Modifier.height(4.dp))
                Text("听片段 · 猜歌名 · 越听越懂你的歌单", color = Palette.TextSecondary, fontSize = 14.sp)
            }
            IconButton(onClick = { vm.navigate(Screen.History) }) {
                Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Stopwatch), contentDescription = "战绩", tint = Palette.TextPrimary)
            }
            IconButton(onClick = { vm.navigate(Screen.Settings) }) {
                Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Settings), contentDescription = "设置", tint = Palette.TextPrimary)
            }
        }
        if (showVinyl) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = if (wide) 18.dp else 14.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(if (wide) 236.dp else 180.dp)
                        .background(
                            Brush.radialGradient(listOf(Palette.Mint.copy(alpha = 0.16f), Color.Transparent)),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    VinylDisc(angleDeg = spin, modifier = Modifier.size(if (wide) 210.dp else 160.dp))
                }
            }
        }
        StatStrip(state)
    }
}

/**
 * 统计条：把 5 个统计格压成一行小字。
 *
 * 原来 5 个卡片占首屏近 1/3——「正确率」「已玩局数」这类低频数据
 * 和「累计总分」同等大小，把最该看到的曲库选择挤到了第二屏。
 * 现在只保留一行摘要，点它进战绩页看详情。
 */
@Composable
private fun StatStrip(state: PersistedGame) {
    val stats = state.stats
    val accuracy = Scoring.accuracy(stats.correct, stats.answered)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(StageShape.pill)
            .background(Palette.MintFaint)
            .border(StageBorder.hairline, Palette.Stroke, StageShape.pill)
            .padding(horizontal = Dimens.md, vertical = Dimens.sm),
    ) {
        // 等级是唯一用主题色的文字：它是最有价值的信息（代表整体水平）
        Text(
            text = Scoring.levelOf(stats.totalScore),
            style = StageType.label,
            color = Palette.Mint,
        )
        Text(
            text = " · ${stats.totalScore} 分 · 正确率 $accuracy%",
            style = StageType.label,
            color = Palette.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeSetup(vm: GameViewModel) {
    val tiles = remember(vm.categories) {
        buildList {
            add(ModeTile(Categories.MIX, "全曲库混搭", MiuixIcons.Symbol.Cycle))
            vm.categories.forEach { c -> add(ModeTile(c.key, c.label, MiuixIcons.Symbol.Music1)) }
            add(ModeTile(Categories.CUSTOM, "自选歌手", MiuixIcons.Symbol.Add))
        }
    }
    Column {
        // ── 玩法：一行三个分段（对齐效果图：选择玩法在最上）──
        SectionHeader("选择玩法", ink = Lobby.Ink, noteColor = Lobby.Muted)
        Spacer(Modifier.height(Dimens.sm))
        GameModeRow(vm)

        Spacer(Modifier.height(Dimens.lg))

        // ── 难度：一行三个分段 ──
        SectionHeader("难度选择", ink = Lobby.Ink, noteColor = Lobby.Muted)
        Spacer(Modifier.height(Dimens.sm))
        DifficultyRow(vm)

        Spacer(Modifier.height(Dimens.xxl))

        // ── 曲库：横向 chip + 当前选择卡 ──
        SectionHeader("选择曲库", ink = Lobby.Ink, noteColor = Lobby.Muted)
        Spacer(Modifier.height(Dimens.sm))
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(tiles.size, key = { tiles[it].key }) { i ->
                val tile = tiles[i]
                CategoryChip(
                    categoryKey = tile.key,
                    label = tile.label,
                    selected = vm.selectedCategory == tile.key,
                    onClick = { vm.selectCategory(tile.key) },
                    onLight = true,
                )
            }
        }

        Spacer(Modifier.height(Dimens.md))
        val current = tiles.firstOrNull { it.key == vm.selectedCategory }
        CurrentCategoryCard(
            categoryKey = vm.selectedCategory,
            label = current?.label ?: vm.selectedCategory,
            desc = Categories.descOf(vm.selectedCategory),
            modifier = Modifier.fillMaxWidth(),
        )

        if (vm.selectedCategory == Categories.CUSTOM) {
            Spacer(Modifier.height(Dimens.md))
            CustomSection(vm)
        }
    }
}

/**
 * 当前曲库主卡片：占满宽度，显示选中的曲库与一句话说明。
 *
 * 为什么单独做一张大卡：chip 条是"选择器"，需要一个地方回显"你现在选的是什么"。
 * 否则选中态只在滑动条里高亮，用户滑动后容易忘记。
 */
@Composable
private fun CurrentCategoryCard(
    categoryKey: String,
    label: String,
    desc: String,
    modifier: Modifier = Modifier,
) {
    val visual = visualOf(categoryKey)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Lobby.Stroke, RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(StageSize.iconBox + 12.dp)
                    .clip(StageShape.md)
                    .background(visual.tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    imageVector = visual.icon,
                    contentDescription = null,
                    tint = visual.tint,
                    modifier = Modifier.size(StageSize.iconLg),
                )
            }
            Spacer(Modifier.width(Dimens.md))
            Column(Modifier.weight(1f)) {
                androidx.compose.material3.Text(
                    text = label,
                    style = StageType.subtitle,
                    color = Lobby.Ink,
                )
                androidx.compose.material3.Text(
                    text = desc,
                    style = StageType.caption,
                    color = Lobby.Muted,
                )
            }
        }
    }
}

@Composable
private fun ModeCard(tile: ModeTile, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val haptics = rememberStageHaptics()
    val shape = RoundedCornerShape(20.dp)
    val bg = if (selected) Brush.verticalGradient(listOf(Palette.Mint.copy(alpha = 0.22f), Palette.Mint.copy(alpha = 0.06f)))
    else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.03f)))
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .border(1.dp, if (selected) Palette.Mint.copy(alpha = 0.85f) else Palette.Stroke, shape)
            .stageClickable(scaleTo = 0.97f) { haptics.select(); onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            Icon(
                painter = rememberSymbolPainter(tile.icon),
                contentDescription = null,
                tint = if (selected) Palette.Mint else Palette.TextSecondary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                tile.label,
                color = if (selected) Palette.MintBright else Palette.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                Categories.descOf(tile.key),
                color = if (selected) Palette.Mint.copy(alpha = 0.8f) else Palette.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GameModeRow(vm: GameViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm), modifier = Modifier.fillMaxWidth()) {
        GameMode.entries.forEach { m ->
            val selected = vm.gameMode == m
            val haptics = rememberStageHaptics()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (selected) Brush.horizontalGradient(listOf(Lobby.Mint.copy(alpha = 0.18f), Lobby.Mint.copy(alpha = 0.10f)))
                        else Brush.verticalGradient(listOf(Color.White, Lobby.Card)),
                    )
                    .border(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) Lobby.MintDeep else Lobby.Stroke,
                        RoundedCornerShape(20.dp),
                    )
                    .clickable { haptics.select(); vm.selectGameMode(m) }
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 玩法图标用素材包位图（效果图里是手绘风格的三个小卡）
                Image(
                    painter = painterResource(
                        when (m) {
                            GameMode.TITLE -> R.drawable.icon_09_music_note
                            GameMode.ARTIST -> R.drawable.icon_21_headphones
                            GameMode.ERA -> R.drawable.icon_15_calendar
                        },
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(30.dp).graphicsLayer { alpha = if (selected) 1f else 0.55f },
                )
                Spacer(Modifier.height(6.dp))
                Text(m.label, color = if (selected) Lobby.MintDeep else Lobby.Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    when (m) {
                        GameMode.TITLE -> "听歌选歌名"
                        GameMode.ARTIST -> "听歌选歌手"
                        GameMode.ERA -> "听歌猜年代"
                    },
                    color = Lobby.Muted,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

@Composable
private fun DifficultyRow(vm: GameViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.sm), modifier = Modifier.fillMaxWidth()) {
        Difficulty.entries.forEach { d ->
            SegmentCell(
                onLight = true,
                text = d.label,
                subtitle = "听${d.clipSeconds}秒 · ${d.baseScore}分",
                selected = vm.difficulty == d,
                onClick = { vm.selectDifficulty(d) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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

@Composable
private fun HomeCta(vm: GameViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        vm.startError?.let { err ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color(0xFFFFE8E9))
                    .border(1.dp, Color(0xFFF3B7BC), RoundedCornerShape(13.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(err, color = Color(0xFFB64250), fontSize = 12.sp, modifier = Modifier.weight(1f))
                TextButton(text = "重试", onClick = { vm.clearStartError(); vm.startRun() })
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF47DCC2), Color(0xFF1DB99F))))
                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                .clickable(enabled = !vm.preparing) { vm.startRun() },
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (vm.preparing) InfiniteProgressIndicator(modifier = Modifier.size(18.dp))
                else Image(
                    painter = painterResource(R.drawable.icon_02_play),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(9.dp))
                Text(if (vm.preparing) "正在准备挑战…" else "开始挑战", color = Color(0xFF064F46), fontSize = 17.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun HomeExtra(vm: GameViewModel, state: PersistedGame, endpoint: Endpoint) {
    var confirmReset by remember { mutableStateOf(false) }
    val wrong = state.wrongBook.size
    val favorites = state.favorites.size
    val mix = remember(state.wrongBook, state.favorites) { (state.wrongBook.map { it.key } + state.favorites.map { it.key }).toSet().size }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LobbySectionTitle("复习与收藏", "把错过的旋律，再听懂一次")
        LobbySurface(stroke = Color(0xFFD8EFE8)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ReviewEntry("错题复习", wrong, Modifier.weight(1f)) { vm.startReview(ReviewMode.WRONG) }
                ReviewEntry("收藏复习", favorites, Modifier.weight(1f)) { vm.startReview(ReviewMode.FAVORITES) }
                ReviewEntry("混合复习", mix, Modifier.weight(1f)) { vm.startReview(ReviewMode.MIX) }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("查看所有歌曲记录与收藏", color = Color(0xFF64847E), fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text("打开列表  ›", color = Color(0xFF179E8B), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { vm.openLists() })
            }
        }

        LobbySectionTitle("最近战绩", "每一局都在积累你的音乐熟练度")
        LobbySurface(stroke = Color(0xFFD8EFE8)) {
            if (state.history.isEmpty()) {
                Text("还没有挑战记录，完成第一局后这里会出现你的成绩。", color = Color(0xFF78938D), fontSize = 12.sp)
            } else {
                state.history.take(3).forEachIndexed { i, h ->
                    if (i > 0) Spacer(Modifier.height(9.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFE5F7F1)), contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(if (i == 0) R.drawable.icon_05_trophy else R.drawable.icon_09_music_note),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${h.label} · ${h.difficulty}", color = Color(0xFF174B46), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${formatHistoryTime(h.at)} · 答对 ${h.correct}/${h.total}", color = Color(0xFF78938D), fontSize = 10.sp)
                        }
                        Text("${h.score}", color = Color(0xFF159E8A), fontSize = 17.sp, fontWeight = FontWeight.Black)
                        Text(" 分", color = Color(0xFF78938D), fontSize = 10.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text("全部战绩  ›", color = Color(0xFF179E8B), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { vm.navigate(Screen.History) }.padding(top = 8.dp))
                }
            }
        }

        LobbySurface(stroke = Color(0xFFD8EFE8)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (vm.gatewayStatus?.reachable == true) Color(0xFF21BD91) else Color(0xFFEEA34F)))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("音乐服务连接", color = Color(0xFF174B46), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            vm.gatewayStatus == null -> "正在检测音乐服务…"
                            vm.gatewayStatus?.reachable == true -> "服务在线 · ${endpoint.baseUrl}"
                            else -> "暂未连接 · ${endpoint.baseUrl}"
                        },
                        color = Color(0xFF78938D), fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                Text("设置  ›", color = Color(0xFF179E8B), fontSize = 11.sp, modifier = Modifier.clickable { vm.navigate(Screen.Settings) })
            }
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("已出 ${state.seen.size} 首歌曲", color = Color(0xFF78938D), fontSize = 10.sp, modifier = Modifier.weight(1f))
                Text("重置出歌记录", color = Color(0xFFB65C68), fontSize = 10.sp, modifier = Modifier.clickable { confirmReset = true })
            }
        }
    }
    if (confirmReset) {
        ConfirmDialog(
            title = "重置出歌记录？",
            message = "重置后歌曲重新开始一轮，分数和战绩保留。",
            confirmText = "重置",
            danger = true,
            onConfirm = { vm.resetSeen(); confirmReset = false },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun ReviewEntry(label: String, count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val enabled = count > 0
    Column(
        modifier = modifier.clip(RoundedCornerShape(15.dp))
            .background(if (enabled) Color(0xFFE6F8F2) else Color(0xFFF5FAF8))
            .border(1.dp, if (enabled) Color(0xFFB9E8DC) else Color(0xFFE5F0EC), RoundedCornerShape(15.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = if (enabled) Color(0xFF174B46) else Color(0xFF91A6A0), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(if (enabled) "$count 首" else "暂无", color = if (enabled) Color(0xFF159E8A) else Color(0xFF91A6A0), fontSize = 10.sp)
    }
}

private fun formatHistoryTime(at: Long): String {
    val d = java.util.Date(at)
    val fmt = java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
    return fmt.format(d)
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
                Brush.radialGradient(
                    colors = listOf(Color(0xFFF2FEFA), Color(0xFFDDF6EF)),
                    radius = 1600f,
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                // 金色波形动效（素材来自 airbnb/lottie-android 官方测试集，已过 Android 解析验证）
                val wave by rememberLottieComposition(LottieCompositionSpec.Asset("prep_wave.json"))
                LottieAnimation(
                    composition = wave,
                    iterations = LottieConstants.IterateForever,
                    modifier = Modifier.size(340.dp),
                    contentScale = ContentScale.Fit,
                )
                // 声波弧叠在 Lottie 之上、唱片之下
                PrepWaveArc(phase = beatT, modifier = Modifier.size(320.dp))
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
            }
            Spacer(Modifier.height(30.dp))
            PrepOptionCards(phase = beatT)
            Spacer(Modifier.height(26.dp))
            Text(text.ifEmpty { "正在备题…" }, color = Lobby.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                InfiniteProgressIndicator(modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("查曲库、核实音源，马上开始", color = Lobby.Muted, fontSize = 13.sp)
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
                    listOf(Palette.Mint.copy(alpha = 0.35f), if (hot) Palette.MintBright else Palette.Mint.copy(alpha = 0.9f)),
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
                color = if (idx % 3 == 0) Palette.Warning.copy(alpha = 0.5f + 0.4f * tw) else Palette.Mint.copy(alpha = 0.25f + 0.45f * tw),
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
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { idx, label ->
            val highlight = label == "?"
            // 波浪相位：每张卡错开 90°；? 卡(金卡)跳得更高
            val w = (sin((phase * 2f * Math.PI - idx * (Math.PI / 2))).toFloat() + 1f) / 2f
            val lift = (if (highlight) 10f else 6f) * w
            val shape = RoundedCornerShape(18.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationY = -lift }
                        .size(56.dp)
                        .clip(shape)
                        .background(if (highlight) Palette.Mint else Color(0xFF20202C))
                        .border(1.dp, if (highlight) Palette.MintBright else Palette.Stroke, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (highlight) Palette.OnMint else Palette.TextSecondary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                // 卡片脚下的小星光：固定槽位，接近最高点时渐显，不引起布局跳动
                Spacer(Modifier.height(4.dp))
                Box(modifier = Modifier.height(14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "✦",
                        color = if (highlight) Palette.MintBright else Palette.TextTertiary,
                        fontSize = 12.sp,
                        modifier = Modifier.graphicsLayer { alpha = ((w - 0.72f) / 0.28f).coerceIn(0f, 1f) },
                    )
                }
            }
        }
    }
}
