package com.xune.guesssong.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
    val endpoint by vm.settings.endpoint.collectAsState()
    LaunchedEffect(Unit) { vm.refreshHome() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to Stage.BgCenter, 0.5f to Stage.Bg, 1f to Color(0xFF07070B))),
    ) {
        val boxW = maxWidth
        val boxH = maxHeight
        val wide = boxW >= 1024.dp && boxW > boxH
        if (wide) {
            Row(
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                BrandStage(
                    vm = vm,
                    state = state,
                    compact = false,
                    showVinyl = true,
                    wide = true,
                    modifier = Modifier.weight(0.46f).fillMaxHeight(),
                )
                Column(modifier = Modifier.weight(0.54f).fillMaxHeight()) {
                    Column(modifier = Modifier.weight(1f).scrollEndHaptic().verticalScroll(rememberScrollState())) {
                        HomeSetup(vm)
                        Spacer(Modifier.height(4.dp))
                        HomeExtra(vm, state, endpoint)
                        Spacer(Modifier.height(12.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    HomeCta(vm)
                }
            }
        } else {
            val pad = if (boxW >= 600.dp) 24.dp else 16.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .overScrollVertical()
                    .scrollEndHaptic()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = pad)
                    .padding(top = 10.dp, bottom = 28.dp),
            ) {
                BrandStage(
                    vm = vm,
                    state = state,
                    compact = boxW < 600.dp,
                    showVinyl = boxW >= 600.dp,
                    wide = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                HomeSetup(vm)
                Spacer(Modifier.height(2.dp))
                HomeCta(vm)
                Spacer(Modifier.height(14.dp))
                HomeExtra(vm, state, endpoint)
                Spacer(Modifier.height(12.dp))
            }
        }
        ToastHost(vm.toastMessage) { vm.consumeToast() }
        if (vm.preparing) PrepOverlay(vm.prepText)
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
                    color = Stage.Gold,
                    fontSize = 11.sp,
                    letterSpacing = 2.4.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "听歌猜歌名",
                    color = Stage.Text,
                    fontSize = if (wide) 52.sp else if (compact) 36.sp else 44.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = (if (wide) 54.sp else if (compact) 40.sp else 48.sp),
                )
                Spacer(Modifier.height(4.dp))
                Text("听片段 · 猜歌名 · 越听越懂你的歌单", color = Stage.Text2, fontSize = 14.sp)
            }
            IconButton(onClick = { vm.navigate(Screen.History) }) {
                Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Stopwatch), contentDescription = "战绩", tint = Stage.Text)
            }
            IconButton(onClick = { vm.navigate(Screen.Settings) }) {
                Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Settings), contentDescription = "设置", tint = Stage.Text)
            }
        }
        if (showVinyl) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = if (wide) 18.dp else 14.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(if (wide) 236.dp else 180.dp)
                        .background(
                            Brush.radialGradient(listOf(Stage.Gold.copy(alpha = 0.16f), Color.Transparent)),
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

@Composable
private fun StatStrip(state: PersistedGame) {
    val stats = state.stats
    val items = listOf(
        Triple("等级", Scoring.levelOf(stats.totalScore), true),
        Triple("累计总分", stats.totalScore.toString(), false),
        Triple("最佳单局", stats.bestRun.toString(), false),
        Triple("正确率", Scoring.accuracy(stats.correct, stats.answered).toString() + "%", false),
        Triple("已玩局数", stats.runs.toString(), false),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (label, value, accent) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.045f))
                            .border(1.dp, Stage.StrokeHi, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(label, color = Stage.Text2, fontSize = 11.sp, maxLines = 1)
                        Text(
                            value,
                            color = if (accent) Stage.Gold else Stage.Text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun HomeSetup(vm: GameViewModel) {
    val tiles = remember(vm.categories) {
        buildList {
            add(ModeTile(Categories.MIX, "全曲库混搭", MiuixIcons.Symbol.Cycle))
            vm.categories.forEach { c ->
                val icon = when (c.key) {
                    "cantonese" -> MiuixIcons.Symbol.Mic
                    "mandopop" -> MiuixIcons.Symbol.Album1
                    "westpop" -> MiuixIcons.Symbol.Music1
                    "jpop" -> MiuixIcons.Symbol.SoundWave
                    "kpop" -> MiuixIcons.Symbol.Music2
                    else -> MiuixIcons.Symbol.Music1
                }
                add(ModeTile(c.key, c.label, icon))
            }
            add(ModeTile(Categories.CUSTOM, "自选歌手", MiuixIcons.Symbol.Add))
        }
    }
    val selectedDesc = remember(vm.selectedCategory, tiles) {
        tiles.firstOrNull { it.key == vm.selectedCategory }?.let { "${it.label} · ${Categories.descOf(it.key)}" } ?: ""
    }
    Column {
        SectionHeader("选曲库", selectedDesc)
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tiles.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { tile ->
                        ModeCard(
                            tile = tile,
                            selected = vm.selectedCategory == tile.key,
                            modifier = Modifier.weight(1f),
                            onClick = { vm.selectCategory(tile.key) },
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (vm.selectedCategory == Categories.CUSTOM) {
            Spacer(Modifier.height(10.dp))
            CustomSection(vm)
        }
        Spacer(Modifier.height(18.dp))
        SectionHeader("选玩法")
        Spacer(Modifier.height(10.dp))
        GameModeRow(vm)
        Spacer(Modifier.height(18.dp))
        SectionHeader("选难度")
        Spacer(Modifier.height(10.dp))
        DifficultyRow(vm)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "每局 10 题；点播放开始 40 秒倒计时，剩 8 秒自动亮出选项；越往后片段越短。重听 -15 分/次，道具另计，答对最低保底 10 分。",
            color = Stage.Text2,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun ModeCard(tile: ModeTile, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val haptics = rememberStageHaptics()
    val shape = RoundedCornerShape(20.dp)
    val bg = if (selected) Brush.verticalGradient(listOf(Stage.Gold.copy(alpha = 0.22f), Stage.Gold.copy(alpha = 0.06f)))
    else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.03f)))
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .border(1.dp, if (selected) Stage.Gold.copy(alpha = 0.85f) else Stage.Stroke, shape)
            .stageClickable(scaleTo = 0.97f) { haptics.select(); onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            Icon(
                painter = rememberSymbolPainter(tile.icon),
                contentDescription = null,
                tint = if (selected) Stage.Gold else Stage.Text2,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                tile.label,
                color = if (selected) Stage.GoldHi else Stage.Text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                Categories.descOf(tile.key),
                color = if (selected) Stage.Gold.copy(alpha = 0.8f) else Stage.Text2,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GameModeRow(vm: GameViewModel) {
    val haptics = rememberStageHaptics()
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        GameMode.entries.forEach { m ->
            val selected = vm.gameMode == m
            val shape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(
                        if (selected) Brush.verticalGradient(listOf(Stage.GoldHi, Stage.Gold))
                        else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.025f))),
                        shape,
                    )
                    .border(1.dp, if (selected) Stage.GoldHi else Stage.Stroke, shape)
                    .stageClickable(scaleTo = 0.95f) { haptics.select(); vm.selectGameMode(m) }
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    m.label,
                    color = if (selected) Stage.GoldInk else Stage.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    when (m) {
                        GameMode.TITLE -> "四个歌名"
                        GameMode.ARTIST -> "四位歌手"
                        GameMode.ERA -> "四个年代"
                    },
                    color = if (selected) Stage.GoldInk.copy(alpha = 0.78f) else Stage.Text2,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DifficultyRow(vm: GameViewModel) {
    val haptics = rememberStageHaptics()
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Difficulty.entries.forEach { d ->
            val selected = vm.difficulty == d
            val shape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(
                        if (selected) Brush.verticalGradient(listOf(Stage.GoldHi, Stage.Gold))
                        else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.025f))),
                        shape,
                    )
                    .border(1.dp, if (selected) Stage.GoldHi else Stage.Stroke, shape)
                    .stageClickable(scaleTo = 0.95f) { haptics.select(); vm.selectDifficulty(d) }
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    d.label,
                    color = if (selected) Stage.GoldInk else Stage.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "听${d.clipSeconds}秒 · ${d.baseScore}分",
                    color = if (selected) Stage.GoldInk.copy(alpha = 0.78f) else Stage.Text2,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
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
            Text("还没有添加歌手。输入「周杰伦」「陈奕迅」等，回车或点添加；粘贴一串名字会自动拆分。", color = Stage.Text2, fontSize = 12.sp, lineHeight = 17.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                vm.customArtists.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        row.forEach { name ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(Stage.GoldSoft)
                                    .border(1.dp, Stage.GoldLine, RoundedCornerShape(50))
                                    .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(name, color = Stage.GoldHi, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                IconButton(onClick = { vm.removeCustomArtist(name) }, modifier = Modifier.size(28.dp)) {
                                    Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Close1), contentDescription = "移除 $name", tint = Stage.Gold, modifier = Modifier.size(14.dp))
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
                    haptics.confirm()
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
            Text("暂无已存组合。开始一局自选歌手后会自动存档，也可以点「保存组合」手动保存。", color = Stage.Text3, fontSize = 12.sp)
        } else {
            Spacer(Modifier.height(10.dp))
            Text("已存组合（${state.combos.size}/10）", color = Stage.Text2, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            state.combos.forEach { combo ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(combo.name, color = Stage.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(combo.artists.joinToString("、"), color = Stage.Text2, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { vm.applyCombo(combo) }, modifier = Modifier.size(36.dp)) {
                        Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Cycle), contentDescription = "复用 ${combo.name}", tint = Stage.Gold, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { renaming = combo }, modifier = Modifier.size(36.dp)) {
                        Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Edit), contentDescription = "重命名 ${combo.name}", tint = Stage.Text2, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { deleting = combo }, modifier = Modifier.size(36.dp)) {
                        Icon(painter = rememberSymbolPainter(MiuixIcons.Symbol.Delete), contentDescription = "删除 ${combo.name}", tint = Stage.Text2, modifier = Modifier.size(18.dp))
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
    Column {
        vm.startError?.let { err ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Stage.RedSoft)
                    .border(1.dp, Stage.Red.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(err, color = Stage.Red, fontSize = 13.sp, modifier = Modifier.weight(1f))
                TextButton(text = "重试", onClick = { vm.clearStartError(); vm.startRun() })
            }
        }
        GoldButton(
            text = if (vm.preparing) "正在备题…" else "开始闯关",
            onClick = { vm.startRun() },
            enabled = !vm.preparing,
            modifier = Modifier.fillMaxWidth(),
            height = 64,
        )
    }
}

@Composable
private fun HomeExtra(vm: GameViewModel, state: PersistedGame, endpoint: Endpoint) {
    var confirmReset by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 错题本与收藏
        StagePanel(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("错题本与收藏", style = MiuixTheme.textStyles.title4, color = Stage.Text, modifier = Modifier.weight(1f))
                TextButton(text = "查看全部", onClick = { vm.openLists() })
            }
            Spacer(Modifier.height(6.dp))
            val favKeys = remember(state.favorites) { state.favorites.map { it.key }.toSet() }
            val mixCount = remember(state.wrongBook, state.favorites) {
                (state.wrongBook.map { it.key } + state.favorites.map { it.key }).toSet().size
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ReviewEntry("错题复习", state.wrongBook.size, Modifier.weight(1f)) { vm.startReview(ReviewMode.WRONG) }
                ReviewEntry("收藏复习", state.favorites.size, Modifier.weight(1f)) { vm.startReview(ReviewMode.FAVORITES) }
                ReviewEntry("混合复习", mixCount, Modifier.weight(1f)) { vm.startReview(ReviewMode.MIX) }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (state.wrongBook.isEmpty() && state.favorites.isEmpty())
                    "答错或超时的歌会自动进入错题本；在揭晓或结算页点 ♥ 收藏。复习局不计分、不写战绩，答对错题会把它移出错题本。"
                else "错题 ${state.wrongBook.size} 首 · 收藏 ${state.favorites.size} 首 · 复习局不计分、不写战绩；答对错题会自动移出错题本。",
                color = Stage.Text2,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }

        // 曲库与出歌记录
        StagePanel(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("出歌记录", style = MiuixTheme.textStyles.title4, color = Stage.Text)
                    Text("已出 ${state.seen.size} 首 · 出过的歌不会重复，直到重置", color = Stage.Text2, fontSize = 12.sp)
                }
                TextButton(text = "重置", onClick = { confirmReset = true }, colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColors(textColor = Stage.Red))
            }
            Spacer(Modifier.height(6.dp))
            val status = vm.gatewayStatus
            val statusText = when {
                status == null -> "正在检测网关…"
                status.reachable -> "网关在线 · v${status.version} · " + when {
                    status.cookieConfigured && status.qqConfigured -> "网易云 + QQ 音乐已就绪"
                    status.cookieConfigured -> "网易云 VIP 已登录"
                    status.qqConfigured -> "QQ 音乐已登录"
                    else -> "VIP 未登录，使用 30 秒试听"
                }
                else -> "网关未连接：${status.message}"
            }
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { vm.navigate(Screen.Settings) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            if (status?.reachable == true) Stage.Green else if (status == null) Stage.Text3 else Stage.Red,
                            CircleShape,
                        ),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(endpoint.baseUrl, color = Stage.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(statusText, color = Stage.Text2, fontSize = 11.sp, maxLines = 2)
                }
                Text("设置 ›", color = Stage.Gold, fontSize = 12.sp)
            }
        }

        // 历史战绩
        StagePanel(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("历史战绩", style = MiuixTheme.textStyles.title4, color = Stage.Text, modifier = Modifier.weight(1f))
                TextButton(text = "全部", onClick = { vm.navigate(Screen.History) })
            }
            if (state.history.isEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("还没有战绩，开始第一局吧", color = Stage.Text3, fontSize = 13.sp)
            } else {
                state.history.take(5).forEachIndexed { i, h ->
                    if (i > 0) Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${h.label} · ${h.difficulty}", color = Stage.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatHistoryTime(h.at), color = Stage.Text2, fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${h.score} 分", color = Stage.Gold, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Text("对 ${h.correct}/${h.total}", color = Stage.Text2, fontSize = 11.sp)
                        }
                    }
                }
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
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (enabled) Color.White.copy(alpha = 0.045f) else Color.White.copy(alpha = 0.02f))
            .border(1.dp, Stage.Stroke, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = if (enabled) Stage.Text else Stage.Text3, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(
            if (enabled) "$count 题" else "暂无可复习",
            color = if (enabled) Stage.Gold else Stage.Text3,
            fontSize = 11.sp,
            maxLines = 1,
        )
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
                    colors = listOf(Color(0xFF17171F), Color(0xFF0B0B10)),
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
                            Brush.radialGradient(listOf(Stage.Gold.copy(alpha = 0.20f), Color.Transparent)),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    VinylDisc(angleDeg = vinylAngle, modifier = Modifier.size(112.dp))
                }
            }
            Spacer(Modifier.height(30.dp))
            PrepOptionCards(phase = beatT)
            Spacer(Modifier.height(26.dp))
            Text(text.ifEmpty { "正在备题…" }, color = Stage.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                InfiniteProgressIndicator(modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("查曲库、核实音源，马上开始", color = Stage.Text2, fontSize = 13.sp)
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
                    listOf(Stage.Gold.copy(alpha = 0.35f), if (hot) Stage.GoldHi else Stage.Gold.copy(alpha = 0.9f)),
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
                color = if (idx % 3 == 0) Stage.Orange.copy(alpha = 0.5f + 0.4f * tw) else Stage.Gold.copy(alpha = 0.25f + 0.45f * tw),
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
                        .background(if (highlight) Stage.Gold else Color(0xFF20202C))
                        .border(1.dp, if (highlight) Stage.GoldHi else Stage.Stroke, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (highlight) Stage.GoldInk else Stage.Text2,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                // 卡片脚下的小星光：固定槽位，接近最高点时渐显，不引起布局跳动
                Spacer(Modifier.height(4.dp))
                Box(modifier = Modifier.height(14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "✦",
                        color = if (highlight) Stage.GoldHi else Stage.Text3,
                        fontSize = 12.sp,
                        modifier = Modifier.graphicsLayer { alpha = ((w - 0.72f) / 0.28f).coerceIn(0f, 1f) },
                    )
                }
            }
        }
    }
}
