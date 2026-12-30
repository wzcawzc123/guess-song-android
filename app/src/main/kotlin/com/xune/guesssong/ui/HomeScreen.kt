package com.xune.guesssong.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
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
import com.xune.guesssong.core.Scoring
import com.xune.guesssong.data.Combo
import com.xune.guesssong.data.PersistedGame
import com.xune.guesssong.game.Categories
import com.xune.guesssong.ui.design.Dimens
import com.xune.guesssong.ui.design.Lobby
import com.xune.guesssong.ui.design.Palette
import com.xune.guesssong.ui.design.rememberStageHaptics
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
// 大厅（最终效果图 · 流程 C / D）
// ============================================================

@Composable
private fun LobbyBackdrop() {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_05_mint_waves),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x66DFF7F0), Color(0x99F4FCFA), Color(0xCCDEF5EE)),
                    ),
                ),
        )
    }
}

@Composable
fun HomeScreen(vm: GameViewModel) {
    val state by vm.gameState.collectAsState()
    LaunchedEffect(Unit) { vm.refreshHome() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        LobbyBackdrop()
        val compact = maxWidth < 600.dp
        val side = if (compact) 18.dp else 28.dp
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .overScrollVertical(),
            ) {
                // 英雄区：透明底主视觉 + 左上角字标
                Box(Modifier.fillMaxWidth().height(if (compact) 292.dp else 372.dp)) {
                    Image(
                        painter = painterResource(R.drawable.character_06_main_girl_eyes_closed_transparent),
                        contentDescription = "音乐向导",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.TopEnd,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .fillMaxHeight()
                            .fillMaxWidth(0.68f)
                            // 立绘下缘渐隐：透明 PNG 底部是硬切的，直接在图片自身 alpha 上做渐变遮罩
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0f to Color.Black,
                                        0.62f to Color.Black,
                                        1f to Color.Transparent,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = side, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.logo_01_music_quiz_main),
                            contentDescription = "听歌猜歌名",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.width(if (compact) 172.dp else 214.dp),
                        )
                        Spacer(Modifier.weight(1f))
                        LobbyCircleIcon(R.drawable.icon_04_settings, "设置") { vm.navigate(Screen.Settings) }
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = side),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    BigCapsuleButton(
                        title = "开始挑战",
                        subtitle = "让音乐点燃你的记忆",
                        onClick = { vm.navigate(Screen.Setup) },
                    )
                    ModeGrid(vm)
                    StatsCard(state = state, onClick = { vm.navigate(Screen.History) })
                    Spacer(Modifier.height(4.dp))
                }
            }
            LobbyBottomBar(
                current = LobbyTab.HOME,
                onSelect = { tab ->
                    when (tab) {
                        LobbyTab.HOME -> Unit
                        LobbyTab.RANK -> vm.navigate(Screen.Leaderboard)
                        LobbyTab.ACHIEVE -> vm.navigate(Screen.Achievements)
                        LobbyTab.MINE -> vm.navigate(Screen.Settings)
                    }
                },
            )
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
        if (vm.preparing) PrepOverlay(vm.prepText)
    }
}

@Composable
private fun LobbyCircleIcon(iconRes: Int, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.82f))
            .border(1.dp, Color.White, CircleShape)
            .stageClickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** 青绿渐变大胶囊按钮（开始挑战 / 开始游戏 共用） */
@Composable
private fun BigCapsuleButton(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    val haptics = rememberStageHaptics()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(70.dp)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(Color(0xFF65E0C8), Color(0xFF28C0A4), Color(0xFF139885))))
            .stageClickable(scaleTo = 0.975f) {
                haptics.submit()
                onClick()
            }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.24f)),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Image(
                    painter = painterResource(R.drawable.icon_02_play),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
            Text(subtitle, color = Color.White.copy(alpha = 0.86f), fontSize = 11.sp)
        }
        Image(
            painter = painterResource(R.drawable.icon_11_back),
            contentDescription = null,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = 180f },
        )
    }
}

@Composable
private fun ModeGrid(vm: GameViewModel) {
    val rows = LobbyMode.entries.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { mode ->
                    LobbyModeCard(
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
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LobbyModeCard(mode: LobbyMode, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF4FBF8))), shape)
            .border(1.dp, Color(0xFFD7EFE8), shape)
            .stageClickable(scaleTo = 0.97f) { onClick() }
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color(0xFFE1F7F0)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(mode.iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(mode.title, color = Color(0xFF174B46), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Spacer(Modifier.height(1.dp))
            Text(mode.subtitle, color = Color(0xFF78938D), fontSize = 10.sp, maxLines = 1)
        }
        Image(
            painter = painterResource(R.drawable.icon_11_back),
            contentDescription = null,
            modifier = Modifier
                .size(14.dp)
                .graphicsLayer { rotationZ = 180f; alpha = 0.55f },
        )
    }
}

@Composable
private fun StatsCard(state: PersistedGame, onClick: () -> Unit) {
    val stats = state.stats
    val score = stats.totalScore
    val level = Scoring.levelNumber(score)
    val nextAt = Scoring.nextLevel(score)?.first ?: score
    val progress = Scoring.levelProgress(score)
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF4FBF8))), shape)
            .border(1.dp, Color(0xFFD7EFE8), shape)
            .stageClickable(scaleTo = 0.985f) { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE1F7F0))
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.character_07_chibi_sitting_transparent),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("我的战绩", color = Color(0xFF174B46), fontSize = 15.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Lv.$level",
                        color = Color(0xFF0F9E88),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFDDF6EF))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE3F3EF)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF65E0C8), Color(0xFF1AB59C)))),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$score / $nextAt", color = Color(0xFF78938D), fontSize = 10.sp, modifier = Modifier.weight(1f))
                    Text("查看全部 ›", color = Color(0xFF159E8A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE2F3EF)))
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            StatCell("最高连击", "${stats.bestStreak}", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(26.dp).background(Color(0xFFE2F3EF)))
            StatCell("最高得分", "${stats.bestRun}", Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color(0xFF159E8A), fontSize = 17.sp, fontWeight = FontWeight.Black)
        Text(label, color = Color(0xFF78938D), fontSize = 10.sp)
    }
}

// ============================================================
// 选择模式（最终效果图 · 流程 C 第 2 屏）
// ============================================================

@Composable
fun SetupScreen(vm: GameViewModel) {
    var picker by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LobbyBackdrop()
        val compact = maxWidth < 600.dp
        val side = if (compact) 16.dp else 28.dp
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = side, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LobbyCircleIcon(R.drawable.icon_11_back, "返回") { vm.navigate(Screen.Home) }
                Text(
                    "选择模式",
                    color = Color(0xFF174B46),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                LobbyCircleIcon(R.drawable.icon_01_home, "回首页") { vm.navigate(Screen.Home) }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .overScrollVertical()
                    .padding(horizontal = side, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SetupBanner()
                SectionHeader("选择玩法", ink = Color(0xFF174B46), noteColor = Color(0xFF78938D))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GameMode.entries.forEach { m ->
                        ModeChoiceCard(m, selected = vm.gameMode == m, modifier = Modifier.weight(1f)) {
                            vm.selectGameMode(m)
                        }
                    }
                }
                SectionHeader("难度选择", ink = Color(0xFF174B46), noteColor = Color(0xFF78938D))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Difficulty.entries.forEach { d ->
                        DifficultyChoiceCard(d, selected = vm.difficulty == d, modifier = Modifier.weight(1f)) {
                            vm.selectDifficulty(d)
                        }
                    }
                }
                SectionHeader("选择曲库", ink = Color(0xFF174B46), noteColor = Color(0xFF78938D))
                CategoryPill(vm) { picker = true }
                PlayTipCard(vm)
                if (vm.selectedCategory == Categories.CUSTOM) {
                    CustomSection(vm)
                }
                Spacer(Modifier.height(2.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = side, vertical = 10.dp),
            ) {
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
                BigCapsuleButton(
                    title = if (vm.preparing) "正在备题…" else "开始挑战",
                    subtitle = "${vm.gameMode.label} · ${vm.difficulty.label} · ${categoryLabel(vm)}",
                    onClick = { vm.startRun() },
                    loading = vm.preparing,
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
private fun SetupBanner() {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFFD6F7EE), Color(0xFFEAFBF6))), shape)
            .border(1.dp, Color(0xFFC9EEE4), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.element_05_vinyl_record_big),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("听歌猜歌名", color = Color(0xFF174B46), fontSize = 20.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(2.dp))
            Text("挑战你的音乐记忆", color = Color(0xFF5E8A83), fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Text("选好玩法与难度，开始你的音乐之旅", color = Color(0xFF78938D), fontSize = 10.sp)
        }
        Image(
            painter = painterResource(R.drawable.element_08_music_note_teal),
            contentDescription = null,
            modifier = Modifier.size(34.dp),
        )
    }
}

@Composable
private fun ModeChoiceCard(mode: GameMode, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(listOf(Color(0xFFD5F6EE), Color(0xFFEFFBF8)))
                else Brush.verticalGradient(listOf(Color.White, Color(0xFFF5FBF9))),
                shape,
            )
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Color(0xFF2AC6AB) else Color(0xFFD7EFE8), shape)
            .stageClickable(scaleTo = 0.97f) { onClick() }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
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
            modifier = Modifier.size(30.dp).graphicsLayer { alpha = if (selected) 1f else 0.62f },
        )
        Spacer(Modifier.height(5.dp))
        Text(
            mode.label,
            color = if (selected) Color(0xFF0F9E88) else Color(0xFF174B46),
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            when (mode) {
                GameMode.TITLE -> "听歌选歌名"
                GameMode.ARTIST -> "听歌选歌手"
                GameMode.ERA -> "听歌猜年代"
            },
            color = Color(0xFF78938D),
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun DifficultyChoiceCard(d: Difficulty, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(listOf(Color(0xFFD5F6EE), Color(0xFFEFFBF8)))
                else Brush.verticalGradient(listOf(Color.White, Color(0xFFF5FBF9))),
                shape,
            )
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Color(0xFF2AC6AB) else Color(0xFFD7EFE8), shape)
            .stageClickable(scaleTo = 0.97f) { onClick() }
            .padding(vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            d.label,
            color = if (selected) Color(0xFF0F9E88) else Color(0xFF174B46),
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(2.dp))
        Text("听 ${d.clipSeconds} 秒", color = Color(0xFF78938D), fontSize = 10.sp)
        Text("每题 ${d.baseScore} 分", color = Color(0xFF78938D), fontSize = 10.sp)
    }
}

@Composable
private fun PlayTipCard(vm: GameViewModel) {
    val tip = when (vm.gameMode) {
        GameMode.TITLE -> "听 ${vm.difficulty.clipSeconds} 秒片段，选出正确歌名；答得越快、连对越多，加分越高。"
        GameMode.ARTIST -> "听 ${vm.difficulty.clipSeconds} 秒片段，选出演唱歌手；答得越快、连对越多，加分越高。"
        GameMode.ERA -> "听 ${vm.difficulty.clipSeconds} 秒片段，猜它所属的年代。"
    }
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0x99FFFFFF), shape)
            .border(1.dp, Color(0x99D7EFE8), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.icon_16_question),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text("小提示", color = Color(0xFF159E8A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(tip, color = Color(0xFF5E8A83), fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

private fun categoryLabel(vm: GameViewModel): String =
    when (vm.selectedCategory) {
        Categories.MIX -> "全曲库混搭"
        Categories.CUSTOM -> "自选歌手"
        else -> vm.categories.firstOrNull { it.key == vm.selectedCategory }?.label ?: vm.selectedCategory
    }

@Composable
private fun CategoryPill(vm: GameViewModel, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF4FBF8))), shape)
            .border(1.dp, Color(0xFFD7EFE8), shape)
            .stageClickable(scaleTo = 0.985f) { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.icon_10_list),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(categoryLabel(vm), color = Color(0xFF174B46), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(Categories.descOf(vm.selectedCategory), color = Color(0xFF78938D), fontSize = 10.sp, maxLines = 1)
        }
        Text("更换 ›", color = Color(0xFF159E8A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFFF8FEFC))
                .padding(18.dp),
        ) {
            Text("选择曲库", color = Color(0xFF174B46), fontSize = 18.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    entries.forEach { (key, label) ->
                        val selected = vm.selectedCategory == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) Color(0xFF1FC5AA) else Color(0xFFE8F7F3))
                                .border(1.dp, if (selected) Color(0xFF1FC5AA) else Color(0xFFD3EDE6), RoundedCornerShape(50))
                                .clickable {
                                    vm.selectCategory(key)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                label,
                                color = if (selected) Color.White else Color(0xFF174B46),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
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
